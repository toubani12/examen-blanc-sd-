package ma.enset.sdia.order.command.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.extern.slf4j.Slf4j;
import ma.enset.sdia.common.customer.CustomerQueries.CustomerDTO;
import ma.enset.sdia.common.customer.CustomerQueries.GetCustomerByIdQuery;
import ma.enset.sdia.common.inventory.InventoryCommands.DecreaseProductStockCommand;
import ma.enset.sdia.common.inventory.InventoryQueries.GetProductByIdQuery;
import ma.enset.sdia.common.inventory.InventoryQueries.ProductDTO;
import ma.enset.sdia.common.inventory.ProductState;
import ma.enset.sdia.common.order.OrderCommands.ChangeOrderStatusCommand;
import ma.enset.sdia.common.order.OrderCommands.CreateOrderCommand;
import ma.enset.sdia.common.order.OrderLine;
import ma.enset.sdia.common.order.OrderQueries.GetOrderByIdQuery;
import ma.enset.sdia.common.order.OrderQueries.OrderDTO;
import ma.enset.sdia.common.order.OrderStatus;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Partie Command de Order-Service.
 * Avant d'envoyer CreateOrderCommand, le controleur interroge Customer-Service et Inventory-Service
 * a travers le Query Bus distribue d'Axon Server (aucun appel REST direct entre services).
 */
@RestController
@RequestMapping("/api/orders/commands")
@Slf4j
public class OrderCommandController {

    private final CommandGateway commandGateway;
    private final QueryGateway queryGateway;

    public OrderCommandController(CommandGateway commandGateway, QueryGateway queryGateway) {
        this.commandGateway = commandGateway;
        this.queryGateway = queryGateway;
    }

    public record LineRequest(@NotBlank String productId, @Positive int quantity, @DecimalMin("0") @DecimalMax("100") double discount) {}

    public record OrderRequest(@NotBlank String customerId, @NotNull @Future LocalDate deliveryDate, String deliveryAddress,
                               @NotEmpty List<@Valid LineRequest> lines) {}

    public record StatusRequest(@NotNull OrderStatus status) {}

    @PostMapping
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public Map<String, Object> create(@Valid @RequestBody OrderRequest r) {
        CustomerDTO customer = queryGateway.query(new GetCustomerByIdQuery(r.customerId()),
                ResponseTypes.instanceOf(CustomerDTO.class)).join();
        List<OrderLine> lines = new ArrayList<>();
        for (LineRequest l : r.lines()) {
            ProductDTO p = queryGateway.query(new GetProductByIdQuery(l.productId()), ResponseTypes.instanceOf(ProductDTO.class)).join();
            if (p.state() != ProductState.DISPONIBLE)
                throw new IllegalStateException("Produit " + p.name() + " non disponible (" + p.state() + ")");
            if (p.quantity() < l.quantity())
                throw new IllegalStateException("Stock insuffisant pour " + p.name() + " (" + p.quantity() + " en stock)");
            lines.add(new OrderLine(UUID.randomUUID().toString().substring(0, 8), p.id(), p.name(), l.quantity(), p.price(), l.discount()));
        }
        String address = (r.deliveryAddress() == null || r.deliveryAddress().isBlank()) ? customer.address() : r.deliveryAddress();
        String id = "O-" + UUID.randomUUID().toString().substring(0, 8);
        commandGateway.sendAndWait(new CreateOrderCommand(id, customer.id(), r.deliveryDate(), address, lines));
        log.info("Commande {} creee pour {} ({} lignes)", id, customer.name(), lines.size());
        return Map.of("id", id, "customer", customer.name(), "lines", lines.size());
    }

    /**
     * Changement de statut. A l'activation, Order-Service envoie DecreaseProductStockCommand a Inventory-Service
     * (Command Bus distribue) : l'agregat Produit verifie le stock puis la commande passe ACTIVEE.
     */
    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> changeStatus(@PathVariable String id, @Valid @RequestBody StatusRequest r) {
        if (r.status() == OrderStatus.ACTIVEE) {
            OrderDTO order = queryGateway.query(new GetOrderByIdQuery(id), ResponseTypes.instanceOf(OrderDTO.class)).join();
            if (order.status() != OrderStatus.CREEE)
                throw new IllegalStateException("Transition interdite : " + order.status() + " -> ACTIVEE");
            for (OrderLine l : order.lines()) {
                commandGateway.sendAndWait(new DecreaseProductStockCommand(l.productId(), l.quantity(), id));
            }
        }
        commandGateway.sendAndWait(new ChangeOrderStatusCommand(id, r.status()));
        return Map.of("id", id, "status", r.status());
    }
}
