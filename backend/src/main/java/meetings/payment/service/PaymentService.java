package meetings.payment.service;

import meetings.payment.service.model.PaymentDto;
import meetings.payment.service.model.PaymentRequestDto;
import meetings.payment.service.model.PaymentSuccessDto;

import java.util.List;

/**
 * 결제 비즈니스 로직을 처리하는 서비스 인터페이스 / Service interface for handling payment business logic.
 *
 * <p>
 * 맥락: 결제 요청, 성공 확인, 조회 등 결제 도메인의 핵심 비즈니스 계약을 정의합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>결제 요청 프로세스 시작 및 결제 정보 생성</li>
 *   <li>PG사 결제 완료 후 시스템 내 최종 확인 및 처리</li>
 *   <li>결제 내역 조회 기능 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> PaymentService -> Repository / PG Client
 *
 * <p>
 * 부작용: 결제 정보 DB 저장 및 상태 업데이트, 결제 성공 이벤트 발행
 */
public interface PaymentService {

    /**
     * Process a new payment request.
     * 
     * @param requestDto Payment request data
     * @return Processed payment information
     */
    PaymentDto processPayment(PaymentRequestDto requestDto);

    /**
     * Confirm payment success after PG verification.
     * 
     * @param successDto Payment success confirmation data (paymentKey, orderId)
     * @return Verified payment information
     */
    PaymentDto confirmPayment(PaymentSuccessDto successDto);

    /**
     * Get payment by ID.
     * 
     * @param paymentId Payment ID
     * @return Payment information
     */
    PaymentDto getPayment(Long paymentId);

    /**
     * Get all payments for a specific order.
     * 
     * @param orderId Order ID
     * @return List of payment information
     */
    List<PaymentDto> getPaymentsByOrderId(Long orderId);
}
