package meetings.session.service;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RecoveryPrepareResultDto {

    private final Long sessionId;
    private final Long preparedRecoveryFileId;
    private final RecoverySourceType sourceType;
}
