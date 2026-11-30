package ma.enset.sdia.customer.query.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;

import java.time.Instant;

/** Modele de lecture (partie Query) stocke dans MySQL, alimente par les evenements. */
@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Customer {
    @Id
    private String id;
    private String name;
    private String address;
    private String email;
    private String phone;
    private Instant createdAt;
    private Instant updatedAt;
}
