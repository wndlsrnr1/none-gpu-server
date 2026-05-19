package meetings.order.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.order.entity.OrderItem;

import java.math.BigDecimal;

/**
 * 서비스 계층에서 사용되는 주문 항목 데이터 전송 객체(DTO) / DTO for order item response in service layer.
 *
 * <p>
 * 맥락: 주문 내의 개별 상품 항목 정보를 서비스 간 또는 컨트롤러로 전달할 때 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 항목의 상세 정보(상품 ID, 이름, 구매 당시 가격, 수량) 보유</li>
 *   <li>OrderItem 엔티티로부터 DTO 생성을 위한 팩토리 메서드 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: OrderItem Entity -> OrderItemDto -> OrderDto -> Controller
 *
 * <p>
 * 부작용: 없음 (순수 데이터 전달 객체)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemDto {
    private Long id;
    private Long productId;
    private String productName;
    private Integer quantity;
    private BigDecimal price;

    /**
     * Converts an OrderItem entity to OrderItemDto.
     * 
     * @param orderItem OrderItem entity (must not be null)
     * @return OrderItemDto instance
     */
    public static OrderItemDto of(OrderItem orderItem) {
        return OrderItemDto.builder()
                .id(orderItem.getId())
                .productId(orderItem.getProduct().getId())
                .productName(orderItem.getProduct().getName())
                .quantity(orderItem.getQuantity())
                .price(orderItem.getPrice())
                .build();
    }
}