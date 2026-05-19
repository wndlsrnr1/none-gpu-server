package meetings.payment.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.payment.service.model.PaymentRequestDto;

import java.math.BigDecimal;

/**
 * 결제 요청 정보를 담는 컨트롤러 DTO / Controller DTO for payment request.
 *
 * <p>
 * 맥락: 클라이언트로부터 결제할 주문 ID와 금액 정보를 수신합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>결제 요청 데이터 유지</li>
 *   <li>입력 값 유효성 검증 (금액 최소값 등)</li>
 *   <li>서비스 계층 DTO로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Client (JSON) -> PaymentRequest -> PaymentRequestDto
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "결제 요청 / Payment Request")
public class PaymentRequest {

    @NotNull
    @Schema(description = "주문 ID / Order ID", example = "12345")
    private Long orderId;

    @NotNull
    @DecimalMin("0.01")
    @Schema(description = "결제 금액 / Payment Amount", example = "10000")
    private BigDecimal amount;

    @Schema(description = "결제 수단 / Payment Method", example = "CARD")
    private String paymentMethod;

    /**
     * Converts to Service DTO.
     */
    public PaymentRequestDto toDto() {
        return PaymentRequestDto.builder()
                .orderId(orderId)
                .amount(amount)
                .paymentMethod(paymentMethod)
                .build();
    }
}
