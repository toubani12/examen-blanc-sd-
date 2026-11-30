package ma.enset.sdia.order.query.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "order_lines")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OrderLineEntity {
    @Id
    private String id;
    private String productId;
    private String productName;
    private int quantity;
    @Column(precision = 12, scale = 2)
    private BigDecimal unitPrice;
    private double discount;
    @ManyToOne
    private CustomerOrder order;
}
