package meetings.global.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;

/**
 * 결제 성공 이벤트를 나타내는 클래스 / Event published when a payment is successfully processed.
 * 
 * <p>
 * 맥락: 외부 PG사를 통해 결제가 성공적으로 완료되었을 때 시스템 내부로 통보하기 위해 발행됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>결제된 주문 ID 및 결제 금액 정보 유지</li>
 *   <li>PG 거래 식별자(PG Transaction ID) 전달</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Payment Service -> PaymentSuccessEvent -> Order/Wallet Domain Listeners
 *
 * <p>
 * 부작용: 주문 상태 변경 및 리소스 지급 프로세스 시작
 */
@Getter
public class PaymentSuccessEvent extends ApplicationEvent {

    /** ID of the order associated with the payment */
    private final Long orderId;

    /** Payment amount */
    private final BigDecimal amount;

    /** Transaction ID from the Payment Gateway */
    private final String pgTransactionId;

    /**
     * Create a new PaymentSuccessEvent.
     * 
     * @param source          The object on which the event initially occurred
     *                        (never {@code null})
     * @param orderId         ID of the order associated with the payment
     * @param amount          Payment amount
     * @param pgTransactionId Transaction ID from the Payment Gateway
     */
    public PaymentSuccessEvent(Object source, Long orderId, BigDecimal amount, String pgTransactionId) {
        super(source);
        this.orderId = orderId;
        this.amount = amount;
        this.pgTransactionId = pgTransactionId;
    }
}
