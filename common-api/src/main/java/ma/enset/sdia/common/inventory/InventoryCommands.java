package ma.enset.sdia.common.inventory;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.math.BigDecimal;

public final class InventoryCommands {
    private InventoryCommands() {}

    public record CreateCategoryCommand(@TargetAggregateIdentifier String id, String name, String description) {}

    public record CreateProductCommand(@TargetAggregateIdentifier String id, String name, BigDecimal price,
                                       int quantity, ProductState state, String categoryId) {}

    public record UpdateProductStockCommand(@TargetAggregateIdentifier String id, int quantity) {}

    public record ChangeProductStateCommand(@TargetAggregateIdentifier String id, ProductState state) {}

    /** Envoyee par Order-Service (via Axon Server) quand une commande client est activee. */
    public record DecreaseProductStockCommand(@TargetAggregateIdentifier String id, int quantity, String orderId) {}
}
