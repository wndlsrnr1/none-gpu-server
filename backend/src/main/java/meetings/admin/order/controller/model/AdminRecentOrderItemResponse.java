package meetings.admin.order.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.order.service.model.AdminRecentOrderItemDto;
import meetings.global.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "관리자 최근 주문 항목 응답")
public record AdminRecentOrderItemResponse(
        Long id,
        String userEmail,
        BigDecimal totalPrice,
        OrderStatus status,
        LocalDateTime createdAt) {

    public static AdminRecentOrderItemResponse of(AdminRecentOrderItemDto dto) {
        return new AdminRecentOrderItemResponse(
                dto.id(),
                dto.userEmail(),
                dto.totalPrice(),
                dto.status(),
                dto.createdAt());
    }
}
