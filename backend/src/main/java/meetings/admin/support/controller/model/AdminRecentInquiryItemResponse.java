package meetings.admin.support.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.support.service.model.AdminRecentInquiryItemDto;
import meetings.support.entity.SupportInquiryStatus;

import java.time.LocalDateTime;

@Schema(description = "관리자 최근 문의 항목 응답")
public record AdminRecentInquiryItemResponse(
        Long id,
        String title,
        String userEmail,
        SupportInquiryStatus status,
        LocalDateTime createdAt) {

    public static AdminRecentInquiryItemResponse of(AdminRecentInquiryItemDto dto) {
        return new AdminRecentInquiryItemResponse(
                dto.id(),
                dto.title(),
                dto.userEmail(),
                dto.status(),
                dto.createdAt());
    }
}
