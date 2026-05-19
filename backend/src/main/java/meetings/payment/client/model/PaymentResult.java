package meetings.payment.client.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.payment.enums.PaymentStatus;

/**
 * 결제 처리 결과를 담는 모델 클래스 / Result model for payment operations.
 * <p>
 * 맥락: PG사와의 통신 결과(성공 여부, 거래 ID, 에러 메시지 등)를 서비스 계층으로 전달합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>결제 상태, PG 거래 식별자, 메타데이터 정보 유지</li>
 *   <li>성공/실패 결과 생성을 위한 정적 팩토리 메서드 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: PaymentClient -> PaymentResult -> PaymentService
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResult {

    private String pgTransactionId;
    private PaymentStatus status;
    private String metadata;
    private String errorMessage;

    /**
     * Creates a successful payment result.
     * 
     * @param pgTransactionId The transaction ID from the PG
     * @param metadata        Additional metadata
     * @return A successful PaymentResult
     */
    public static PaymentResult success(String pgTransactionId, String metadata) {
        return PaymentResult.builder()
                .pgTransactionId(pgTransactionId)
                .status(PaymentStatus.SUCCESS)
                .metadata(metadata)
                .build();
    }

    /**
     * Creates a failed payment result.
     * 
     * @param errorMessage The error message
     * @param metadata     Additional metadata
     * @return A failed PaymentResult
     */
    public static PaymentResult fail(String errorMessage, String metadata) {
        return PaymentResult.builder()
                .status(PaymentStatus.FAILED)
                .metadata(metadata)
                .errorMessage(errorMessage)
                .build();
    }
}
