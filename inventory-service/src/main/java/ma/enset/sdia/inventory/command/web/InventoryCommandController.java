package ma.enset.sdia.inventory.command.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import ma.enset.sdia.common.inventory.InventoryCommands.*;
import ma.enset.sdia.common.inventory.ProductState;
import ma.enset.sdia.inventory.query.repository.CategoryRepository;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@PreAuthorize("hasRole('ADMIN')")
public class InventoryCommandController {

    private final CommandGateway commandGateway;
    private final CategoryRepository categoryRepository;

    public InventoryCommandController(CommandGateway commandGateway, CategoryRepository categoryRepository) {
        this.commandGateway = commandGateway;
        this.categoryRepository = categoryRepository;
    }

    public record CategoryRequest(@NotBlank String name, String description) {}

    public record ProductRequest(@NotBlank String name, @NotNull @Positive BigDecimal price, @Min(0) int quantity,
                                 ProductState state, @NotBlank String categoryId) {}

    public record StockRequest(@Min(0) int quantity) {}

    public record StateRequest(@NotNull ProductState state) {}

    @PostMapping("/api/categories/commands")
    public CompletableFuture<Map<String, String>> createCategory(@Valid @RequestBody CategoryRequest r) {
        String id = "CAT-" + UUID.randomUUID().toString().substring(0, 8);
        return commandGateway.<String>send(new CreateCategoryCommand(id, r.name(), r.description()))
                .thenApply(created -> Map.of("id", created));
    }

    @PostMapping("/api/products/commands")
    public CompletableFuture<Map<String, String>> createProduct(@Valid @RequestBody ProductRequest r) {
        if (!categoryRepository.existsById(r.categoryId()))
            throw new IllegalArgumentException("Categorie introuvable : " + r.categoryId());
        String id = "P-" + UUID.randomUUID().toString().substring(0, 8);
        return commandGateway.<String>send(new CreateProductCommand(id, r.name(), r.price(), r.quantity(), r.state(), r.categoryId()))
                .thenApply(created -> Map.of("id", created));
    }

    @PutMapping("/api/products/commands/{id}/stock")
    public CompletableFuture<Map<String, Object>> updateStock(@PathVariable String id, @Valid @RequestBody StockRequest r) {
        return commandGateway.send(new UpdateProductStockCommand(id, r.quantity()))
                .thenApply(x -> Map.of("id", id, "quantity", r.quantity()));
    }

    @PutMapping("/api/products/commands/{id}/state")
    public CompletableFuture<Map<String, Object>> changeState(@PathVariable String id, @Valid @RequestBody StateRequest r) {
        return commandGateway.send(new ChangeProductStateCommand(id, r.state()))
                .thenApply(x -> Map.of("id", id, "state", r.state()));
    }
}
