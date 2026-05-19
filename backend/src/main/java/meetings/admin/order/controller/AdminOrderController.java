package meetings.admin.order.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.admin.order.controller.model.AdminOrderResponse;
import meetings.admin.order.controller.model.AdminOrderStatusUpdateRequest;
import meetings.admin.order.service.AdminOrderService;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.enums.OrderStatus;
import meetings.order.entity.Order;
import meetings.order.repository.OrderRepository;
import meetings.order.service.model.OrderDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 관리자용 주문 관리 컨트롤러
 *
 * <p>
 * 맥락: 관리자 페이지(백오피스)에서 시스템의 모든 주문 내역을 모니터링하고 상태를 관리하기 위해 호출됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>전체 주문 목록의 페이징 조회 및 필터링(상태, 키워드 등) 제공</li>
 *   <li>특정 주문의 상세 정보(주문자 정보 포함) 조회</li>
 *   <li>주문 상태(결제 대기, 완료, 취소 등) 강제 업데이트</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: 관리자 요청(HTTP) -> Controller -> AdminOrderService -> DB 반영 및 결과 반환
 *
 * <p>
 * 부작용: 주문 상태 변경 시 포인트 지급/차감 등 연관 도메인 로직이 유발될 수 있음
 */
@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
@Tag(name = "Admin Order", description = "Admin Order management API")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

        private final AdminOrderService adminOrderService;
        private final OrderRepository orderRepository;

        /**
         * Get order detail by ID.
         * 
         * @param id Order ID (must not be null)
         * @return AdminOrderResponse containing order and user information
         */
        @GetMapping("/{id}")
        @Operation(summary = "주문 상세 조회 (관리자) / Get Order Detail (Admin)", description = "주문 ID로 주문 정보를 조회합니다. 사용자 정보(이메일, 이름)가 포함됩니다. / Get order information by ID. Includes user information (email, username).")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "주문 정보 없음 / Order not found")
        })
        public RestResponse<AdminOrderResponse> getOrder(
                        @Parameter(description = "주문 ID / Order ID") @PathVariable Long id) {
                OrderDto orderDto = adminOrderService.getOrder(id);
                // Load order with user, orderItems, and products for complete information
                Order order = orderRepository.findWithOrderItemsById(id)
                                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND, "Order not found: " + id));
                return RestResponse.success(AdminOrderResponse.of(orderDto, order));
        }

        /**
         * List orders with filtering and pagination.
         * 
         * @param keyword  Search keyword (optional)
         * @param status   Order status filter (optional)
         * @param pageable Pageable object for pagination and sorting
         * @return PageResponse containing paginated order list
         */
        @GetMapping
        @Operation(summary = "주문 목록 조회 (관리자) / List Orders (Admin)", description = "필터링 및 페이지네이션을 지원하는 주문 목록을 조회합니다. / List orders with filtering and pagination.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful")
        })
        public RestResponse<PageResponse<AdminOrderResponse>> listOrders(
                        @Parameter(description = "검색어 / Search keyword") @RequestParam(required = false) String keyword,
                        @Parameter(description = "주문 상태 / Order Status") @RequestParam(required = false) OrderStatus status,
                        @Parameter(description = "페이지네이션 정보 / Pagination info") Pageable pageable) {

                Page<OrderDto> orderPage = adminOrderService.listOrders(keyword, status, pageable);

                // Load orders with users and orderItems for complete information
                List<AdminOrderResponse> results = orderPage.getContent().stream()
                                .map(dto -> {
                                        Order order = orderRepository.findWithOrderItemsById(dto.getId())
                                                        .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                                                                        "Order not found: " + dto.getId()));
                                        return AdminOrderResponse.of(dto, order);
                                })
                                .collect(Collectors.toList());

                return RestResponse.success(PageResponse.of(orderPage, results));
        }

        /**
         * Update order status.
         * 
         * @param id      Order ID (must not be null)
         * @param request Request containing new order status (must not be null)
         * @return AdminOrderResponse containing updated order information
         */
        @PutMapping("/{id}/status")
        @Operation(summary = "주문 상태 변경 (관리자) / Update Order Status (Admin)", description = "주문 상태를 변경합니다. / Update order status.")
        @ApiResponses({
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "변경 성공 / Update successful"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "잘못된 요청 / Invalid request"),
                        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "주문 정보 없음 / Order not found")
        })
        public RestResponse<AdminOrderResponse> updateOrderStatus(
                        @Parameter(description = "주문 ID / Order ID") @PathVariable Long id,
                        @RequestBody @Valid AdminOrderStatusUpdateRequest request) {
                OrderDto orderDto = adminOrderService.updateOrderStatus(id, request.getStatus());
                // Load order with user, orderItems, and products for complete information
                Order order = orderRepository.findWithOrderItemsById(id)
                                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND, "Order not found: " + id));
                return RestResponse.success(AdminOrderResponse.of(orderDto, order));
        }
}