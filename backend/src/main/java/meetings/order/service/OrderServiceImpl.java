package meetings.order.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.User;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.enums.OrderStatus;
import meetings.order.entity.Order;
import meetings.order.entity.OrderItem;
import meetings.order.repository.OrderRepository;
import meetings.order.service.model.OrderCreateRequestDto;
import meetings.order.service.model.OrderDto;
import meetings.order.service.model.OrderItemCreateRequestDto;
import meetings.product.entity.Product;
import meetings.product.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * OrderService 인터페이스의 구현체입니다.
 * Implementation of OrderService.
 *
 * <p>
 * 맥락: 주문 생성 및 관련 비즈니스 로직을 처리하는 서비스 계층입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 생성 요청 검증(현재 단일 항목 구매 제한 등)</li>
 *   <li>상품 정보 조회 및 총 주문 금액 계산</li>
 *   <li>Order 및 OrderItem 엔티티 생성 및 영속화</li>
 *   <li>결제 대기 상태(PENDING)의 주문 생성</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: User, OrderCreateRequestDto -> OrderServiceImpl -> OrderRepository -> OrderDto
 *
 * <p>
 * 부작용: 데이터베이스 orders 및 order_items 테이블에 레코드 저장 (트랜잭션 처리)
 */
@Service
@RequiredArgsConstructor
@Transactional
public class OrderServiceImpl implements OrderService {

        private final OrderRepository orderRepository;
        private final ProductRepository productRepository;

        @Override
        public OrderDto createOrder(User user, OrderCreateRequestDto requestDto) {
                // 3) Validation: Current requirement - only one item per order
                if (requestDto.getOrderItems() == null || requestDto.getOrderItems().isEmpty()) {
                        throw new ClientException(ErrorCode.BAD_REQUEST, "Order items cannot be empty");
                }
                if (requestDto.getOrderItems().size() > 1) {
                        throw new ClientException(ErrorCode.BAD_REQUEST,
                                        "Currently only one item per order is supported. Got: "
                                                        + requestDto.getOrderItems().size());
                }

                // 4) Process order items and calculate total price
                List<OrderItem> orderItems = new ArrayList<>();
                BigDecimal totalPrice = BigDecimal.ZERO;

                for (OrderItemCreateRequestDto itemDto : requestDto.getOrderItems()) {
                        // Validate product exists
                        Product product = productRepository.findById(itemDto.getProductId())
                                        .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                                                        "Product not found: " + itemDto.getProductId()));

                        // Validate quantity
                        if (itemDto.getQuantity() == null || itemDto.getQuantity() <= 0) {
                                throw new ClientException(ErrorCode.BAD_REQUEST,
                                                "Quantity must be greater than zero. Product ID: " + product.getId());
                        }

                        // Calculate item total (quantity * price)
                        BigDecimal itemTotal = product.getPrice().multiply(BigDecimal.valueOf(itemDto.getQuantity()));
                        totalPrice = totalPrice.add(itemTotal);

                        // Create OrderItem entity
                        OrderItem orderItem = OrderItem.builder()
                                        .product(product)
                                        .quantity(itemDto.getQuantity())
                                        .price(product.getPrice())
                                        .build();

                        orderItems.add(orderItem);
                }

                // 5) Create order entity (PENDING status)
                Order order = Order.builder()
                                .user(user)
                                .totalPrice(totalPrice)
                                .status(OrderStatus.PENDING)
                                .build();

                // 6) Add order items to order (manages bidirectional relationship)
                for (OrderItem orderItem : orderItems) {
                        order.addOrderItem(orderItem);
                }

                // 7) Save order (cascade will save order items)
                Order savedOrder = orderRepository.save(order);

                // 8) Reload order with orderItems for DTO conversion
                Order orderWithItems = orderRepository.findWithOrderItemsById(savedOrder.getId())
                                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                                                "Order not found after save: " + savedOrder.getId()));

                // 9) Return DTO
                return OrderDto.of(orderWithItems);
        }
}