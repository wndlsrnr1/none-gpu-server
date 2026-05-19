package meetings.admin.support.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.support.service.model.AdminSupportInquiryTrendPointDto;

import java.time.LocalDate;

@Schema(description = "관리자 문의 일별 추이 응답")
public record AdminSupportInquiryTrendPointResponse(
        LocalDate date,
        long createdCount,
        long answeredCount) {

    public static AdminSupportInquiryTrendPointResponse of(AdminSupportInquiryTrendPointDto dto) {
        return new AdminSupportInquiryTrendPointResponse(dto.date(), dto.createdCount(), dto.answeredCount());
    }
}
