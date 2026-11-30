package ma.enset.sdia.order.query.entity;

import jakarta.persistence.*;
import lombok.*;
import ma.enset.sdia.common.order.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Projection lecture d'une commande (table "orders"). */
@Entity
@Table(name = "orders")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CustomerOrder {
    @Id
    private String id;
    private String customerId;
    private Instant orderDate;
    private LocalDate deliveryDate;
    private String deliveryAddress;
    @Enumerated(EnumType.STRING)
    private OrderStatus status;
    @Column(precision = 14, scale = 2)
    private BigDecimal total;
    private Instant updatedAt;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<OrderLineEntity> lines = new ArrayList<>();
}
