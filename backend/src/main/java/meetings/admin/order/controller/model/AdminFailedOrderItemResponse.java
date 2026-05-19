package meetings.admin.order.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.order.service.model.AdminFailedOrderItemDto;
import meetings.global.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "관리자 실패 주문 큐 항목 응답")
public record AdminFailedOrderItemResponse(
        Long id,
        String userEmail,
        BigDecimal totalPrice,
        OrderStatus status,
        LocalDateTime updatedAt) {

    public static AdminFailedOrderItemResponse of(AdminFailedOrderItemDto dto) {
        return new AdminFailedOrderItemResponse(
                dto.id(),
                dto.userEmail(),
                dto.totalPrice(),
                dto.status(),
                dto.updatedAt());
    }
}
