package meetings.admin.minutes.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.minutes.service.model.AdminProcessingTrendPointDto;

import java.time.LocalDate;

@Schema(description = "관리자 회의록 처리 일별 추이 응답")
public record AdminProcessingTrendPointResponse(
        LocalDate date,
        long succeededCount,
        long failedCount) {

    public static AdminProcessingTrendPointResponse of(AdminProcessingTrendPointDto dto) {
        return new AdminProcessingTrendPointResponse(dto.date(), dto.succeededCount(), dto.failedCount());
    }
}
