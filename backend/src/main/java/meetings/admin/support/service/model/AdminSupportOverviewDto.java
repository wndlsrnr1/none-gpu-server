package meetings.admin.support.service.model;

import java.time.LocalDateTime;
import java.util.List;

public record AdminSupportOverviewDto(
        LocalDateTime generatedAt,
        long pendingInquiryCount,
        List<AdminSupportInquiryTrendPointDto> trends,
        List<AdminPendingInquiryItemDto> pendingInquiries,
        List<AdminRecentInquiryItemDto> recentInquiries) {
}
