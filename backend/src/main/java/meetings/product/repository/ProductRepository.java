package meetings.product.repository;

import meetings.global.enums.ResourceType;
import meetings.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 상품 엔티티에 대한 데이터 접근 리포지토리 인터페이스 / Repository interface for Product entity.
 *
 * <p>
 * 맥락: 데이터베이스에서 상품 정보를 조회하고 관리하기 위해 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>상품 데이터의 영속성 관리</li>
 *   <li>리소스 타입별 상품 조회</li>
 *   <li>상품명 중복 확인</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> ProductRepository -> Database
 *
 * <p>
 * 부작용: 데이터베이스 I/O 발생
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, CustomProductRepository {
    
    /**
     * Find products by resource type.
     */
    List<Product> findByResourceType(ResourceType resourceType);
    
    /**
     * Check if a product with the given name exists.
     */
    boolean existsByName(String name);
}
