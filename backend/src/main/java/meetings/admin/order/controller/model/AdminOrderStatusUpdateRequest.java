package meetings.admin.order.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.global.enums.OrderStatus;

/**
 * 관리자용 주문 상태 변경 요청 모델
 *
 * <p>
 * 맥락: 관리자가 특정 주문의 상태를 수동으로 변경할 때 클라이언트로부터 전달받는 데이터 모델입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>변경하고자 하는 목표 주문 상태 데이터 바인딩 및 유효성 검증</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: HTTP Request Body -> AdminOrderStatusUpdateRequest -> Controller -> Service
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "주문 상태 변경 요청 (관리자) / Order Status Update Request (Admin)")
public class AdminOrderStatusUpdateRequest {

    @NotNull
    @Schema(description = "주문 상태 / Order Status", example = "PAID", requiredMode = Schema.RequiredMode.REQUIRED)
    private OrderStatus status;
}