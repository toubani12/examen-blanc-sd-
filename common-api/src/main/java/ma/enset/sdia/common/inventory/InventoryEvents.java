package ma.enset.sdia.common.inventory;

import java.math.BigDecimal;

public final class InventoryEvents {
    private InventoryEvents() {}

    public record CategoryCreatedEvent(String id, String name, String description) {}

    public record ProductCreatedEvent(String id, String name, BigDecimal price, int quantity,
                                      ProductState state, String categoryId) {}

    public record ProductStockUpdatedEvent(String id, int oldQuantity, int newQuantity) {}

    public record ProductStockDecreasedEvent(String id, int quantity, int remaining, String orderId) {}

    public record ProductStateChangedEvent(String id, ProductState oldState, ProductState newState) {}
}
