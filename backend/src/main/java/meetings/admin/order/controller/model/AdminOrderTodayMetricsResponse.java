package meetings.admin.order.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.order.service.model.AdminOrderTodayMetricsDto;

import java.math.BigDecimal;

@Schema(description = "관리자 주문 오늘 지표 응답")
public record AdminOrderTodayMetricsResponse(
        long orderCount,
        BigDecimal paidRevenue) {

    public static AdminOrderTodayMetricsResponse of(AdminOrderTodayMetricsDto dto) {
        return new AdminOrderTodayMetricsResponse(dto.orderCount(), dto.paidRevenue());
    }
}
