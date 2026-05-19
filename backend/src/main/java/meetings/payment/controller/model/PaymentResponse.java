package meetings.payment.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.payment.enums.PaymentStatus;
import meetings.payment.service.model.PaymentDto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 결제 응답 정보를 담는 컨트롤러 DTO / Controller DTO for payment response.
 *
 * <p>
 * 맥락: 결제 처리 결과 및 상태 정보를 클라이언트에게 반환할 때 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>결제 상세 정보(ID, 주문 ID, 금액, PG 거래 ID, 상태 등) 유지</li>
 *   <li>서비스 DTO로부터 응답 DTO 생성을 위한 정적 팩토리 메서드 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: PaymentDto -> PaymentResponse -> Client (JSON)
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "결제 응답 / Payment Response")
public class PaymentResponse {

    @Schema(description = "결제 ID / Payment ID", example = "1")
    private Long id;

    @Schema(description = "주문 ID / Order ID", example = "12345")
    private Long orderId;

    @Schema(description = "결제 금액 / Payment Amount", example = "10000")
    private BigDecimal amount;

    @Schema(description = "PG 거래 ID / PG Transaction ID", example = "tgen_20240101...")
    private String pgTransactionId;

    @Schema(description = "결제 상태 / Payment Status", example = "SUCCESS")
    private PaymentStatus status;

    @Schema(description = "PG 제공자 / PG Provider", example = "MOCK_PG")
    private String pgProvider;

    @Schema(description = "생성 일시 / Created At")
    private LocalDateTime createdAt;

    /**
     * Converts from Service DTO.
     */
    public static PaymentResponse of(PaymentDto dto) {
        return PaymentResponse.builder()
                .id(dto.getId())
                .orderId(dto.getOrderId())
                .amount(dto.getAmount())
                .pgTransactionId(dto.getPgTransactionId())
                .status(dto.getStatus())
                .pgProvider(dto.getPgProvider())
                .createdAt(dto.getCreatedAt())
                .build();
    }
}
