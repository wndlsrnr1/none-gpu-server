package meetings.admin.order.service.model;

import java.time.LocalDateTime;
import java.util.List;

public record AdminOrderOverviewDto(
        LocalDateTime generatedAt,
        AdminOrderTodayMetricsDto today,
        List<AdminOrderTrendPointDto> trends,
        List<AdminFailedOrderItemDto> failedOrders,
        List<AdminRecentOrderItemDto> recentOrders) {
}
