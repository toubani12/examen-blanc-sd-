package ma.enset.sdia.common.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class OrderQueries {
    private OrderQueries() {}

    public record GetAllOrdersQuery() {}

    public record GetOrderByIdQuery(String id) {}

    public record GetOrdersByCustomerQuery(String customerId) {}

    public record OrderList(List<OrderDTO> items) {}

    public record OrderDTO(String id, String customerId, Instant orderDate, LocalDate deliveryDate,
                           String deliveryAddress, OrderStatus status, BigDecimal total, List<OrderLine> lines) {}
}
