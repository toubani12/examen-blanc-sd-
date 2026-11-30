package ma.enset.sdia.order.query.repository;

import ma.enset.sdia.order.query.entity.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<CustomerOrder, String> {
    List<CustomerOrder> findByCustomerIdOrderByOrderDateDesc(String customerId);

    List<CustomerOrder> findAllByOrderByOrderDateDesc();
}
