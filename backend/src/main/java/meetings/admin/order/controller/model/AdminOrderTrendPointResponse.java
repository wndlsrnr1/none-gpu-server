package meetings.admin.order.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.order.service.model.AdminOrderTrendPointDto;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "관리자 주문 일별 추이 응답")
public record AdminOrderTrendPointResponse(
        LocalDate date,
        long orderCount,
        BigDecimal paidRevenue,
        long failedOrCancelledCount) {

    public static AdminOrderTrendPointResponse of(AdminOrderTrendPointDto dto) {
        return new AdminOrderTrendPointResponse(
                dto.date(),
                dto.orderCount(),
                dto.paidRevenue(),
                dto.failedOrCancelledCount());
    }
}
