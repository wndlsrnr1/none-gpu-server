package meetings.payment.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.payment.entity.Payment;
import meetings.payment.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 서비스 계층에서 사용되는 결제 데이터 전송 객체(DTO) / DTO for payment response in service layer.
 *
 * <p>
 * 맥락: 결제 정보를 서비스 간 또는 컨트롤러로 전달할 때 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>결제 상세 정보(금액, 상태, PG 연동 정보 등) 유지</li>
 *   <li>Payment 엔티티로부터 DTO 생성을 위한 정적 팩토리 메서드 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Payment Entity -> PaymentDto -> PaymentResponse
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentDto {
    private Long id;
    private Long orderId;
    private BigDecimal amount;
    private String pgTransactionId;
    private PaymentStatus status;
    private String pgProvider;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static PaymentDto of(Payment payment) {
        return PaymentDto.builder()
                .id(payment.getId())
                .orderId(payment.getOrderId())
                .amount(payment.getAmount())
                .pgTransactionId(payment.getPgTransactionId())
                .status(payment.getStatus())
                .pgProvider(payment.getPgProvider())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}
