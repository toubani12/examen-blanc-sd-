package ma.enset.sdia.inventory.query.repository;

import ma.enset.sdia.inventory.query.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, String> {
}
