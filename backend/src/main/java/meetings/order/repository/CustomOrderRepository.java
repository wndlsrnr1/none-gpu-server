package meetings.order.repository;

import meetings.global.enums.OrderStatus;
import meetings.order.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Order 엔티티에 대한 사용자 정의 리포지토리 인터페이스입니다.
 * Custom repository interface for Order entity.
 *
 * <p>
 * 맥락: QueryDSL을 사용하여 구현할 복잡한 조회 메서드를 정의합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 상세 정보(주문 항목, 상품 정보 포함)에 대한 페이징 조회 인터페이스 정의</li>
 *   <li>도메인 특화된 복잡한 검색 조건 정의</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> OrderRepository (CustomOrderRepository 상속)
 *
 * <p>
 * 부작용: 없음 (인터페이스 정의)
 */
public interface CustomOrderRepository {

    /**
     * Finds orders by status with order items loaded.
     * 
     * <p>
     * Fetches user, orderItems, and orderItems.product eagerly.
     * 
     * @param status OrderStatus to filter by
     * @param pageable Pagination info
     * @return Page of Order entities
     */
    Page<Order> findByStatusWithOrderItems(OrderStatus status, Pageable pageable);

    /**
     * Finds all orders with order items loaded.
     * 
     * <p>
     * Fetches user, orderItems, and orderItems.product eagerly.
     * 
     * @param pageable Pagination info
     * @return Page of Order entities
     */
    Page<Order> findAllWithOrderItems(Pageable pageable);
}
