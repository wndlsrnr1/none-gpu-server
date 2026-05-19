package meetings.order.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.order.service.model.OrderItemCreateRequestDto;

/**
 * 주문 항목 생성 요청을 위한 컨트롤러 DTO입니다.
 * Controller DTO for order item creation request.
 *
 * <p>
 * 맥락: 주문 생성 시 각 개별 상품 항목 정보를 수신하는 DTO입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>상품 ID 및 구매 수량 정보 관리</li>
 *   <li>서비스 DTO(OrderItemCreateRequestDto)로의 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller (Input) -> OrderItemCreateRequest -> OrderItemCreateRequestDto
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "주문 상품 항목 요청 / Order Item Request")
public class OrderItemCreateRequest {

    @NotNull
    @Schema(description = "상품 ID / Product ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long productId;

    @NotNull
    @Min(1)
    @Schema(description = "수량 / Quantity", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer quantity;

    /**
     * Converts to Service DTO.
     * 
     * @return OrderItemCreateRequestDto instance
     */
    public OrderItemCreateRequestDto toDto() {
        return OrderItemCreateRequestDto.builder()
                .productId(productId)
                .quantity(quantity)
                .build();
    }
}