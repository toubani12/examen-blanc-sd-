package ma.enset.sdia.order.command.aggregate;

import lombok.NoArgsConstructor;
import ma.enset.sdia.common.order.OrderCommands.ChangeOrderStatusCommand;
import ma.enset.sdia.common.order.OrderCommands.CreateOrderCommand;
import ma.enset.sdia.common.order.OrderEvents.OrderCreatedEvent;
import ma.enset.sdia.common.order.OrderEvents.OrderStatusChangedEvent;
import ma.enset.sdia.common.order.OrderLine;
import ma.enset.sdia.common.order.OrderStatus;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

/**
 * Agregat Commande. Il garantit les invariants : au moins une ligne, quantites positives,
 * remise entre 0 et 100 %, livraison dans le futur, transitions de statut autorisees uniquement.
 */
@Aggregate
@NoArgsConstructor
public class OrderAggregate {

    @AggregateIdentifier
    private String id;
    private OrderStatus status;
    private List<OrderLine> lines;

    @CommandHandler
    public OrderAggregate(CreateOrderCommand cmd) {
        if (cmd.lines() == null || cmd.lines().isEmpty()) throw new IllegalArgumentException("Une commande contient au moins une ligne");
        for (OrderLine l : cmd.lines()) {
            if (l.quantity() <= 0) throw new IllegalArgumentException("Quantite invalide pour " + l.productId());
            if (l.discount() < 0 || l.discount() > 100) throw new IllegalArgumentException("Remise hors [0,100] pour " + l.productId());
        }
        if (cmd.deliveryDate() == null || !cmd.deliveryDate().isAfter(LocalDate.now()))
            throw new IllegalArgumentException("La date de livraison doit etre dans le futur");
        BigDecimal total = cmd.lines().stream().map(OrderLine::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        apply(new OrderCreatedEvent(cmd.id(), cmd.customerId(), Instant.now(), cmd.deliveryDate(),
                cmd.deliveryAddress(), OrderStatus.CREEE, cmd.lines(), total));
    }

    @CommandHandler
    public void handle(ChangeOrderStatusCommand cmd) {
        if (!status.canMoveTo(cmd.status()))
            throw new IllegalStateException("Transition interdite : " + status + " -> " + cmd.status());
        apply(new OrderStatusChangedEvent(id, status, cmd.status(), Instant.now()));
    }

    @EventSourcingHandler
    public void on(OrderCreatedEvent e) {
        this.id = e.id();
        this.status = e.status();
        this.lines = e.lines();
    }

    @EventSourcingHandler
    public void on(OrderStatusChangedEvent e) {
        this.status = e.newStatus();
    }
}
