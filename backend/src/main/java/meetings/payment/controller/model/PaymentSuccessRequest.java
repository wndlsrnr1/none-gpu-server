package meetings.payment.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.payment.service.model.PaymentSuccessDto;

/**
 * 결제 성공 확인 요청 정보를 담는 컨트롤러 DTO / Controller DTO for payment success confirmation request.
 *
 * <p>
 * 맥락: PG사 결제창에서 결제 완료 후, 클라이언트가 서버로 결제 승인을 최종 요청할 때 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>PG 결제 키 및 주문 ID 정보 유지</li>
 *   <li>서비스 계층 DTO로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Client (JSON) -> PaymentSuccessRequest -> PaymentSuccessDto
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "결제 성공 확인 요청 / Payment Success Confirmation Request")
public class PaymentSuccessRequest {

    @NotBlank
    @Schema(description = "PG 결제 키 / PG Payment Key", example = "MOCK_3d75dbd5-3be7-4ca1-b65d-d2486af70389")
    private String paymentKey;

    @NotNull
    @Schema(description = "주문 ID / Order ID", example = "2")
    private Long orderId;

    /**
     * Converts to Service DTO.
     */
    public PaymentSuccessDto toDto() {
        return PaymentSuccessDto.builder()
                .paymentKey(paymentKey)
                .orderId(orderId)
                .build();
    }
}
