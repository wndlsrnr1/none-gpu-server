package meetings.order.repository;

import meetings.order.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * OrderItem 엔티티에 대한 리포지토리 인터페이스입니다.
 * Repository interface for OrderItem entity.
 *
 * <p>
 * 맥락: 주문에 포함된 각 상품 항목의 데이터 접근을 담당합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>ID 기반 주문 항목 조회</li>
 *   <li>특정 주문 ID에 속한 모든 항목 목록 조회</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> OrderItemRepository -> Database
 *
 * <p>
 * 부작용: 데이터베이스 읽기/쓰기 쿼리 실행
 */
@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    /**
     * Finds an order item by ID.
     * 
     * @param id OrderItem ID (must not be null)
     * @return Optional containing OrderItem if exists, empty Optional otherwise
     */
    Optional<OrderItem> findById(Long id);

    /**
     * Finds all order items for a specific order.
     * 
     * @param orderId Order ID (must not be null)
     * @return List of order items for the order
     */
    List<OrderItem> findByOrderId(Long orderId);
}