package meetings.session.service;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class RecordingBackupAckDto {

    private final Long sessionId;
    private final Long receivedChunkCount;
    private final LocalDateTime savedAt;
}
