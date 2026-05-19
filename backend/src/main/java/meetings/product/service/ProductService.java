package meetings.product.service;

import meetings.global.enums.ResourceType;
import meetings.product.service.model.ProductDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 상품 관련 비즈니스 로직을 처리하는 서비스 인터페이스 / Service interface for Product business logic.
 *
 * <p>
 * 맥락: 상품 조회 및 검색 등 상품 도메인의 핵심 비즈니스 계약을 정의합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>상품 ID 기반 상세 정보 조회 서비스 제공</li>
 *   <li>다양한 조건(검색어, 리소스 타입)에 따른 상품 검색 서비스 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> ProductService -> Repository
 *
 * <p>
 * 부작용: 상품 데이터 조회
 */
public interface ProductService {

    /**
     * Get product by ID.
     */
    ProductDto getProduct(Long id);

    /**
     * Search products with filters.
     */
    Page<ProductDto> searchProducts(String keyword, ResourceType resourceType, Pageable pageable);
}
