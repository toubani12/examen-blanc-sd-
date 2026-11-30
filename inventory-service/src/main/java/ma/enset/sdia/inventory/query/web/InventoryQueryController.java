package ma.enset.sdia.inventory.query.web;

import ma.enset.sdia.common.inventory.InventoryQueries.*;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
public class InventoryQueryController {

    private final QueryGateway queryGateway;

    public InventoryQueryController(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @GetMapping("/api/categories/queries")
    public CompletableFuture<List<CategoryDTO>> categories() {
        return queryGateway.query(new GetAllCategoriesQuery(), ResponseTypes.instanceOf(CategoryList.class))
                .thenApply(CategoryList::items);
    }

    @GetMapping("/api/products/queries")
    public CompletableFuture<List<ProductDTO>> products() {
        return queryGateway.query(new GetAllProductsQuery(), ResponseTypes.instanceOf(ProductList.class))
                .thenApply(ProductList::items);
    }

    @GetMapping("/api/products/queries/{id}")
    public CompletableFuture<ProductDTO> product(@PathVariable String id) {
        return queryGateway.query(new GetProductByIdQuery(id), ResponseTypes.instanceOf(ProductDTO.class));
    }
}
