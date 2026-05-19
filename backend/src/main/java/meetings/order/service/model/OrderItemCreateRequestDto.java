package meetings.order.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 서비스 계층에서 주문 항목 생성을 요청할 때 사용하는 DTO / DTO for order item creation request in service layer.
 *
 * <p>
 * 맥락: 주문 생성 시 각 개별 상품의 ID와 구매 수량 정보를 전달합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>구매할 상품의 식별자 및 수량 정보 유지</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: OrderItemCreateRequest -> OrderItemCreateRequestDto -> OrderServiceImpl
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemCreateRequestDto {
    private Long productId;
    private Integer quantity;
}