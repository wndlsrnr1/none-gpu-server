package meetings.admin.support.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.support.service.model.AdminPendingInquiryItemDto;

import java.time.LocalDateTime;

@Schema(description = "관리자 답변 대기 문의 항목 응답")
public record AdminPendingInquiryItemResponse(
        Long id,
        String title,
        String userEmail,
        LocalDateTime createdAt) {

    public static AdminPendingInquiryItemResponse of(AdminPendingInquiryItemDto dto) {
        return new AdminPendingInquiryItemResponse(dto.id(), dto.title(), dto.userEmail(), dto.createdAt());
    }
}
