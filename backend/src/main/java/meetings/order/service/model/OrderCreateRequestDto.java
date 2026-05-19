package meetings.order.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 서비스 계층에서 주문 생성을 요청할 때 사용하는 DTO / DTO for order creation request in service layer.
 *
 * <p>
 * 맥락: 주문 생성 비즈니스 로직을 수행하기 위해 필요한 사용자 및 상품 항목 정보를 전달합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문자 ID 및 주문할 상품 항목 목록 데이터 유지</li>
 *   <li>서비스 계층의 입력 값 규격 정의</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: OrderCreateRequest -> OrderCreateRequestDto -> OrderServiceImpl
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreateRequestDto {
    private Long userId;
    private List<OrderItemCreateRequestDto> orderItems;
}