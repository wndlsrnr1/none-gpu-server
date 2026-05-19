package meetings.admin.minutes.service.model;

import meetings.minutes.entity.MinutesAsyncJobStatus;

import java.time.LocalDateTime;

public record AdminFailedProcessingJobItemDto(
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
}
