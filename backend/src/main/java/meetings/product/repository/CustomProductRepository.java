package meetings.product.repository;

import meetings.global.enums.ResourceType;
import meetings.product.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Custom repository interface for Product entity with QueryDSL-based queries.
 */
public interface CustomProductRepository {

    /**
     * Finds products with filtering and searching.
     * 
     * @param keyword Search keyword for name (optional)
     * @param resourceType Filter by resource type (optional)
     * @param pageable Pagination information
     * @return Page of products matching criteria
     */
    Page<Product> findAllWithFilters(String keyword, ResourceType resourceType, Pageable pageable);
}
