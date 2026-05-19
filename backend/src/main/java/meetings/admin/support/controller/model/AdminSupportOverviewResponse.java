package meetings.admin.support.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.support.service.model.AdminSupportOverviewDto;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "관리자 문의 운영 요약 응답")
public record AdminSupportOverviewResponse(
        LocalDateTime generatedAt,
        long pendingInquiryCount,
        List<AdminSupportInquiryTrendPointResponse> trends,
        List<AdminPendingInquiryItemResponse> pendingInquiries,
        List<AdminRecentInquiryItemResponse> recentInquiries) {

    public static AdminSupportOverviewResponse of(AdminSupportOverviewDto dto) {
        return new AdminSupportOverviewResponse(
                dto.generatedAt(),
                dto.pendingInquiryCount(),
                dto.trends().stream().map(AdminSupportInquiryTrendPointResponse::of).toList(),
                dto.pendingInquiries().stream().map(AdminPendingInquiryItemResponse::of).toList(),
                dto.recentInquiries().stream().map(AdminRecentInquiryItemResponse::of).toList());
    }
}
