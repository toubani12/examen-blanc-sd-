package ma.enset.sdia.common.inventory;

import java.math.BigDecimal;
import java.util.List;

public final class InventoryQueries {
    private InventoryQueries() {}

    public record GetAllCategoriesQuery() {}

    public record GetAllProductsQuery() {}

    public record GetProductByIdQuery(String id) {}

    public record CategoryList(List<CategoryDTO> items) {}

    public record ProductList(List<ProductDTO> items) {}

    public record CategoryDTO(String id, String name, String description, long productCount) {}

    public record ProductDTO(String id, String name, BigDecimal price, int quantity, ProductState state,
                             String categoryId, String categoryName) {}
}
