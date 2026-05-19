package meetings.admin.order.service.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AdminOrderTrendPointDto(
        LocalDate date,
        long orderCount,
        BigDecimal paidRevenue,
        long failedOrCancelledCount) {
}
