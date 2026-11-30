package ma.enset.sdia.order.query.handler;

import lombok.extern.slf4j.Slf4j;
import ma.enset.sdia.common.order.OrderEvents.OrderCreatedEvent;
import ma.enset.sdia.common.order.OrderEvents.OrderStatusChangedEvent;
import ma.enset.sdia.common.order.OrderLine;
import ma.enset.sdia.common.order.OrderQueries.*;
import ma.enset.sdia.order.query.entity.CustomerOrder;
import ma.enset.sdia.order.query.entity.OrderLineEntity;
import ma.enset.sdia.order.query.repository.OrderRepository;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
@ProcessingGroup("orders")
@Transactional
public class OrderProjection {

    private final OrderRepository repository;

    public OrderProjection(OrderRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(OrderCreatedEvent e) {
        log.info("Projection <- OrderCreatedEvent {} total={}", e.id(), e.total());
        CustomerOrder order = CustomerOrder.builder().id(e.id()).customerId(e.customerId()).orderDate(e.orderDate())
                .deliveryDate(e.deliveryDate()).deliveryAddress(e.deliveryAddress()).status(e.status())
                .total(e.total()).updatedAt(e.orderDate()).build();
        for (OrderLine l : e.lines()) {
            order.getLines().add(OrderLineEntity.builder().id(e.id() + "-" + l.id()).productId(l.productId())
                    .productName(l.productName()).quantity(l.quantity()).unitPrice(l.unitPrice())
                    .discount(l.discount()).order(order).build());
        }
        repository.save(order);
    }

    @EventHandler
    public void on(OrderStatusChangedEvent e) {
        log.info("Projection <- OrderStatusChangedEvent {} {} -> {}", e.id(), e.oldStatus(), e.newStatus());
        CustomerOrder o = repository.findById(e.id()).orElseThrow();
        o.setStatus(e.newStatus());
        o.setUpdatedAt(e.date());
    }

    @ResetHandler
    public void reset() {
        repository.deleteAll();
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public OrderList handle(GetAllOrdersQuery q) {
        return new OrderList(repository.findAllByOrderByOrderDateDesc().stream().map(OrderProjection::toDto).toList());
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public OrderList handle(GetOrdersByCustomerQuery q) {
        return new OrderList(repository.findByCustomerIdOrderByOrderDateDesc(q.customerId()).stream().map(OrderProjection::toDto).toList());
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public OrderDTO handle(GetOrderByIdQuery q) {
        return repository.findById(q.id()).map(OrderProjection::toDto)
                .orElseThrow(() -> new IllegalArgumentException("Commande introuvable : " + q.id()));
    }

    static OrderDTO toDto(CustomerOrder o) {
        List<OrderLine> lines = o.getLines().stream()
                .map(l -> new OrderLine(l.getId(), l.getProductId(), l.getProductName(), l.getQuantity(), l.getUnitPrice(), l.getDiscount()))
                .toList();
        return new OrderDTO(o.getId(), o.getCustomerId(), o.getOrderDate(), o.getDeliveryDate(), o.getDeliveryAddress(),
                o.getStatus(), o.getTotal(), lines);
    }
}
