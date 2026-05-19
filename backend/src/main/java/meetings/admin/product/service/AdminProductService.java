package meetings.admin.product.service;

import meetings.global.enums.ResourceType;
import meetings.product.service.model.ProductDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 관리자용 상품 서비스 인터페이스
 *
 * <p>
 * 맥락: 백오피스 상품 관리 기능을 처리하는 비즈니스 계층의 인터페이스입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>신규 상품 등록 및 기존 상품 정보 업데이트</li>
 *   <li>상품 삭제 및 상세 데이터 조회</li>
 *   <li>필터링 조건에 따른 상품 목록 페이징 처리</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> AdminProductService -> Repository -> DB
 *
 * <p>
 * 부작용: DB의 상품 테이블 데이터 변경
 */
public interface AdminProductService {

    /**
     * Create a new product.
     */
    ProductDto createProduct(ProductDto productDto);

    /**
     * Update an existing product.
     */
    ProductDto updateProduct(Long id, ProductDto productDto);

    /**
     * Delete a product.
     */
    void deleteProduct(Long id);

    /**
     * Get product by ID.
     */
    ProductDto getProduct(Long id);

    /**
     * List products with filtering.
     */
    Page<ProductDto> listProducts(String keyword, ResourceType resourceType, Pageable pageable);
}
