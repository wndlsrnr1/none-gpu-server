package meetings.payment.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.common.controller.RestResponse;
import meetings.payment.controller.model.PaymentRequest;
import meetings.payment.controller.model.PaymentResponse;
import meetings.payment.controller.model.PaymentSuccessRequest;
import meetings.payment.service.PaymentService;
import meetings.payment.service.model.PaymentDto;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 결제 관련 엔드포인트를 제공하는 REST API 컨트롤러 / REST API controller for payment-related endpoints.
 *
 * <p>
 * 맥락: 주문에 대한 결제 요청 처리, 결제 성공 확인 및 결제 내역 조회를 담당합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>결제 요청 수신 및 PG사 연동을 위한 서비스 호출</li>
 *   <li>결제 성공 후 최종 확인(Confirm) 처리</li>
 *   <li>결제 ID 및 주문 ID 기반 결제 정보 조회 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Client -> PaymentController -> PaymentService -> PG Client / Database
 *
 * <p>
 * 부작용: 결제 상태 업데이트 및 관련 도메인 이벤트 발행 트리거
 */
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payment", description = "Payment management API")
public class PaymentController {

        private final PaymentService paymentService;

        /**
         * Process a payment request.
         */
        @PostMapping
        @Operation(summary = "결제 요청 / Process Payment", description = "결제를 요청하고 처리합니다. (Mock PG 연동) / Process a payment request (Mock PG integration).")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "결제 성공 / Payment successful"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "잘못된 요청 또는 결제 실패 / Invalid request or payment failed")
        })
        public RestResponse<PaymentResponse> processPayment(@RequestBody @Valid PaymentRequest request) {
                PaymentDto paymentDto = paymentService.processPayment(request.toDto());
                return RestResponse.success(PaymentResponse.of(paymentDto));
        }

        /**
         * Confirm payment success.
         */
        @PostMapping("/success")
        @Operation(summary = "결제 성공 확인 / Confirm Payment Success", description = "PG 결제 성공 후 최종 확인 및 충전 처리. / Confirm payment success and process wallet charging.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "결제 확인 성공 / Payment confirmed successfully"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "잘못된 요청 또는 결제 없음 / Invalid request or no awaiting payment")
        })
        public RestResponse<PaymentResponse> confirmPayment(@RequestBody @Valid PaymentSuccessRequest request) {
                PaymentDto paymentDto = paymentService.confirmPayment(request.toDto());
                return RestResponse.success(PaymentResponse.of(paymentDto));
        }

        /**
         * Get payment by ID.
         */
        @GetMapping("/{id}")
        @Operation(summary = "결제 조회 / Get Payment", description = "결제 ID로 결제 정보를 조회합니다. / Get payment information by payment ID.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "결제 정보 없음 / Payment not found")
        })
        public RestResponse<PaymentResponse> getPayment(
                        @Parameter(description = "결제 ID / Payment ID") @PathVariable Long id) {
                PaymentDto paymentDto = paymentService.getPayment(id);
                return RestResponse.success(PaymentResponse.of(paymentDto));
        }

        /**
         * Get payments by Order ID.
         */
        @GetMapping("/order/{orderId}")
        @Operation(summary = "주문별 결제 조회 / Get Payments by Order", description = "주문 ID로 해당 주문의 모든 결제 정보를 조회합니다. / Get all payments for a specific order.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful")
        })
        public RestResponse<List<PaymentResponse>> getPaymentsByOrder(
                        @Parameter(description = "주문 ID / Order ID") @PathVariable Long orderId) {
                List<PaymentResponse> responses = paymentService.getPaymentsByOrderId(orderId).stream()
                                .map(PaymentResponse::of)
                                .collect(Collectors.toList());
                return RestResponse.success(responses);
        }
}
