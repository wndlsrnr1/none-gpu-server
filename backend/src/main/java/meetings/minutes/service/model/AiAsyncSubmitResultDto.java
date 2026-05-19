package meetings.minutes.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for asynchronous AI job submission results.
 *
 * <p>
 * Caller/Context: Used as the return value of {@code MinutesAsyncClient.submitAsyncJob}.
 * The {@code MinutesAsyncPipelineService} uses this to capture the job identifier for future polling.
 *
 * <p>
 * Data Flow: External AI Submit Response -> AiAsyncSubmitResultDto -> MinutesAsyncJob persistence
 *
 * <p>
 * 아주 친절한 설명 (Very Friendly Explanation): This DTO carries the essential {@code jobId} 
 * which is used to track the progress of the AI processing task. Without this ID, 
 * the system cannot check if the job is finished.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiAsyncSubmitResultDto {

    /** The unique identifier for the asynchronous job issued by the external provider */
    private String jobId;

    /** The initial status of the submitted job */
    private AiAsyncStatus status;
}
