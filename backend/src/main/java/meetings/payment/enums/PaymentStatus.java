package meetings.payment.enums;

/**
 * 결제 상태를 나타내는 열거형 / Enum defining the status of a payment.
 *
 * <p>
 * 맥락: 결제 요청부터 대기, 성공, 실패, 취소까지의 상태를 정의합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>결제 진행 상태 표현</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Payment Entity -> PaymentStatus -> Service/Client
 *
 * <p>
 * 부작용: 결제 처리 로직의 흐름 제어
 */
public enum PaymentStatus {
    /** Payment is pending */
    PENDING,

    /** PG payment succeeded, awaiting callback confirmation */
    AWAITING_CALLBACK,

    /** Payment was successful */
    SUCCESS,

    /** Payment failed */
    FAILED,

    /** Payment was cancelled */
    CANCELLED
}
