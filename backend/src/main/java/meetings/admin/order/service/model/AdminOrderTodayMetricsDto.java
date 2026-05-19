package meetings.admin.order.service.model;

import java.math.BigDecimal;

public record AdminOrderTodayMetricsDto(
        long orderCount,
        BigDecimal paidRevenue) {
}
