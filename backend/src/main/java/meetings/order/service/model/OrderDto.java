package meetings.order.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.global.enums.OrderStatus;
import meetings.order.entity.Order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 서비스 계층에서 사용되는 주문 데이터 전송 객체(DTO) / DTO for order response in service layer.
 *
 * <p>
 * 맥락: 주문의 전체 상태 및 상세 항목 정보를 서비스 간 또는 컨트롤러로 전달할 때 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 고유 식별자, 총 금액, 주문 상태, 시간 정보 제공</li>
 *   <li>주문에 포함된 상세 항목(OrderItemDto) 목록 유지</li>
 *   <li>Order 엔티티로부터 DTO 생성을 위한 정적 팩토리 메서드 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Order Entity -> OrderDto -> OrderResponse
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderDto {
    private Long id;
    private Long userId;
    private BigDecimal totalPrice;
    private List<OrderItemDto> orderItems;
    private OrderStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Converts an Order entity to OrderDto.
     * 
     * <p>
     * This method extracts order information including all order items.
     * Order items must be loaded (not lazy) for this conversion to work properly.
     * 
     * @param order Order entity (must not be null, orderItems must be loaded)
     * @return OrderDto instance
     */
    public static OrderDto of(Order order) {
        List<OrderItemDto> orderItemDtos = order.getOrderItems().stream()
                .map(OrderItemDto::of)
                .collect(Collectors.toList());

        return OrderDto.builder()
                .id(order.getId())
                .userId(order.getUser().getId())
                .totalPrice(order.getTotalPrice())
                .orderItems(orderItemDtos)
                .status(order.getStatus())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}