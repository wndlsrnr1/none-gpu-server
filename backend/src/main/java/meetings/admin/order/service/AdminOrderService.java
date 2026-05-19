package meetings.admin.order.service;

import meetings.global.enums.OrderStatus;
import meetings.order.service.model.OrderDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 관리자용 주문 서비스 인터페이스
 *
 * <p>
 * 맥락: 백오피스 주문 관리 기능을 처리하는 비즈니스 계층의 인터페이스입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 상세 데이터 조회 및 DTO 변환</li>
 *   <li>필터링 조건을 포함한 주문 목록 페이징 처리</li>
 *   <li>비즈니스 규칙에 따른 주문 상태 변경 수행</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> AdminOrderService -> Repository -> DB
 *
 * <p>
 * 부작용: 주문 상태 업데이트 시 DB의 상태 값 영속화
 */
public interface AdminOrderService {

    /**
     * Get order by ID.
     * 
     * @param id Order ID (must not be null)
     * @return OrderDto containing order information
     */
    OrderDto getOrder(Long id);

    /**
     * List orders with filtering and pagination.
     * 
     * @param keyword  Search keyword (optional, null to ignore)
     * @param status   Order status filter (optional, null to ignore)
     * @param pageable Pageable object for pagination and sorting (must not be null)
     * @return Page of OrderDto objects matching the filters
     */
    Page<OrderDto> listOrders(String keyword, OrderStatus status, Pageable pageable);

    /**
     * Update order status.
     * 
     * @param id     Order ID (must not be null)
     * @param status New order status (must not be null)
     * @return OrderDto containing updated order information
     */
    OrderDto updateOrderStatus(Long id, OrderStatus status);
}