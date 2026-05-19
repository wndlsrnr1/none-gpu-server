package meetings.order.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.global.enums.OrderStatus;
import meetings.order.service.model.OrderDto;
import meetings.order.service.model.OrderItemDto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 주문 응답을 위한 컨트롤러 DTO입니다.
 * Controller DTO for order response.
 *
 * <p>
 * 맥락: 주문 정보 요청에 대해 최종 주문 상태 및 상세 내역을 클라이언트에 전달하는 DTO입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 ID, 총 금액, 주문 상태, 생성 일시 정보 제공</li>
 *   <li>포함된 모든 주문 항목 목록 보유</li>
 *   <li>서비스 DTO(OrderDto)를 컨트롤러 응답 DTO로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: OrderDto -> OrderResponse -> Controller (Output)
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "주문 응답 / Order Response")
public class OrderResponse {

    @Schema(description = "주문 ID / Order ID", example = "1")
    private Long id;

    @Schema(description = "전체 주문 금액 / Total Order Price", example = "10000")
    private BigDecimal totalPrice;

    @Schema(description = "주문 상품 목록 / Order Items")
    private List<OrderItemResponse> orderItems;

    @Schema(description = "주문 상태 / Order Status", example = "PENDING")
    private OrderStatus status;

    @Schema(description = "생성 일시 / Created At")
    private LocalDateTime createdAt;

    /**
     * Converts from Service DTO.
     * 
     * @param dto Service DTO (must not be null)
     * @return OrderResponse instance
     */
    public static OrderResponse of(OrderDto dto) {
        List<OrderItemResponse> orderItemResponses = dto.getOrderItems().stream()
                .map(OrderItemResponse::of)
                .collect(Collectors.toList());

        return OrderResponse.builder()
                .id(dto.getId())
                .totalPrice(dto.getTotalPrice())
                .orderItems(orderItemResponses)
                .status(dto.getStatus())
                .createdAt(dto.getCreatedAt())
                .build();
    }
}