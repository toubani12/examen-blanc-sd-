package ma.enset.sdia.common.order;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

import java.time.LocalDate;
import java.util.List;

public final class OrderCommands {
    private OrderCommands() {}

    public record CreateOrderCommand(@TargetAggregateIdentifier String id, String customerId,
                                     LocalDate deliveryDate, String deliveryAddress, List<OrderLine> lines) {}

    public record ChangeOrderStatusCommand(@TargetAggregateIdentifier String id, OrderStatus status) {}
}
