package meetings.payment.client;

import meetings.payment.client.model.PaymentResult;

import java.math.BigDecimal;

/**
 * 외부 결제 게이트웨이(PG) 연동을 위한 클라이언트 인터페이스 / Interface for Payment Client integration.
 * <p>
 * 맥락: 다양한 결제 제공사(Toss, Iamport 등)와의 통신을 추상화하여 도메인 로직과 분리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>외부 PG사로의 결제 요청 전송</li>
 *   <li>결제 결과 및 승인 내역 검증 통신 정의</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: PaymentService -> PaymentClient -> External PG API
 *
 * <p>
 * 부작용: 외부 API 네트워크 통신 발생
 */
public interface PaymentClient {

    /**
     * Process a payment request.
     * 
     * @param orderId The order ID
     * @param amount  The payment amount
     * @return The result of the payment processing
     */
    PaymentResult processPayment(Long orderId, BigDecimal amount);

    /**
     * Handle payment callback/webhook from PG.
     * 
     * @param paymentKey The payment key/transaction ID from PG
     * @param orderId    The order ID
     * @param amount     The amount
     * @return The result of the payment verification
     */
    PaymentResult verifyPayment(String paymentKey, Long orderId, BigDecimal amount);
}
