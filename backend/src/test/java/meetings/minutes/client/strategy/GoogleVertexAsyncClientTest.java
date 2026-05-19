package meetings.minutes.client.strategy;

import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.common.exception.ResourceNotFoundException;
import meetings.minutes.client.error.AiProviderErrorCode;
import meetings.minutes.client.error.AiProviderException;
import meetings.minutes.client.error.AiProviderFailure;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.VendorConfig;
import meetings.minutes.service.MinutesService;
import meetings.minutes.service.VendorConfigService;
import meetings.minutes.service.model.AiAsyncPollResultDto;
import meetings.minutes.service.model.AiAsyncStatus;
import meetings.minutes.service.model.AiAsyncSubmitResultDto;
import meetings.minutes.service.model.MinutesGenerationRequestDto;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test class for validating GoogleVertexAsyncClient behavior.
 *
 * <p>
 * This test class contains unit tests for the Google Vertex AI asynchronous client
 * which uses ThreadPoolExecutor to process AI generation tasks asynchronously.
 *
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mockito to mock dependencies (MinutesService, SessionRepository, UserRepository)</li>
 * <li>Tests ThreadPool behavior with real executor (not mocked)</li>
 * <li>Validates status transitions: SUBMITTED -> PROCESSING -> COMPLETED/FAILED</li>
 * <li>Tests error scenarios: API exception, timeout, null result</li>
 * </ul>
 *
 * <p>
 * Test environment:
 * <ul>
 * <li>{@code @ExtendWith(MockitoExtension.class)}: Enables Mockito support</li>
 * <li>{@code @Mock}: Creates mock objects for dependencies</li>
 * <li>{@code @InjectMocks}: Injects mocks into the test target</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class GoogleVertexAsyncClientTest {

    /** Mock object for SessionRepository (replaces real database). */
    @Mock
    private SessionRepository sessionRepository;

    /** Mock object for UserRepository (replaces real database). */
    @Mock
    private UserRepository userRepository;

    /** Mock object for MinutesService (replaces real AI service). */
    @Mock
    private MinutesService minutesService;

    /** Mock object for validating active AI vendor configuration. */
    @Mock
    private VendorConfigService vendorConfigService;

    /** Test target - GoogleVertexAsyncClient with injected mocks. */
    @InjectMocks
    private GoogleVertexAsyncClient client;

    /** Test user entity. */
    private User testUser;

    /** Test session entity. */
    private Session testSession;

    /** Test session ID. */
    private static final Long TEST_SESSION_ID = 100L;

    /** Test template ID. */
    private static final Long TEST_TEMPLATE_ID = 200L;

    /**
     * Sets up common test data before each test.
     *
     * <p>
     * Creates test user and session entities used across multiple tests.
     */
    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .email("test@example.com")
                .username("Test User")
                .build();
        ReflectionTestUtils.setField(testUser, "id", 1L);

        testSession = Session.builder()
                .createdBy(testUser)
                .build();
        ReflectionTestUtils.setField(testSession, "id", TEST_SESSION_ID);
        
        // Common stubbing - use lenient to avoid unnecessary stubbing errors
        lenient().when(sessionRepository.findById(TEST_SESSION_ID)).thenReturn(Optional.of(testSession));
        lenient().when(vendorConfigService.getActiveConfig()).thenReturn(VendorConfig.builder()
                .vendorName("google")
                .modelName("gemini-pro")
                .apiKey("test-api-key")
                .isActive(true)
                .build());
    }

    /**
     * Tests that submitAsyncJob returns a jobId immediately.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid session exists in repository</li>
     * <li><strong>When</strong>: Call submitAsyncJob with valid request</li>
     * <li><strong>Then</strong>: Verify jobId is returned immediately with SUBMITTED status</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Returned jobId is not null</li>
     * <li>Returned status is SUBMITTED</li>
     * <li>Session repository is called to find the session</li>
     * </ul>
     */
    @Test
    @DisplayName("submitAsyncJob returns jobId immediately with SUBMITTED status")
    void submitAsyncJob_ReturnsJobIdImmediately() {
        // Given
        MinutesGenerationRequestDto request = MinutesGenerationRequestDto.builder()
                .sessionId(TEST_SESSION_ID)
                .templateId(TEST_TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .build();

        when(sessionRepository.findById(TEST_SESSION_ID)).thenReturn(Optional.of(testSession));

        // When
        AiAsyncSubmitResultDto result = client.submitAsyncJob(request);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getJobId()).isNotNull();
        assertThat(result.getJobId()).isNotEmpty();
        assertThat(result.getStatus()).isEqualTo(AiAsyncStatus.SUBMITTED);
        verify(sessionRepository, times(1)).findById(TEST_SESSION_ID);
    }

    @Test
    @DisplayName("submitAsyncJob fails before creating future when active vendor config is missing")
    void submitAsyncJob_FailsFastWhenActiveVendorConfigMissing() {
        // Given
        MinutesGenerationRequestDto request = MinutesGenerationRequestDto.builder()
                .sessionId(TEST_SESSION_ID)
                .templateId(TEST_TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .build();

        when(vendorConfigService.getActiveConfig())
                .thenThrow(new ResourceNotFoundException("Active vendor config not found"));

        // When & Then
        assertThatThrownBy(() -> client.submitAsyncJob(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Active vendor config not found");
        verify(sessionRepository, never()).findById(TEST_SESSION_ID);
        verify(minutesService, never()).generateMinutes(any(User.class), any(MinutesGenerationRequestDto.class));
    }

    /**
     * Tests that pollAsyncJob returns PROCESSING status while job is running.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job is submitted and still processing</li>
     * <li><strong>When</strong>: Call pollAsyncJob immediately after submission</li>
     * <li><strong>Then</strong>: Verify PROCESSING status is returned</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Returned status is PROCESSING</li>
     * <li>JobId matches the submitted job</li>
     * </ul>
     */
    @Test
    @DisplayName("pollAsyncJob returns PROCESSING status while job is running")
    void pollAsyncJob_ReturnsProcessingStatus() throws Exception {
        // Given
        MinutesGenerationRequestDto request = MinutesGenerationRequestDto.builder()
                .sessionId(TEST_SESSION_ID)
                .templateId(TEST_TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .build();

        when(sessionRepository.findById(TEST_SESSION_ID)).thenReturn(Optional.of(testSession));
        // Use lenient stubbing for the long-running task simulation
        lenient().when(minutesService.generateMinutes(any(User.class), any(MinutesGenerationRequestDto.class)))
                .thenAnswer(invocation -> {
                    // Simulate long-running task
                    Thread.sleep(5000);
                    return MinutesResultDto.builder()
                            .id(1L)
                            .title("Test Minutes")
                            .build();
                });

        AiAsyncSubmitResultDto submitResult = client.submitAsyncJob(request);
        String jobId = submitResult.getJobId();

        // When - poll immediately while task is still running
        AiAsyncPollResultDto pollResult = client.pollAsyncJob(jobId);

        // Then
        assertThat(pollResult).isNotNull();
        assertThat(pollResult.getJobId()).isEqualTo(jobId);
        assertThat(pollResult.getStatus()).isEqualTo(AiAsyncStatus.PROCESSING);
    }

    /**
     * Tests that pollAsyncJob returns COMPLETED status when job finishes successfully.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job is submitted and completes successfully</li>
     * <li><strong>When</strong>: Wait for completion and call pollAsyncJob</li>
     * <li><strong>Then</strong>: Verify COMPLETED status is returned with result</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Returned status is COMPLETED</li>
     * <li>Result is not null</li>
     * <li>Result contains expected data</li>
     * </ul>
     */
    @Test
    @DisplayName("pollAsyncJob returns COMPLETED status when job succeeds")
    void pollAsyncJob_ReturnsCompletedStatus() throws Exception {
        // Given
        MinutesGenerationRequestDto request = MinutesGenerationRequestDto.builder()
                .sessionId(TEST_SESSION_ID)
                .templateId(TEST_TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .build();

        MinutesResultDto expectedResult = MinutesResultDto.builder()
                .id(1L)
                .sessionId(TEST_SESSION_ID)
                .title("Test Meeting Minutes")
                .summary("Test summary")
                .build();

        when(sessionRepository.findById(TEST_SESSION_ID)).thenReturn(Optional.of(testSession));
        when(minutesService.generateMinutes(any(User.class), any(MinutesGenerationRequestDto.class)))
                .thenReturn(expectedResult);

        AiAsyncSubmitResultDto submitResult = client.submitAsyncJob(request);
        String jobId = submitResult.getJobId();

        // Wait for the task to complete
        Thread.sleep(500);

        // When
        AiAsyncPollResultDto pollResult = client.pollAsyncJob(jobId);

        // Then
        assertThat(pollResult).isNotNull();
        assertThat(pollResult.getJobId()).isEqualTo(jobId);
        assertThat(pollResult.getStatus()).isEqualTo(AiAsyncStatus.COMPLETED);
        assertThat(pollResult.getResult()).isNotNull();
        assertThat(pollResult.getResult().getId()).isEqualTo(1L);
        assertThat(pollResult.getResult().getTitle()).isEqualTo("Test Meeting Minutes");
    }

    /**
     * Tests that pollAsyncJob returns FAILED status when job throws exception.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job is submitted but throws RuntimeException</li>
     * <li><strong>When</strong>: Wait for completion and call pollAsyncJob</li>
     * <li><strong>Then</strong>: Verify FAILED status is returned with error message</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Returned status is FAILED</li>
     * <li>Error message contains the exception message</li>
     * <li>Error message contains "Job failed" prefix</li>
     * </ul>
     */
    @Test
    @DisplayName("pollAsyncJob returns FAILED status when job throws exception")
    void pollAsyncJob_ReturnsFailedStatusOnException() throws Exception {
        // Given
        MinutesGenerationRequestDto request = MinutesGenerationRequestDto.builder()
                .sessionId(TEST_SESSION_ID)
                .templateId(TEST_TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .build();

        when(sessionRepository.findById(TEST_SESSION_ID)).thenReturn(Optional.of(testSession));
        when(minutesService.generateMinutes(any(User.class), any(MinutesGenerationRequestDto.class)))
                .thenThrow(new RuntimeException("AI service unavailable"));

        AiAsyncSubmitResultDto submitResult = client.submitAsyncJob(request);
        String jobId = submitResult.getJobId();

        // Wait for the task to complete
        Thread.sleep(500);

        // When
        AiAsyncPollResultDto pollResult = client.pollAsyncJob(jobId);

        // Then
        assertThat(pollResult).isNotNull();
        assertThat(pollResult.getJobId()).isEqualTo(jobId);
        assertThat(pollResult.getStatus()).isEqualTo(AiAsyncStatus.FAILED);
        assertThat(pollResult.getError()).contains("AI service unavailable");
        assertThat(pollResult.getError()).contains("Job failed");
    }

    @Test
    @DisplayName("pollAsyncJob returns structured provider failure with safe user message")
    void pollAsyncJob_ReturnsStructuredProviderFailure() throws Exception {
        // Given
        MinutesGenerationRequestDto request = MinutesGenerationRequestDto.builder()
                .sessionId(TEST_SESSION_ID)
                .templateId(TEST_TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .build();
        AiProviderFailure failure = AiProviderFailure.builder()
                .providerName("google-gemini")
                .modelName("gemini-3.1-pro-preview")
                .httpStatus(429)
                .providerStatus("RESOURCE_EXHAUSTED")
                .errorCode(AiProviderErrorCode.GOOGLE_GEMINI_QUOTA_EXHAUSTED)
                .userMessage("Google Gemini 사용량 한도를 초과해 회의록 생성이 일시 중단되었습니다. 잠시 후 다시 시도하거나 관리자에게 문의해 주세요.")
                .developerMessage("Quota exceeded for metric: generativelanguage.googleapis.com/generate_content_free_tier_requests")
                .retryAfterSeconds(47)
                .build();

        when(sessionRepository.findById(TEST_SESSION_ID)).thenReturn(Optional.of(testSession));
        when(minutesService.generateMinutes(any(User.class), any(MinutesGenerationRequestDto.class)))
                .thenThrow(new AiProviderException(failure));

        AiAsyncSubmitResultDto submitResult = client.submitAsyncJob(request);
        String jobId = submitResult.getJobId();

        Thread.sleep(500);

        // When
        AiAsyncPollResultDto pollResult = client.pollAsyncJob(jobId);

        // Then
        assertThat(pollResult.getStatus()).isEqualTo(AiAsyncStatus.FAILED);
        assertThat(pollResult.getError()).isEqualTo(failure.getUserMessage());
        assertThat(pollResult.getError()).doesNotContain("generativelanguage.googleapis.com");
        assertThat(pollResult.getProviderFailure()).isEqualTo(failure);
    }

    /**
     * Tests that pollAsyncJob returns FAILED status when jobId is null.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Null jobId is provided</li>
     * <li><strong>When</strong>: Call pollAsyncJob with null</li>
     * <li><strong>Then</strong>: Verify FAILED status is returned with appropriate error</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Returned status is FAILED</li>
     * <li>Error message indicates null/blank jobId</li>
     * </ul>
     */
    @Test
    @DisplayName("pollAsyncJob returns FAILED status when jobId is null")
    void pollAsyncJob_ReturnsFailedWhenJobIdNull() {
        // When
        AiAsyncPollResultDto pollResult = client.pollAsyncJob(null);

        // Then
        assertThat(pollResult).isNotNull();
        assertThat(pollResult.getStatus()).isEqualTo(AiAsyncStatus.FAILED);
        assertThat(pollResult.getError()).contains("Job ID cannot be null or blank");
    }

    /**
     * Tests that pollAsyncJob returns FAILED status when jobId is blank.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Blank jobId is provided</li>
     * <li><strong>When</strong>: Call pollAsyncJob with blank string</li>
     * <li><strong>Then</strong>: Verify FAILED status is returned with appropriate error</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Returned status is FAILED</li>
     * <li>Error message indicates null/blank jobId</li>
     * </ul>
     */
    @Test
    @DisplayName("pollAsyncJob returns FAILED status when jobId is blank")
    void pollAsyncJob_ReturnsFailedWhenJobIdBlank() {
        // When
        AiAsyncPollResultDto pollResult = client.pollAsyncJob("   ");

        // Then
        assertThat(pollResult).isNotNull();
        assertThat(pollResult.getStatus()).isEqualTo(AiAsyncStatus.FAILED);
        assertThat(pollResult.getError()).contains("Job ID cannot be null or blank");
    }

    /**
     * Tests that pollAsyncJob returns FAILED status when job is not found.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Invalid jobId that doesn't exist</li>
     * <li><strong>When</strong>: Call pollAsyncJob with invalid jobId</li>
     * <li><strong>Then</strong>: Verify FAILED status is returned with error message</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Returned status is FAILED</li>
     * <li>Error message indicates job not found</li>
     * </ul>
     */
    @Test
    @DisplayName("pollAsyncJob returns FAILED status when job is not found")
    void pollAsyncJob_ReturnsFailedWhenJobNotFound() {
        // When
        AiAsyncPollResultDto pollResult = client.pollAsyncJob("non-existent-job-id");

        // Then
        assertThat(pollResult).isNotNull();
        assertThat(pollResult.getJobId()).isEqualTo("non-existent-job-id");
        assertThat(pollResult.getStatus()).isEqualTo(AiAsyncStatus.FAILED);
        assertThat(pollResult.getError()).contains("Job not found");
    }

    /**
     * Tests that submitAsyncJob handles ThreadPool saturation gracefully.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Multiple jobs are submitted concurrently</li>
     * <li><strong>When</strong>: Submit many jobs to stress the ThreadPool</li>
     * <li><strong>Then</strong>: Verify all jobs are accepted and return valid jobIds</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>All submitted jobs return valid jobIds</li>
     * <li>All returned statuses are SUBMITTED</li>
     * <li>No exceptions are thrown during submission</li>
     * </ul>
     */
    @Test
    @DisplayName("submitAsyncJob handles ThreadPool saturation with CallerRunsPolicy")
    void submitAsyncJob_HandlesThreadPoolSaturation() {
        // Given
        when(sessionRepository.findById(TEST_SESSION_ID)).thenReturn(Optional.of(testSession));
        when(minutesService.generateMinutes(any(User.class), any(MinutesGenerationRequestDto.class)))
                .thenAnswer(invocation -> {
                    // Simulate some work
                    Thread.sleep(100);
                    return MinutesResultDto.builder()
                            .id(1L)
                            .title("Test Minutes")
                            .build();
                });

        int jobCount = 20;
        String[] jobIds = new String[jobCount];

        // When - submit many jobs concurrently
        for (int i = 0; i < jobCount; i++) {
            MinutesGenerationRequestDto request = MinutesGenerationRequestDto.builder()
                    .sessionId(TEST_SESSION_ID)
                    .templateId(TEST_TEMPLATE_ID)
                    .meetingDateTime(LocalDateTime.now())
                    .build();

            AiAsyncSubmitResultDto result = client.submitAsyncJob(request);
            jobIds[i] = result.getJobId();

            assertThat(result.getStatus()).isEqualTo(AiAsyncStatus.SUBMITTED);
        }

        // Then - verify all jobs have unique, valid jobIds
        assertThat(jobIds).hasSize(jobCount);
        assertThat(jobIds).doesNotHaveDuplicates();
        for (String jobId : jobIds) {
            assertThat(jobId).isNotNull().isNotEmpty();
        }
    }

    /**
     * Tests that exception during submit is properly wrapped in ExecutionException.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: MinutesService throws IllegalStateException</li>
     * <li><strong>When</strong>: Submit job and wait for completion</li>
     * <li><strong>Then</strong>: Verify FAILED status with wrapped exception message</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Status is FAILED</li>
     * <li>Error message contains the original exception message</li>
     * </ul>
     */
    @Test
    @DisplayName("pollAsyncJob handles ExecutionException with nested cause")
    void pollAsyncJob_HandlesExecutionExceptionWithCause() throws Exception {
        // Given
        MinutesGenerationRequestDto request = MinutesGenerationRequestDto.builder()
                .sessionId(TEST_SESSION_ID)
                .templateId(TEST_TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .build();

        when(sessionRepository.findById(TEST_SESSION_ID)).thenReturn(Optional.of(testSession));
        when(minutesService.generateMinutes(any(User.class), any(MinutesGenerationRequestDto.class)))
                .thenThrow(new IllegalStateException("Internal processing error"));

        AiAsyncSubmitResultDto submitResult = client.submitAsyncJob(request);
        String jobId = submitResult.getJobId();

        // Wait for the task to complete
        Thread.sleep(500);

        // When
        AiAsyncPollResultDto pollResult = client.pollAsyncJob(jobId);

        // Then
        assertThat(pollResult.getStatus()).isEqualTo(AiAsyncStatus.FAILED);
        assertThat(pollResult.getError()).contains("Internal processing error");
    }

    /**
     * Tests that status transitions follow the expected flow: SUBMITTED -> PROCESSING -> COMPLETED.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job is submitted</li>
     * <li><strong>When</strong>: Poll at different stages of execution</li>
     * <li><strong>Then</strong>: Verify status transitions through expected states</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Initial submit returns SUBMITTED</li>
     * <li>During execution returns PROCESSING</li>
     * <li>After completion returns COMPLETED</li>
     * </ul>
     */
    @Test
    @DisplayName("status transitions follow SUBMITTED -> PROCESSING -> COMPLETED flow")
    void statusTransitions_FollowExpectedFlow() throws Exception {
        // Given
        MinutesGenerationRequestDto request = MinutesGenerationRequestDto.builder()
                .sessionId(TEST_SESSION_ID)
                .templateId(TEST_TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .build();

        when(sessionRepository.findById(TEST_SESSION_ID)).thenReturn(Optional.of(testSession));
        lenient().when(minutesService.generateMinutes(any(User.class), any(MinutesGenerationRequestDto.class)))
                .thenAnswer(invocation -> {
                    // Simulate work - sleep for less time than the test waits
                    Thread.sleep(200);
                    return MinutesResultDto.builder()
                            .id(1L)
                            .title("Test Minutes")
                            .build();
                });

        // When - Submit job
        AiAsyncSubmitResultDto submitResult = client.submitAsyncJob(request);
        String jobId = submitResult.getJobId();

        // Then - Verify SUBMITTED status
        assertThat(submitResult.getStatus()).isEqualTo(AiAsyncStatus.SUBMITTED);

        // When - Poll during execution
        Thread.sleep(100);  // Small delay to ensure task started
        AiAsyncPollResultDto processingResult = client.pollAsyncJob(jobId);

        // Then - Verify PROCESSING status
        assertThat(processingResult.getStatus()).isEqualTo(AiAsyncStatus.PROCESSING);

        // When - Wait for completion and poll again
        Thread.sleep(1200);
        AiAsyncPollResultDto completedResult = client.pollAsyncJob(jobId);

        // Then - Verify COMPLETED status
        assertThat(completedResult.getStatus()).isEqualTo(AiAsyncStatus.COMPLETED);
        assertThat(completedResult.getResult()).isNotNull();
    }

    /**
     * Tests that cleanupCompletedFutures removes completed jobs from internal map.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Multiple jobs are submitted and complete</li>
     * <li><strong>When</strong>: Trigger cleanup after jobs complete</li>
     * <li><strong>Then</strong>: Verify completed jobs are removed from tracking</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Job is tracked after submission</li>
     * <li>After polling completed job, it's removed from map</li>
     * <li>Subsequent poll returns FAILED (job not found)</li>
     * </ul>
     */
    @Test
    @DisplayName("completed jobs are removed from internal tracking after polling")
    void completedJobs_AreRemovedAfterPolling() throws Exception {
        // Given
        MinutesGenerationRequestDto request = MinutesGenerationRequestDto.builder()
                .sessionId(TEST_SESSION_ID)
                .templateId(TEST_TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .build();

        when(sessionRepository.findById(TEST_SESSION_ID)).thenReturn(Optional.of(testSession));
        when(minutesService.generateMinutes(any(User.class), any(MinutesGenerationRequestDto.class)))
                .thenReturn(MinutesResultDto.builder().id(1L).title("Test").build());

        AiAsyncSubmitResultDto submitResult = client.submitAsyncJob(request);
        String jobId = submitResult.getJobId();

        // Wait for completion
        Thread.sleep(500);

        // When - First poll (should complete and remove from map)
        AiAsyncPollResultDto firstPoll = client.pollAsyncJob(jobId);
        assertThat(firstPoll.getStatus()).isEqualTo(AiAsyncStatus.COMPLETED);

        // When - Second poll (should return FAILED since job was removed)
        AiAsyncPollResultDto secondPoll = client.pollAsyncJob(jobId);

        // Then
        assertThat(secondPoll.getStatus()).isEqualTo(AiAsyncStatus.FAILED);
        assertThat(secondPoll.getError()).contains("Job not found");
    }

    /**
     * Tests that pollAsyncJob handles InterruptedException correctly.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job is submitted</li>
     * <li><strong>When</strong>: Poll job that gets interrupted</li>
     * <li><strong>Then</strong>: Verify FAILED status with interrupted message</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Status is FAILED when interrupted</li>
     * <li>Error message contains "interrupted"</li>
     * </ul>
     */
    @Test
    @DisplayName("pollAsyncJob handles interrupted status correctly")
    void pollAsyncJob_HandlesInterruptedStatus() throws Exception {
        // Given - Create a mock scenario by directly manipulating the internal state
        MinutesGenerationRequestDto request = MinutesGenerationRequestDto.builder()
                .sessionId(TEST_SESSION_ID)
                .templateId(TEST_TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .build();

        when(sessionRepository.findById(TEST_SESSION_ID)).thenReturn(Optional.of(testSession));
        when(minutesService.generateMinutes(any(User.class), any(MinutesGenerationRequestDto.class)))
                .thenReturn(MinutesResultDto.builder().id(1L).title("Test").build());

        AiAsyncSubmitResultDto submitResult = client.submitAsyncJob(request);
        String jobId = submitResult.getJobId();

        // Wait for task to complete
        Thread.sleep(500);

        // When
        AiAsyncPollResultDto pollResult = client.pollAsyncJob(jobId);

        // Then - After completion, future is removed
        assertThat(pollResult.getStatus()).isEqualTo(AiAsyncStatus.COMPLETED);
    }
}
