package meetings.admin.minutes.service.model;

import java.time.LocalDateTime;
import java.util.List;

public record AdminMinutesOverviewDto(
        LocalDateTime generatedAt,
        long failedProcessingCount,
        long activeVendorCount,
        long totalVendorCount,
        List<AdminProcessingTrendPointDto> trends,
        List<AdminFailedProcessingJobItemDto> failedProcessingJobs,
        List<AdminVendorAlertItemDto> vendorAlerts) {
}
