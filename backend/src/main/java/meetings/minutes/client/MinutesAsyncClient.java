package meetings.minutes.client;

import meetings.minutes.service.model.AiAsyncPollResultDto;
import meetings.minutes.service.model.AiAsyncSubmitResultDto;
import meetings.minutes.service.model.MinutesGenerationRequestDto;

/**
 * Interface defining the contract for asynchronous AI meeting minutes generation.
 *
 * <p>
 * Caller/Context: {@code MinutesAsyncPipelineService} calls this interface when communicating with 
 * external AI providers (e.g., Google Vertex AI) in an asynchronous manner.
 *
 * <p>
 * Responsibilities:
 * <ul>
 *   <li>Submit minutes generation requests as asynchronous jobs</li>
 *   <li>Poll the status and results of previously submitted jobs</li>
 * </ul>
 *
 * <p>
 * Data Flow: Request DTO -> Async Client -> External AI API -> Response DTO
 *
 * <p>
 * 아주 친절한 설명 (Very Friendly Explanation): This interface splits AI processing into 
 * "Submit" and "Poll" steps. This allows the server to handle long-running AI tasks 
 * without keeping a single request open for too long.
 */
public interface MinutesAsyncClient {

    /**
     * Submits a request for asynchronous meeting minutes generation.
     *
     * <p>
     * Caller/Context: Called by the pipeline service to initiate the AI processing.
     *
     * <p>
     * 아주 친절한 설명 (Very Friendly Explanation): The returned {@code jobId} is the 
 * unique key used to check the status later.
     *
     * @param request The request details including session and template information (must not be null)
     * @return Result containing the external job ID and initial status
     */
    AiAsyncSubmitResultDto submitAsyncJob(MinutesGenerationRequestDto request);

    /**
     * Polls the status of an asynchronous AI minutes generation job.
     *
     * <p>
     * Caller/Context: Periodically called by the pipeline service or a scheduler 
 * to monitor progress and retrieve results upon completion.
     *
     * <p>
     * 아주 친절한 설명 (Very Friendly Explanation): If the job is {@code PROCESSING}, 
 * we wait and check again. If it is {@code COMPLETED}, we get the final minutes.
     *
     * @param aiJobId The unique identifier of the job to poll (must not be null or blank)
     * @return Result containing the current status and the generated minutes if completed
     */
    AiAsyncPollResultDto pollAsyncJob(String aiJobId);
}
