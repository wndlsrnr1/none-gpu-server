package meetings.admin.order.service;

import lombok.RequiredArgsConstructor;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.enums.OrderStatus;
import meetings.order.entity.Order;
import meetings.order.repository.OrderRepository;
import meetings.order.service.model.OrderDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 관리자용 주문 서비스 구현체
 *
 * <p>
 * 맥락: AdminOrderService 인터페이스의 구현체로, 관리자용 주문 관리 비즈니스 로직을 처리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>Repository를 통한 주문 데이터의 CRUD 작업 수행</li>
 *   <li>상태 필터링이 포함된 주문 목록 조회 쿼리 실행</li>
 *   <li>주문 엔티티의 상태 변경 로직 실행 및 결과 반환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> AdminOrderServiceImpl -> OrderRepository -> DB
 *
 * <p>
 * 부작용: DB의 주문 상태 필드 업데이트
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AdminOrderServiceImpl implements AdminOrderService {

    private final OrderRepository orderRepository;

    @Override
    @Transactional(readOnly = true)
    public OrderDto getOrder(Long id) {
        // Load order with orderItems and products for complete information
        Order order = orderRepository.findWithOrderItemsById(id)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND, "Order not found: " + id));
        return OrderDto.of(order);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderDto> listOrders(String keyword, OrderStatus status, Pageable pageable) {
        // For now, simple implementation with status filter only
        // TODO: Add keyword search and custom repository if needed
        // Load orders with orderItems and products for complete information
        // Note: Using @EntityGraph may cause performance issues with pagination
        // If performance becomes a concern, consider using separate queries for order items
        Page<Order> orderPage;

        if (status != null) {
            orderPage = orderRepository.findByStatusWithOrderItems(status, pageable);
        } else {
            orderPage = orderRepository.findAllWithOrderItems(pageable);
        }

        return orderPage.map(OrderDto::of);
    }

    @Override
    public OrderDto updateOrderStatus(Long id, OrderStatus status) {
        // Load order with orderItems and products for complete information
        Order order = orderRepository.findWithOrderItemsById(id)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND, "Order not found: " + id));

        order.updateStatus(status);
        Order savedOrder = orderRepository.save(order);

        return OrderDto.of(savedOrder);
    }
}