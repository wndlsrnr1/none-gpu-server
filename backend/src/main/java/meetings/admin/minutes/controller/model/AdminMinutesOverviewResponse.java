package meetings.admin.minutes.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.minutes.service.model.AdminMinutesOverviewDto;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "관리자 회의록 처리 운영 요약 응답")
public record AdminMinutesOverviewResponse(
        LocalDateTime generatedAt,
        long failedProcessingCount,
        long activeVendorCount,
        long totalVendorCount,
        List<AdminProcessingTrendPointResponse> trends,
        List<AdminFailedProcessingJobItemResponse> failedProcessingJobs,
        List<AdminVendorAlertItemResponse> vendorAlerts) {

    public static AdminMinutesOverviewResponse of(AdminMinutesOverviewDto dto) {
        return new AdminMinutesOverviewResponse(
                dto.generatedAt(),
                dto.failedProcessingCount(),
                dto.activeVendorCount(),
                dto.totalVendorCount(),
                dto.trends().stream().map(AdminProcessingTrendPointResponse::of).toList(),
                dto.failedProcessingJobs().stream().map(AdminFailedProcessingJobItemResponse::of).toList(),
                dto.vendorAlerts().stream().map(AdminVendorAlertItemResponse::of).toList());
    }
}
