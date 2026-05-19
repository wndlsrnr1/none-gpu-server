package meetings.minutes.controller.model;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
public class MinutesAsyncRecoveryStartRequest {

    @NotNull
    private Long templateId;

    @NotNull
    private LocalDateTime meetingDateTime;

    @Builder
    public MinutesAsyncRecoveryStartRequest(Long templateId, LocalDateTime meetingDateTime) {
        this.templateId = templateId;
        this.meetingDateTime = meetingDateTime;
    }
}
