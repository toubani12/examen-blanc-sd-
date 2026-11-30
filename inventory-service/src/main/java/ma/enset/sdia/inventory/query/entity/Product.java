package ma.enset.sdia.inventory.query.entity;

import jakarta.persistence.*;
import lombok.*;
import ma.enset.sdia.common.inventory.ProductState;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Product {
    @Id
    private String id;
    private String name;
    @Column(precision = 12, scale = 2)
    private BigDecimal price;
    private int quantity;
    @Enumerated(EnumType.STRING)
    private ProductState state;
    @ManyToOne(fetch = FetchType.LAZY)
    private Category category;
    private Instant updatedAt;
}
