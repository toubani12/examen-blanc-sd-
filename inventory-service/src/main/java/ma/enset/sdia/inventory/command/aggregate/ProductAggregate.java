package ma.enset.sdia.inventory.command.aggregate;

import lombok.NoArgsConstructor;
import ma.enset.sdia.common.inventory.InventoryCommands.*;
import ma.enset.sdia.common.inventory.InventoryEvents.*;
import ma.enset.sdia.common.inventory.ProductState;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import java.math.BigDecimal;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

/**
 * Agregat Produit. Regles metier :
 * - prix strictement positif, quantite >= 0 ;
 * - un produit ABANDON ne change plus de stock ;
 * - le stock tombe a 0 -> passage automatique en RUPTURE ; reapprovisionnement d'un produit en RUPTURE -> DISPONIBLE.
 */
@Aggregate
@NoArgsConstructor
public class ProductAggregate {

    @AggregateIdentifier
    private String id;
    private BigDecimal price;
    private int quantity;
    private ProductState state;

    @CommandHandler
    public ProductAggregate(CreateProductCommand cmd) {
        if (cmd.name() == null || cmd.name().isBlank()) throw new IllegalArgumentException("Nom du produit obligatoire");
        if (cmd.price() == null || cmd.price().signum() <= 0) throw new IllegalArgumentException("Le prix doit etre positif");
        if (cmd.quantity() < 0) throw new IllegalArgumentException("La quantite ne peut pas etre negative");
        ProductState initial = cmd.state() != null ? cmd.state() : (cmd.quantity() > 0 ? ProductState.DISPONIBLE : ProductState.RUPTURE);
        apply(new ProductCreatedEvent(cmd.id(), cmd.name().trim(), cmd.price(), cmd.quantity(), initial, cmd.categoryId()));
    }

    @CommandHandler
    public void handle(UpdateProductStockCommand cmd) {
        if (state == ProductState.ABANDON) throw new IllegalStateException("Produit abandonne : stock non modifiable");
        if (cmd.quantity() < 0) throw new IllegalArgumentException("La quantite ne peut pas etre negative");
        apply(new ProductStockUpdatedEvent(id, quantity, cmd.quantity()));
        autoState(cmd.quantity());
    }

    @CommandHandler
    public void handle(DecreaseProductStockCommand cmd) {
        if (state != ProductState.DISPONIBLE) throw new IllegalStateException("Produit " + id + " non disponible (" + state + ")");
        if (cmd.quantity() <= 0) throw new IllegalArgumentException("Quantite invalide");
        if (cmd.quantity() > quantity)
            throw new IllegalStateException("Stock insuffisant pour " + id + " : demande " + cmd.quantity() + ", disponible " + quantity);
        int remaining = quantity - cmd.quantity();
        apply(new ProductStockDecreasedEvent(id, cmd.quantity(), remaining, cmd.orderId()));
        autoState(remaining);
    }

    @CommandHandler
    public void handle(ChangeProductStateCommand cmd) {
        if (cmd.state() == state) throw new IllegalStateException("Le produit est deja dans l'etat " + state);
        if (cmd.state() == ProductState.DISPONIBLE && quantity == 0)
            throw new IllegalStateException("Impossible de rendre disponible un produit sans stock");
        apply(new ProductStateChangedEvent(id, state, cmd.state()));
    }

    private void autoState(int newQuantity) {
        if (newQuantity == 0 && state == ProductState.DISPONIBLE) {
            apply(new ProductStateChangedEvent(id, state, ProductState.RUPTURE));
        } else if (newQuantity > 0 && state == ProductState.RUPTURE) {
            apply(new ProductStateChangedEvent(id, state, ProductState.DISPONIBLE));
        }
    }

    @EventSourcingHandler
    public void on(ProductCreatedEvent e) {
        this.id = e.id();
        this.price = e.price();
        this.quantity = e.quantity();
        this.state = e.state();
    }

    @EventSourcingHandler
    public void on(ProductStockUpdatedEvent e) {
        this.quantity = e.newQuantity();
    }

    @EventSourcingHandler
    public void on(ProductStockDecreasedEvent e) {
        this.quantity = e.remaining();
    }

    @EventSourcingHandler
    public void on(ProductStateChangedEvent e) {
        this.state = e.newState();
    }
}
