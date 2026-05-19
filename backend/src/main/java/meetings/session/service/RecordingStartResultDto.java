package meetings.session.service;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RecordingStartResultDto {

    private final Long sessionId;
    private final String backupWsUrl;
    private final boolean recoveryMode;
}
