package meetings.product.repository;

import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.JPQLQuery;
import meetings.global.enums.ResourceType;
import meetings.product.entity.Product;
import meetings.product.entity.QProduct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;

import java.util.List;

/**
 * Implementation of CustomProductRepository using QueryDSL.
 */
public class CustomProductRepositoryImpl extends QuerydslRepositorySupport implements CustomProductRepository {

    private final QProduct product = QProduct.product;

    public CustomProductRepositoryImpl() {
        super(Product.class);
    }

    @Override
    public Page<Product> findAllWithFilters(String keyword, ResourceType resourceType, Pageable pageable) {
        JPQLQuery<Product> query = from(product);

        if (keyword != null && !keyword.isBlank()) {
            query.where(product.name.containsIgnoreCase(keyword));
        }

        if (resourceType != null) {
            query.where(product.resourceType.eq(resourceType));
        }

        // Pagination
        long totalCount = query.fetchCount();
        List<Product> results = getQuerydsl().applyPagination(pageable, query).fetch();

        return new PageImpl<>(results, pageable, totalCount);
    }
}
