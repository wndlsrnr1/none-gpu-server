package meetings.payment.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 서비스 계층에서 결제 성공 확인 처리를 위해 사용하는 DTO / DTO for payment success confirmation in service layer.
 *
 * <p>
 * 맥락: PG사로부터 받은 결제 키와 주문 ID를 전달하여 최종 승인 처리를 요청할 때 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>PG 결제 키 및 주문 식별자 정보 유지</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: PaymentSuccessRequest -> PaymentSuccessDto -> PaymentServiceImpl
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentSuccessDto {
    private String paymentKey;
    private Long orderId;
}
