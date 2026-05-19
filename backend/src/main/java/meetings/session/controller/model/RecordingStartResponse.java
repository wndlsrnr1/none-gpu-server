package meetings.session.controller.model;

import lombok.Builder;
import lombok.Getter;
import meetings.session.service.RecordingStartResultDto;

@Getter
@Builder
public class RecordingStartResponse {

    private final Long sessionId;
    private final String backupWsUrl;
    private final boolean recoveryMode;

    public static RecordingStartResponse of(RecordingStartResultDto dto) {
        return RecordingStartResponse.builder()
                .sessionId(dto.getSessionId())
                .backupWsUrl(dto.getBackupWsUrl())
                .recoveryMode(dto.isRecoveryMode())
                .build();
    }
}
