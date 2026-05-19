package meetings.payment.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.event.PaymentSuccessEvent;
import meetings.payment.client.PaymentClient;
import meetings.payment.client.model.PaymentResult;
import meetings.payment.entity.Payment;
import meetings.payment.enums.PaymentStatus;
import meetings.payment.repository.PaymentRepository;
import meetings.payment.service.model.PaymentDto;
import meetings.payment.service.model.PaymentRequestDto;
import meetings.payment.service.model.PaymentSuccessDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Payment Service Tests")
class PaymentServiceTest {

        private static final Long ORDER_ID = 1L;
        private static final BigDecimal AMOUNT = new BigDecimal("10000.00");
        private static final Long PAYMENT_ID = 1L;

        /**
         * Common test data generation
         */
        private Payment createPendingPayment() {
                return Payment.builder()
                                .id(PAYMENT_ID)
                                .orderId(ORDER_ID)
                                .amount(AMOUNT)
                                .status(PaymentStatus.PENDING)
                                .pgProvider("MOCK_PG")
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();
        }

        private Payment createAwaitingCallbackPayment() {
                return Payment.builder()
                                .id(PAYMENT_ID)
                                .orderId(ORDER_ID)
                                .amount(AMOUNT)
                                .status(PaymentStatus.AWAITING_CALLBACK)
                                .pgProvider("MOCK_PG")
                                .pgTransactionId("MOCK_TXN_12345")
                                .metadata("{\"mock\": true}")
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();
        }

        private Payment createSuccessPayment() {
                return Payment.builder()
                                .id(PAYMENT_ID)
                                .orderId(ORDER_ID)
                                .amount(AMOUNT)
                                .status(PaymentStatus.SUCCESS)
                                .pgProvider("MOCK_PG")
                                .pgTransactionId("MOCK_TXN_12345")
                                .metadata("{\"mock\": true}")
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();
        }

        /**
         * Method A: Unit Test
         * Fast execution, isolated testing of business logic.
         * Validates "Did the business logic call publishEvent?"
         */
        @Nested
        @DisplayName("Method A: Unit Test (Pure Mockito)")
        @ExtendWith(MockitoExtension.class)
        class UnitTest {

                @Mock
                private PaymentRepository paymentRepository;

                @Mock
                private PaymentClient paymentClient;

                @Mock
                private ApplicationEventPublisher eventPublisher;

                @InjectMocks
                private PaymentServiceImpl paymentService;

                private Payment payment;
                private Payment awaitingPayment;
                private Payment successPayment;

                @BeforeEach
                void setUp() {
                        payment = createPendingPayment();
                        awaitingPayment = createAwaitingCallbackPayment();
                        successPayment = createSuccessPayment();
                }

                @Test
                @DisplayName("processPayment: Should update to AWAITING_CALLBACK and NOT publish event")
                void testProcessPayment_Success_NoEventPublished() {
                        // Given
                        PaymentRequestDto requestDto = PaymentRequestDto.builder()
                                        .orderId(ORDER_ID)
                                        .amount(AMOUNT)
                                        .paymentMethod("CARD")
                                        .build();

                        String pgTransactionId = "MOCK_TXN_12345";
                        String metadata = "{\"mock\": true}";
                        PaymentResult successResult = PaymentResult.success(pgTransactionId, metadata);

                        when(paymentRepository.findByOrderId(ORDER_ID))
                                        .thenReturn(Collections.emptyList()); // No existing payment
                        when(paymentRepository.createPendingPayment(ORDER_ID, AMOUNT, "MOCK_PG"))
                                        .thenReturn(payment);
                        when(paymentClient.processPayment(ORDER_ID, AMOUNT))
                                        .thenReturn(successResult);
                        when(paymentRepository.findById(anyLong()))
                                        .thenReturn(Optional.of(awaitingPayment));

                        // When
                        PaymentDto result = paymentService.processPayment(requestDto);

                        // Then: Status should be AWAITING_CALLBACK, not SUCCESS
                        assertThat(result.getStatus()).isEqualTo(PaymentStatus.AWAITING_CALLBACK);

                        // KEY POINT: Event should NOT be published in processPayment
                        verify(eventPublisher, never()).publishEvent(any(PaymentSuccessEvent.class));

                        // Verify updateToAwaitingCallback was called (not updateToSuccess)
                        verify(paymentRepository).updateToAwaitingCallback(payment.getId(), pgTransactionId, metadata);
                        verify(paymentRepository, never()).updateToSuccess(any(), any(), any());
                }

                @Test
                @DisplayName("processPayment: Should throw exception on PG failure")
                void testProcessPayment_PgFailure() {
                        // Given
                        PaymentRequestDto requestDto = PaymentRequestDto.builder()
                                        .orderId(ORDER_ID)
                                        .amount(AMOUNT)
                                        .paymentMethod("CARD")
                                        .build();

                        String errorMessage = "Insufficient funds";
                        String metadata = "{\"error\": \"insufficient_funds\"}";
                        PaymentResult failedResult = PaymentResult.fail(errorMessage, metadata);

                        when(paymentRepository.findByOrderId(ORDER_ID))
                                        .thenReturn(Collections.emptyList());
                        when(paymentRepository.createPendingPayment(ORDER_ID, AMOUNT, "MOCK_PG"))
                                        .thenReturn(payment);
                        when(paymentClient.processPayment(ORDER_ID, AMOUNT))
                                        .thenReturn(failedResult);

                        // When & Then
                        ClientException exception = assertThrows(ClientException.class,
                                        () -> paymentService.processPayment(requestDto));

                        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.PAYMENT_FAILED);

                        // Verify event was NEVER published
                        verify(eventPublisher, never()).publishEvent(any());
                }

                @Test
                @DisplayName("processPayment: Should throw exception when payment already processed")
                void testProcessPayment_AlreadyProcessed() {
                        // Given
                        PaymentRequestDto requestDto = PaymentRequestDto.builder()
                                        .orderId(ORDER_ID)
                                        .amount(AMOUNT)
                                        .paymentMethod("CARD")
                                        .build();

                        when(paymentRepository.findByOrderId(ORDER_ID))
                                        .thenReturn(List.of(awaitingPayment)); // Already AWAITING_CALLBACK

                        // When & Then
                        ClientException exception = assertThrows(ClientException.class,
                                        () -> paymentService.processPayment(requestDto));

                        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                        assertThat(exception.getMessage()).contains("already processed");

                        // Verify no payment was created
                        verify(paymentRepository, never()).createPendingPayment(any(), any(), any());
                }

                @Test
                @DisplayName("confirmPayment: Should update payment and publish event")
                void testConfirmPayment_Success() {
                        // Given
                        PaymentSuccessDto successDto = PaymentSuccessDto.builder()
                                        .paymentKey("payment_key_123")
                                        .orderId(ORDER_ID)
                                        .build();

                        PaymentResult successResult = PaymentResult.success("TXN_123", "{}");

                        when(paymentRepository.findByOrderId(ORDER_ID))
                                        .thenReturn(List.of(awaitingPayment)); // Existing AWAITING_CALLBACK payment
                        when(paymentClient.verifyPayment("payment_key_123", ORDER_ID, AMOUNT))
                                        .thenReturn(successResult);
                        when(paymentRepository.findById(anyLong()))
                                        .thenReturn(Optional.of(successPayment));

                        // When
                        paymentService.confirmPayment(successDto);

                        // Then: Event should be published ONLY in confirmPayment
                        verify(eventPublisher, times(1)).publishEvent(any(PaymentSuccessEvent.class));
                        verify(paymentRepository).updateToSuccess(eq(PAYMENT_ID), eq("TXN_123"), eq("{}"));
                }

                @Test
                @DisplayName("confirmPayment: Should throw exception when no awaiting payment found")
                void testConfirmPayment_NoAwaitingPayment() {
                        // Given
                        PaymentSuccessDto successDto = PaymentSuccessDto.builder()
                                        .paymentKey("payment_key_123")
                                        .orderId(ORDER_ID)
                                        .build();

                        when(paymentRepository.findByOrderId(ORDER_ID))
                                        .thenReturn(List.of(payment)); // Only PENDING payment, not AWAITING_CALLBACK

                        // When & Then
                        ClientException exception = assertThrows(ClientException.class,
                                        () -> paymentService.confirmPayment(successDto));

                        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                        assertThat(exception.getMessage()).contains("No awaiting payment found");

                        // Verify no event was published
                        verify(eventPublisher, never()).publishEvent(any());
                }

                @Test
                @DisplayName("getPayment: Should return payment DTO")
                void testGetPayment_Success() {
                        when(paymentRepository.findById(PAYMENT_ID))
                                        .thenReturn(Optional.of(successPayment));

                        PaymentDto result = paymentService.getPayment(PAYMENT_ID);

                        assertThat(result.getId()).isEqualTo(PAYMENT_ID);
                }

                @Test
                @DisplayName("getPaymentsByOrderId: Should return list of DTOs")
                void testGetPaymentsByOrderId_Success() {
                        when(paymentRepository.findByOrderId(ORDER_ID))
                                        .thenReturn(List.of(successPayment));

                        List<PaymentDto> results = paymentService.getPaymentsByOrderId(ORDER_ID);

                        assertThat(results).hasSize(1);
                }
        }

        /**
         * Method B: Integration Test
         * Validates "Was the event actually published and captured by the system?"
         * Uses Spring Context and @RecordApplicationEvents.
         */
        @Nested
        @DisplayName("Method B: Integration Test (Spring Event)")
        @ActiveProfiles("test")
        @RecordApplicationEvents
        @ContextConfiguration(classes = { PaymentServiceImpl.class })
        // Alternatively use @SpringBootTest if full context is needed, but
        // ContextConfiguration is faster for service tests
        @ExtendWith(SpringExtension.class)
        class IntegrationTest {

                @Autowired
                private ApplicationEvents events; // Spring Boot Test tool to capture events

                @Autowired
                private PaymentService paymentService;

                @MockBean
                private PaymentRepository paymentRepository;

                @MockBean
                private PaymentClient paymentClient;

                private Payment payment;
                private Payment awaitingPayment;
                private Payment successPayment;

                @BeforeEach
                void setUp() {
                        payment = createPendingPayment();
                        awaitingPayment = createAwaitingCallbackPayment();
                        successPayment = createSuccessPayment();
                }

                @Test
                @DisplayName("processPayment: Should NOT publish event (event only in callback)")
                void testProcessPayment_NoEventPublished() {
                        // Given
                        PaymentRequestDto requestDto = PaymentRequestDto.builder()
                                        .orderId(ORDER_ID)
                                        .amount(AMOUNT)
                                        .paymentMethod("CARD")
                                        .build();

                        PaymentResult successResult = PaymentResult.success("MOCK_TXN_12345", "{\"mock\": true}");

                        when(paymentRepository.findByOrderId(ORDER_ID))
                                        .thenReturn(Collections.emptyList());
                        when(paymentRepository.createPendingPayment(ORDER_ID, AMOUNT, "MOCK_PG"))
                                        .thenReturn(payment);
                        when(paymentClient.processPayment(ORDER_ID, AMOUNT))
                                        .thenReturn(successResult);
                        when(paymentRepository.findById(anyLong()))
                                        .thenReturn(Optional.of(awaitingPayment));

                        // When
                        paymentService.processPayment(requestDto);

                        // Then: No PaymentSuccessEvent should be published in processPayment
                        long count = events.stream(PaymentSuccessEvent.class).count();
                        assertThat(count).as("processPayment should NOT publish PaymentSuccessEvent").isEqualTo(0);
                }

                @Test
                @DisplayName("confirmPayment: Should capture published event in ApplicationEvents")
                void testConfirmPayment_EventCapture() {
                        // Given
                        PaymentSuccessDto successDto = PaymentSuccessDto.builder()
                                        .paymentKey("payment_key_123")
                                        .orderId(ORDER_ID)
                                        .build();

                        PaymentResult successResult = PaymentResult.success("MOCK_TXN_12345", "{\"mock\": true}");

                        when(paymentRepository.findByOrderId(ORDER_ID))
                                        .thenReturn(List.of(awaitingPayment));
                        when(paymentClient.verifyPayment("payment_key_123", ORDER_ID, AMOUNT))
                                        .thenReturn(successResult);
                        when(paymentRepository.findById(anyLong()))
                                        .thenReturn(Optional.of(successPayment));

                        // When
                        paymentService.confirmPayment(successDto);

                        // Then: Check captured events - only confirmPayment should publish
                        long count = events.stream(PaymentSuccessEvent.class).count();
                        assertThat(count).as("Should capture exactly one PaymentSuccessEvent").isEqualTo(1);

                        PaymentSuccessEvent capturedEvent = events.stream(PaymentSuccessEvent.class)
                                        .findFirst()
                                        .orElseThrow();

                        assertThat(capturedEvent.getOrderId()).isEqualTo(ORDER_ID);
                        assertThat(capturedEvent.getPgTransactionId()).isEqualTo("MOCK_TXN_12345");
                }
        }
}
