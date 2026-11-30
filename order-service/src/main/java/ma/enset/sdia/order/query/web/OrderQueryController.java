package ma.enset.sdia.order.query.web;

import ma.enset.sdia.common.order.OrderQueries.*;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/orders/queries")
public class OrderQueryController {

    private final QueryGateway queryGateway;

    public OrderQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping
    public CompletableFuture<List<OrderDTO>> all(@RequestParam(required = false) String customerId) {
        Object query = customerId == null ? new GetAllOrdersQuery() : new GetOrdersByCustomerQuery(customerId);
        return queryGateway.query(query, ResponseTypes.instanceOf(OrderList.class)).thenApply(OrderList::items);
    }

    @GetMapping("/{id}")
    public CompletableFuture<OrderDTO> byId(@PathVariable String id) {
        return queryGateway.query(new GetOrderByIdQuery(id), ResponseTypes.instanceOf(OrderDTO.class));
    }
}
