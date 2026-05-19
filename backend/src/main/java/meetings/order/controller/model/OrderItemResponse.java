package meetings.order.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.order.service.model.OrderItemDto;

import java.math.BigDecimal;

/**
 * 주문 항목 응답을 위한 컨트롤러 DTO입니다.
 * Controller DTO for order item response.
 *
 * <p>
 * 맥락: 주문 상세 정보 조회 시 각 개별 상품 항목의 정보를 클라이언트에 반환하는 DTO입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 항목 ID, 상품 정보(ID, 이름, 가격), 수량 데이터 제공</li>
 *   <li>서비스 DTO(OrderItemDto)로부터 컨트롤러 응답 DTO 생성</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: OrderItemDto -> OrderItemResponse -> Controller (Output)
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "주문 상품 항목 응답 / Order Item Response")
public class OrderItemResponse {

    @Schema(description = "주문 상품 항목 ID / Order Item ID", example = "1")
    private Long id;

    @Schema(description = "상품 ID / Product ID", example = "1")
    private Long productId;

    @Schema(description = "상품명 / Product Name", example = "크레딧 100개")
    private String productName;

    @Schema(description = "수량 / Quantity", example = "1")
    private Integer quantity;

    @Schema(description = "상품 가격 / Product Price", example = "10000")
    private BigDecimal price;

    /**
     * Converts from Service DTO.
     * 
     * @param dto Service DTO (must not be null)
     * @return OrderItemResponse instance
     */
    public static OrderItemResponse of(OrderItemDto dto) {
        return OrderItemResponse.builder()
                .id(dto.getId())
                .productId(dto.getProductId())
                .productName(dto.getProductName())
                .quantity(dto.getQuantity())
                .price(dto.getPrice())
                .build();
    }
}