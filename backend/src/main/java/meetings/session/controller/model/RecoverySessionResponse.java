package meetings.session.controller.model;

import lombok.Builder;
import lombok.Getter;
import meetings.session.service.SessionRecoveryItemDto;

import java.time.LocalDateTime;

@Getter
@Builder
public class RecoverySessionResponse {

    private final Long sessionId;
    private final String recoveryState;
    private final boolean hasStreamSource;
    private final boolean hasUploadedFile;
    private final boolean hasMinutes;
    private final String latestAsyncJobStatus;
    private final LocalDateTime recordingStartedAt;
    private final Long durationSec;
    private final boolean canResume;
    private final boolean canConvert;
    private final String userMessage;

    public static RecoverySessionResponse of(SessionRecoveryItemDto dto) {
        return RecoverySessionResponse.builder()
                .sessionId(dto.getSessionId())
                .recoveryState(dto.getRecoveryState().name())
                .hasStreamSource(dto.isHasStreamSource())
                .hasUploadedFile(dto.isHasUploadedFile())
                .hasMinutes(dto.isHasMinutes())
                .latestAsyncJobStatus(dto.getLatestAsyncJobStatus())
                .recordingStartedAt(dto.getRecordingStartedAt())
                .durationSec(dto.getDurationSec())
                .canResume(dto.isCanResume())
                .canConvert(dto.isCanConvert())
                .userMessage(dto.getUserMessage())
                .build();
    }
}
