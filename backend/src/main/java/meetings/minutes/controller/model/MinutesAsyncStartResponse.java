package meetings.minutes.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for starting an async minutes generation job.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "비동기 회의록 생성 응답 / Async minutes generation response")
public class MinutesAsyncStartResponse {

    @Schema(description = "작업 ID / Job ID", example = "123", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long jobId;

    @Schema(description = "세션 ID / Session ID", example = "55")
    private Long sessionId;

    public static MinutesAsyncStartResponse of(Long jobId) {
        return of(jobId, null);
    }

    public static MinutesAsyncStartResponse of(Long jobId, Long sessionId) {
        return MinutesAsyncStartResponse.builder()
                .jobId(jobId)
                .sessionId(sessionId)
                .build();
    }
}
