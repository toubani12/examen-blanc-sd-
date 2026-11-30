package ma.enset.sdia.inventory.query.repository;

import ma.enset.sdia.inventory.query.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, String> {
    long countByCategoryId(String categoryId);
}
