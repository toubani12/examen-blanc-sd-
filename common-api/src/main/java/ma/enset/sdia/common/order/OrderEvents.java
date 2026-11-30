package ma.enset.sdia.common.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class OrderEvents {
    private OrderEvents() {}

    public record OrderCreatedEvent(String id, String customerId, Instant orderDate, LocalDate deliveryDate,
                                    String deliveryAddress, OrderStatus status, List<OrderLine> lines,
                                    BigDecimal total) {}

    public record OrderStatusChangedEvent(String id, OrderStatus oldStatus, OrderStatus newStatus, Instant date) {}
}
