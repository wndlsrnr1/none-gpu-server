package meetings.admin.order.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.global.enums.OrderStatus;
import meetings.order.controller.model.OrderItemResponse;
import meetings.order.entity.Order;
import meetings.order.service.model.OrderDto;
import meetings.order.service.model.OrderItemDto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 관리자용 주문 응답 모델
 *
 * <p>
 * 맥락: 관리자 페이지에서 주문 목록이나 상세 조회 시 주문 정보와 주문자 정보를 함께 반환하기 위해 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 정보(금액, 상태)와 주문자 식별 정보(이메일, 이름)를 결합하여 보유</li>
 *   <li>엔티티와 DTO를 조합하여 최종 응답 모델 생성</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: OrderDto + Order Entity -> of() -> AdminOrderResponse -> HTTP Response Body
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "주문 응답 (관리자) / Order Response (Admin)")
public class AdminOrderResponse {

    @Schema(description = "주문 ID / Order ID", example = "1")
    private Long id;

    @Schema(description = "사용자 ID / User ID", example = "1")
    private Long userId;

    @Schema(description = "사용자 이메일 / User Email", example = "user@example.com")
    private String userEmail;

    @Schema(description = "사용자 이름 / Username", example = "홍길동")
    private String username;

    @Schema(description = "전체 주문 금액 / Total Order Price", example = "10000")
    private BigDecimal totalPrice;

    @Schema(description = "주문 상품 목록 / Order Items")
    private List<OrderItemResponse> orderItems;

    @Schema(description = "주문 상태 / Order Status", example = "PENDING")
    private OrderStatus status;

    @Schema(description = "생성 일시 / Created At")
    private LocalDateTime createdAt;

    @Schema(description = "수정 일시 / Updated At")
    private LocalDateTime updatedAt;

    /**
     * Converts from OrderDto and includes user information from Order entity.
     * 
     * <p>
     * This method converts Service DTO to Controller DTO for admin response.
     * It includes user information from the Order entity and order items from the
     * DTO.
     * 
     * @param dto   Service DTO (must not be null, orderItems must be loaded)
     * @param order Order entity with loaded user (must not be null, user must be
     *              loaded)
     * @return AdminOrderResponse instance
     */
    public static AdminOrderResponse of(OrderDto dto, Order order) {
        List<OrderItemResponse> orderItemResponses = dto.getOrderItems().stream()
                .map(OrderItemResponse::of)
                .collect(Collectors.toList());

        return AdminOrderResponse.builder()
                .id(dto.getId())
                .userId(dto.getUserId())
                .userEmail(order.getUser().getEmail())
                .username(order.getUser().getName())
                .totalPrice(dto.getTotalPrice())
                .orderItems(orderItemResponses)
                .status(dto.getStatus())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
    }
}