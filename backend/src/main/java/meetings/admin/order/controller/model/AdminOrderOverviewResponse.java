package meetings.admin.order.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.order.service.model.AdminOrderOverviewDto;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "관리자 주문 운영 요약 응답")
public record AdminOrderOverviewResponse(
        LocalDateTime generatedAt,
        AdminOrderTodayMetricsResponse today,
        List<AdminOrderTrendPointResponse> trends,
        List<AdminFailedOrderItemResponse> failedOrders,
        List<AdminRecentOrderItemResponse> recentOrders) {

    public static AdminOrderOverviewResponse of(AdminOrderOverviewDto dto) {
        return new AdminOrderOverviewResponse(
                dto.generatedAt(),
                AdminOrderTodayMetricsResponse.of(dto.today()),
                dto.trends().stream().map(AdminOrderTrendPointResponse::of).toList(),
                dto.failedOrders().stream().map(AdminFailedOrderItemResponse::of).toList(),
                dto.recentOrders().stream().map(AdminRecentOrderItemResponse::of).toList());
    }
}
