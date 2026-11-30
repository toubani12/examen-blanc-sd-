package ma.enset.sdia.inventory.query.handler;

import lombok.extern.slf4j.Slf4j;
import ma.enset.sdia.common.inventory.InventoryEvents.*;
import ma.enset.sdia.common.inventory.InventoryQueries.*;
import ma.enset.sdia.inventory.query.entity.Category;
import ma.enset.sdia.inventory.query.entity.Product;
import ma.enset.sdia.inventory.query.repository.CategoryRepository;
import ma.enset.sdia.inventory.query.repository.ProductRepository;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ResetHandler;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Slf4j
@ProcessingGroup("inventory")
@Transactional
public class InventoryProjection {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public InventoryProjection(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @EventHandler
    public void on(CategoryCreatedEvent e) {
        log.info("Projection <- CategoryCreatedEvent {}", e.id());
        categoryRepository.save(Category.builder().id(e.id()).name(e.name()).description(e.description()).build());
    }

    @EventHandler
    public void on(ProductCreatedEvent e, @Timestamp Instant ts) {
        log.info("Projection <- ProductCreatedEvent {}", e.id());
        productRepository.save(Product.builder().id(e.id()).name(e.name()).price(e.price()).quantity(e.quantity())
                .state(e.state()).category(categoryRepository.getReferenceById(e.categoryId())).updatedAt(ts).build());
    }

    @EventHandler
    public void on(ProductStockUpdatedEvent e, @Timestamp Instant ts) {
        Product p = productRepository.findById(e.id()).orElseThrow();
        p.setQuantity(e.newQuantity());
        p.setUpdatedAt(ts);
    }

    @EventHandler
    public void on(ProductStockDecreasedEvent e, @Timestamp Instant ts) {
        log.info("Projection <- ProductStockDecreasedEvent {} -{} (commande {})", e.id(), e.quantity(), e.orderId());
        Product p = productRepository.findById(e.id()).orElseThrow();
        p.setQuantity(e.remaining());
        p.setUpdatedAt(ts);
    }

    @EventHandler
    public void on(ProductStateChangedEvent e, @Timestamp Instant ts) {
        Product p = productRepository.findById(e.id()).orElseThrow();
        p.setState(e.newState());
        p.setUpdatedAt(ts);
    }

    @ResetHandler
    public void reset() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public CategoryList handle(GetAllCategoriesQuery q) {
        return new CategoryList(categoryRepository.findAll().stream()
                .map(c -> new CategoryDTO(c.getId(), c.getName(), c.getDescription(), productRepository.countByCategoryId(c.getId())))
                .toList());
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public ProductList handle(GetAllProductsQuery q) {
        return new ProductList(productRepository.findAll().stream().map(InventoryProjection::toDto).toList());
    }

    @QueryHandler
    @Transactional(readOnly = true)
    public ProductDTO handle(GetProductByIdQuery q) {
        return productRepository.findById(q.id()).map(InventoryProjection::toDto)
                .orElseThrow(() -> new IllegalArgumentException("Produit introuvable : " + q.id()));
    }

    private static ProductDTO toDto(Product p) {
        return new ProductDTO(p.getId(), p.getName(), p.getPrice(), p.getQuantity(), p.getState(),
                p.getCategory().getId(), p.getCategory().getName());
    }
}
