package meetings.session.controller.model;

import lombok.Builder;
import lombok.Getter;
import meetings.session.service.RecoveryPrepareResultDto;

@Getter
@Builder
public class RecoveryPrepareResponse {

    private final Long sessionId;
    private final Long preparedRecoveryFileId;
    private final String sourceType;

    public static RecoveryPrepareResponse of(RecoveryPrepareResultDto dto) {
        return RecoveryPrepareResponse.builder()
                .sessionId(dto.getSessionId())
                .preparedRecoveryFileId(dto.getPreparedRecoveryFileId())
                .sourceType(dto.getSourceType().name())
                .build();
    }
}
