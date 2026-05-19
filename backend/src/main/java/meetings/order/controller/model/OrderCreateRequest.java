package meetings.order.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.order.service.model.OrderCreateRequestDto;
import meetings.order.service.model.OrderItemCreateRequestDto;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 주문 생성 요청을 위한 컨트롤러 DTO입니다.
 * Controller DTO for order creation request.
 *
 * <p>
 * 맥락: 클라이언트로부터 주문 생성 정보를 수신하는 컨트롤러 계층의 데이터 전송 객체입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>주문 상품 목록 및 수량 데이터 보유</li>
 *   <li>입력 데이터에 대한 기본 제약 조건 검증</li>
 *   <li>컨트롤러 DTO를 서비스 DTO(OrderCreateRequestDto)로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller (Input) -> OrderCreateRequest -> OrderCreateRequestDto (Service Input)
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "주문 생성 요청 / Order Creation Request")
public class OrderCreateRequest {

        @NotNull
        @NotEmpty
        @Size(min = 1, max = 1, message = "Currently only one item per order is supported")
        @Valid
        @Schema(description = "주문 상품 목록 / Order Items", example = "[{\"productId\": 1, \"quantity\": 1}]", requiredMode = Schema.RequiredMode.REQUIRED)
        private List<OrderItemCreateRequest> orderItems;

        /**
         * Converts to Service DTO.
         * 
         * <p>
         * This method converts Controller DTO to Service DTO.
         * Currently supports only one item per order as per business requirement.
         * 
         * @param userId User ID to include in the DTO
         * @return OrderCreateRequestDto instance
         */
        public OrderCreateRequestDto toDto(Long userId) {
                List<OrderItemCreateRequestDto> orderItemDtos = orderItems.stream()
                                .map(OrderItemCreateRequest::toDto)
                                .collect(Collectors.toList());

                return OrderCreateRequestDto.builder()
                                .userId(userId)
                                .orderItems(orderItemDtos)
                                .build();
        }
}