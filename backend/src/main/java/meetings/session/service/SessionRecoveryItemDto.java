package meetings.session.service;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class SessionRecoveryItemDto {

    private final Long sessionId;
    private final SessionRecoveryState recoveryState;
    private final boolean hasStreamSource;
    private final boolean hasUploadedFile;
    private final boolean hasMinutes;
    private final String latestAsyncJobStatus;
    private final boolean canResume;
    private final boolean canConvert;
    private final LocalDateTime recordingStartedAt;
    private final Long durationSec;
    private final String userMessage;
}
