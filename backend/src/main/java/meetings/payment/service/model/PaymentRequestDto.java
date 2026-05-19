package meetings.payment.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 서비스 계층에서 결제 요청 처리를 위해 사용하는 DTO / DTO for payment request in service layer.
 *
 * <p>
 * 맥락: 결제 요청 프로세스를 시작하기 위해 필요한 주문 정보 및 결제 수단 정보를 전달합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 ID, 결제 금액, 결제 수단 정보 유지</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: PaymentRequest -> PaymentRequestDto -> PaymentServiceImpl
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequestDto {
    private Long orderId;
    private BigDecimal amount;
    private String paymentMethod; // e.g., CARD, VIRTUAL_ACCOUNT
}
