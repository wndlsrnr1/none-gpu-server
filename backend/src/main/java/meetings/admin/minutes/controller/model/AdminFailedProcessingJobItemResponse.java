package meetings.admin.minutes.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.minutes.service.model.AdminFailedProcessingJobItemDto;
import meetings.minutes.entity.MinutesAsyncJobStatus;

import java.time.LocalDateTime;

@Schema(description = "관리자 실패 처리 작업 항목 응답")
public record AdminFailedProcessingJobItemResponse(
        Long id,
        Long sessionId,
        Long userId,
        String userEmail,
        String username,
        Long companyId,
        String companyName,
        MinutesAsyncJobStatus status,
        MinutesAsyncJobStatus sttStatus,
        MinutesAsyncJobStatus minutesStatus,
        String errorMessage,
        LocalDateTime updatedAt) {

    public static AdminFailedProcessingJobItemResponse of(AdminFailedProcessingJobItemDto dto) {
        return new AdminFailedProcessingJobItemResponse(
                dto.id(),
                dto.sessionId(),
                dto.userId(),
                dto.userEmail(),
                dto.username(),
                dto.companyId(),
                dto.companyName(),
                dto.status(),
                dto.sttStatus(),
                dto.minutesStatus(),
                dto.errorMessage(),
                dto.updatedAt());
    }
}
