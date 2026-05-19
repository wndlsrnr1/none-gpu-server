package meetings.order.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.common.exception.ResourceNotFoundException;

import meetings.common.controller.RestResponse;
import meetings.order.controller.model.OrderCreateRequest;
import meetings.order.controller.model.OrderResponse;
import meetings.order.service.OrderService;
import meetings.order.service.model.OrderCreateRequestDto;
import meetings.order.service.model.OrderDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * 주문 관련 엔드포인트를 제공하는 REST API 컨트롤러입니다.
 * REST API controller for order-related endpoints.
 *
 * <p>
 * 맥락: 도메인 내 주문 관련 API 엔드포인트를 제공하며, 결제 전 주문 생성 및 조회를 처리하는 컨트롤러 계층입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>HTTP 요청 수신 및 인증 정보 기반 사용자 식별</li>
 *   <li>요청 데이터를 서비스 DTO로 변환 및 서비스 계층 호출</li>
 *   <li>서비스 처리 결과를 HTTP 응답 형식으로 변환하여 반환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: HTTP Request -> OrderController -> OrderService -> RestResponse
 *
 * <p>
 * 부작용: 없음 (비즈니스 로직 및 상태 변경은 서비스 계층에서 처리)
 */
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Order", description = "Order management API")
public class OrderController {

        private final OrderService orderService;
        private final UserRepository userRepository;

        /**
         * Creates a new order.
         * 
         * <p>
         * This endpoint creates a new order with PENDING status.
         * The user ID is extracted from the authentication token.
         * 
         * @param request        Order creation request (must not be null)
         * @param authentication Authentication information (must not be null)
         * @return OrderResponse containing the created order information
         */
        @PostMapping
        @Operation(summary = "주문 생성 / Create Order", description = "새로운 주문을 생성합니다. 주문은 PENDING 상태로 생성됩니다. / Create a new order. The order is created with PENDING status.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "주문 생성 성공 / Order created successfully"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "잘못된 요청 / Invalid request"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "사용자 또는 상품 정보 없음 / User or product not found")
        })
        @PreAuthorize("isAuthenticated()")
        public ResponseEntity<RestResponse<OrderResponse>> createOrder(
                        @RequestBody @Valid OrderCreateRequest request,
                        Authentication authentication) {
                User user = getAuthenticatedUser(authentication);
                OrderCreateRequestDto requestDto = request.toDto(user.getId());
                OrderDto orderDto = orderService.createOrder(user, requestDto);
                OrderResponse response = OrderResponse.of(orderDto);
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(RestResponse.success(response));
        }

        /**
         * Helper method to get User entity from Authentication.
         *
         * @param authentication Authentication object
         * @return User entity
         */
        private User getAuthenticatedUser(Authentication authentication) {
                Long userId = meetings.accounts.utils.JwtAuthenticationUtils.getUserId(authentication);
                return userRepository.findById(userId)
                                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        }
}