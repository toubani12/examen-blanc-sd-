package ma.enset.sdia.customer.query.repository;

import ma.enset.sdia.customer.query.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, String> {
}
