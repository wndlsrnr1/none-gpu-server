package meetings.payment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.event.PaymentSuccessEvent;
import meetings.payment.entity.Payment;
import meetings.payment.enums.PaymentStatus;
import meetings.payment.client.PaymentClient;
import meetings.payment.client.model.PaymentResult;
import meetings.payment.repository.PaymentRepository;
import meetings.payment.service.model.PaymentDto;
import meetings.payment.service.model.PaymentRequestDto;
import meetings.payment.service.model.PaymentSuccessDto;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 결제 서비스 인터페이스의 구현체 / Implementation of PaymentService.
 *
 * <p>
 * 맥락: 결제 요청 처리, PG사 연동 결과 검증, 결제 상태 관리 및 성공 이벤트 발행을 처리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>중복 결제 방지 및 결제 전처리</li>
 *   <li>PG 클라이언트를 통한 실제 결제 및 검증 수행</li>
 *   <li>결제 상태 전이 관리(PENDING -> AWAITING_CALLBACK -> SUCCESS/FAILED)</li>
 *   <li>결제 성공 시 PaymentSuccessEvent 발행</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> PaymentServiceImpl -> PaymentClient / PaymentRepository -> PaymentSuccessEvent
 *
 * <p>
 * 부작용: 데이터베이스 payments 테이블 상태 변경, 도메인 이벤트 발행
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentClient paymentClient;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public PaymentDto processPayment(PaymentRequestDto requestDto) {
        // 1. Check if there's already a non-PENDING payment for this order
        List<Payment> existingPayments = paymentRepository.findByOrderId(requestDto.getOrderId());
        boolean hasProcessedPayment = existingPayments.stream()
                .anyMatch(p -> p.getStatus() == PaymentStatus.AWAITING_CALLBACK
                        || p.getStatus() == PaymentStatus.SUCCESS);
        if (hasProcessedPayment) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "Payment already processed for orderId: " + requestDto.getOrderId());
        }

        // 2. Create PENDING payment record
        Payment payment = paymentRepository.createPendingPayment(
                requestDto.getOrderId(),
                requestDto.getAmount(),
                "MOCK_PG" // In real impl, determine from paymentMethod
        );

        try {
            // 3. Call PG to process payment
            PaymentResult result = paymentClient.processPayment(
                    requestDto.getOrderId(),
                    requestDto.getAmount());

            // 4. Update payment record based on result
            if (result.getStatus() == PaymentStatus.SUCCESS) {
                // Update to AWAITING_CALLBACK, NOT SUCCESS
                // Event will be published only in handleCallback
                paymentRepository.updateToAwaitingCallback(
                        payment.getId(), result.getPgTransactionId(), result.getMetadata());

                // Refresh entity
                payment = paymentRepository.findById(payment.getId())
                        .orElseThrow(() -> new ClientException(ErrorCode.PAYMENT_NOT_FOUND,
                                "Payment not found after update"));
            } else {
                paymentRepository.updateToFailed(payment.getId(), result.getMetadata());
                throw new ClientException(ErrorCode.PAYMENT_FAILED, result.getErrorMessage());
            }
        } catch (ClientException e) {
            throw e;
        } catch (Exception e) {
            log.error("Payment processing failed", e);
            // Check if payment was created (id != null)
            if (payment.getId() != null) {
                paymentRepository.updateToFailed(payment.getId(), "{\"error\": \"" + e.getMessage() + "\"}");
            }
            throw e;
        }

        return PaymentDto.of(payment);
    }

    @Override
    public PaymentDto confirmPayment(PaymentSuccessDto successDto) {
        // 1. Find payment with AWAITING_CALLBACK status only
        Payment payment = paymentRepository.findByOrderId(successDto.getOrderId()).stream()
                .filter(p -> p.getStatus() == PaymentStatus.AWAITING_CALLBACK)
                .findFirst()
                .orElseThrow(() -> new ClientException(ErrorCode.BAD_REQUEST,
                        "No awaiting payment found or already processed for orderId: " + successDto.getOrderId()));

        // 2. Verify payment with PG (amount is retrieved from DB)
        PaymentResult result = paymentClient.verifyPayment(
                successDto.getPaymentKey(),
                successDto.getOrderId(),
                payment.getAmount());

        // 3. Update payment status based on verification result
        if (result.getStatus() == PaymentStatus.SUCCESS) {
            paymentRepository.updateToSuccess(payment.getId(), result.getPgTransactionId(), result.getMetadata());

            // Refresh entity
            payment = paymentRepository.findById(payment.getId())
                    .orElseThrow(() -> new ClientException(ErrorCode.PAYMENT_NOT_FOUND,
                            "Payment not found after update"));

            // 4. Publish PaymentSuccessEvent (only place where this event is published)
            eventPublisher.publishEvent(new PaymentSuccessEvent(
                    this,
                    payment.getOrderId(),
                    payment.getAmount(),
                    payment.getPgTransactionId()));
        } else {
            paymentRepository.updateToFailed(payment.getId(), result.getMetadata());
            // Refresh entity
            payment = paymentRepository.findById(payment.getId())
                    .orElseThrow(
                            () -> new ClientException(ErrorCode.PAYMENT_NOT_FOUND, "Payment not found after update"));
        }

        return PaymentDto.of(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentDto getPayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ClientException(ErrorCode.PAYMENT_NOT_FOUND, "Payment not found: " + paymentId));
        return PaymentDto.of(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentDto> getPaymentsByOrderId(Long orderId) {
        return paymentRepository.findByOrderId(orderId).stream()
                .map(PaymentDto::of)
                .collect(Collectors.toList());
    }
}
