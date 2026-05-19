package meetings.admin.order.service.model;

import meetings.global.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminRecentOrderItemDto(
        Long id,
        String userEmail,
        BigDecimal totalPrice,
        OrderStatus status,
        LocalDateTime createdAt) {
}
