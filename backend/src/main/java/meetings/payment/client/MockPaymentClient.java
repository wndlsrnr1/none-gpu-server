package meetings.payment.client;

import meetings.payment.client.model.PaymentResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * 테스트 및 개발을 위한 결제 클라이언트 모의(Mock) 구현체 / Mock implementation of PaymentClient for testing and development.
 * <p>
 * 맥락: 실제 PG사 연동 없이 결제 프로세스를 시뮬레이션하여 개발 및 테스트 효율성을 높입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>성공적인 결제 처리 시뮬레이션</li>
 *   <li>가상의 PG 거래 ID 및 메타데이터 생성</li>
 *   <li>결제 확인 요청에 대해 항상 성공 결과 반환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: PaymentService -> MockPaymentClient -> PaymentResult (Success)
 *
 * <p>
 * 부작용: 실제 결제는 발생하지 않으며 로그와 결과값만 반환됨
 */
@Component
public class MockPaymentClient implements PaymentClient {

    @Override
    public PaymentResult processPayment(Long orderId, BigDecimal amount) {
        // Simulate PG processing
        String transactionId = "MOCK_" + UUID.randomUUID().toString();
        String metadata = String.format("{\"mock\": true, \"orderId\": %d, \"amount\": %s}", orderId, amount);

        return PaymentResult.success(transactionId, metadata);
    }

    @Override
    public PaymentResult verifyPayment(String paymentKey, Long orderId, BigDecimal amount) {
        // Simulate PG verification
        String metadata = String.format("{\"mock_verify\": true, \"paymentKey\": \"%s\"}", paymentKey);

        // In a real implementation, we would call the PG API to verify the payment
        return PaymentResult.success(paymentKey, metadata);
    }
}
