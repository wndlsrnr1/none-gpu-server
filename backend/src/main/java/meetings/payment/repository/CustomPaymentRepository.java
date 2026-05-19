package meetings.payment.repository;

import meetings.payment.entity.Payment;

import java.math.BigDecimal;

/**
 * 결제 엔티티에 대한 사용자 정의 리포지토리 인터페이스 / Custom repository interface for Payment entity.
 *
 * <p>
 * 맥락: 표준 JpaRepository에서 제공하지 않는 복잡한 상태 변경 로직이나 쿼리를 정의합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>결제 상태 전이(PENDING -> SUCCESS 등) 메서드 정의</li>
 *   <li>영속성 컨텍스트 관리가 필요한 복잡한 업데이트 작업 정의</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> CustomPaymentRepository -> Implementation (QueryDSL/EntityManager)
 *
 * <p>
 * 부작용: 데이터베이스 상태 변경
 */
public interface CustomPaymentRepository {

    /**
     * Creates a new pending payment.
     */
    Payment createPendingPayment(Long orderId, BigDecimal amount, String pgProvider);

    /**
     * Updates the payment status to AWAITING_CALLBACK.
     * Called when PG payment request succeeds, waiting for callback confirmation.
     */
    void updateToAwaitingCallback(Long paymentId, String pgTransactionId, String metadata);

    /**
     * Updates the payment status to SUCCESS.
     */
    void updateToSuccess(Long paymentId, String pgTransactionId, String metadata);

    /**
     * Updates the payment status to FAILED.
     */
    void updateToFailed(Long paymentId, String metadata);

    /**
     * Updates the payment status to CANCELLED.
     */
    void updateToCancelled(Long paymentId, String metadata);
}
