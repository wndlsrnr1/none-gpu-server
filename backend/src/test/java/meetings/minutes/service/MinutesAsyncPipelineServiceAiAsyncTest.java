package meetings.minutes.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipRole;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.CompanyRepository;
import meetings.accounts.repository.DepartmentRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.repository.UserRepository;
import meetings.minutes.client.MinutesAsyncClient;
import meetings.minutes.client.error.AiProviderErrorCode;
import meetings.minutes.client.error.AiProviderFailure;
import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import meetings.minutes.repository.MinutesAsyncJobRepository;
import meetings.minutes.service.model.AiAsyncPollResultDto;
import meetings.minutes.service.model.AiAsyncStatus;
import meetings.minutes.service.model.AiAsyncSubmitResultDto;
import meetings.minutes.service.model.MinutesAsyncRequestDto;
import meetings.minutes.service.model.MinutesGenerationRequestDto;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.session.entity.Session;
import meetings.session.entity.SessionRecording;
import meetings.session.entity.SessionStatus;
import meetings.session.repository.SessionRecordingRepository;
import meetings.session.repository.SessionRepository;
import meetings.stt.service.SttService;
import meetings.stt.service.model.SttAsyncPollResultDto;
import meetings.stt.service.model.SttAsyncStatus;
import meetings.stt.service.model.SttAsyncSubmitResultDto;
import meetings.stt.service.model.SttResultDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Integration test class for validating AI async flow in MinutesAsyncPipelineService.
 *
 * <p>
 * This test class contains integration tests that verify the complete AI async flow:
 * from STT completion through AI submission, polling, and final completion or failure.
 *
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses real database (H2 in-memory for testing) with @Transactional for rollback</li>
 * <li>Mocks external dependencies (SttService, MinutesAsyncClient) to avoid real API calls</li>
 * <li>Validates state transitions through the AI async pipeline</li>
 * <li>Tests error scenarios: AI_SUBMIT_FAILED, AI_POLL_TIMEOUT, AI_FAILED</li>
 * </ul>
 *
 * <p>
 * Test environment:
 * <ul>
 * <li>{@code @SpringBootTest}: Loads full application context</li>
 * <li>{@code @ActiveProfiles("test")}: Uses test profile</li>
 * <li>{@code @Transactional}: Rolls back after each test</li>
 * <li>{@code @MockBean}: Replaces external service clients with mocks</li>
 * </ul>
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MinutesAsyncPipelineServiceAiAsyncTest {

    /** Repository for async job persistence. */
    @Autowired
    private MinutesAsyncJobRepository jobRepository;

    /** Repository for session data. */
    @Autowired
    private SessionRepository sessionRepository;

    /** Repository for session recording data. */
    @Autowired
    private SessionRecordingRepository sessionRecordingRepository;

    /** Repository for user data. */
    @Autowired
    private UserRepository userRepository;

    /** Repository for company data. */
    @Autowired
    private CompanyRepository companyRepository;

    /** Repository for department data. */
    @Autowired
    private DepartmentRepository departmentRepository;

    /** Repository for membership data. */
    @Autowired
    private MembershipRepository membershipRepository;

    /** Service under test. */
    @Autowired
    private MinutesAsyncPipelineService pipelineService;

    /** Mock for STT service to avoid real STT API calls. */
    @MockBean
    private SttService sttService;

    /** Mock for AI async client to avoid real AI API calls. */
    @MockBean
    private MinutesAsyncClient minutesAsyncClient;

    /** Test user entity. */
    private User testUser;

    /** Test company entity. */
    private Company testCompany;

    /** Test department entity. */
    private Department testDepartment;

    /** Test session entity. */
    private Session testSession;

    /** Test session recording entity. */
    private SessionRecording testRecording;

    /** Test session ID. */
    private Long sessionId;

    /** Test template ID. */
    private static final Long TEMPLATE_ID = 100L;

    /** Test external STT job ID. */
    private static final String STT_JOB_ID = "stt-job-123";

    /** Test external AI job ID. */
    private static final String EXTERNAL_AI_JOB_ID = "ai-job-456";

    /**
     * Sets up common test data before each test.
     *
     * <p>
     * Creates test user, company, department, membership, session, and recording entities.
     * Establishes the necessary database state for pipeline tests.
     */
    @BeforeEach
    void setUp() {
        // Create user
        testUser = User.builder()
                .email("test@example.com")
                .username("Test User")
                .password("password")
                .type(UserType.USER)
                .isActive(true)
                .build();
        testUser = userRepository.save(testUser);

        // Create company
        testCompany = Company.builder()
                .name("Test Company")
                .build();
        testCompany = companyRepository.save(testCompany);

        // Create department
        testDepartment = Department.builder()
                .name("Test Department")
                .company(testCompany)
                .build();
        testDepartment = departmentRepository.save(testDepartment);

        // Create membership
        Membership membership = Membership.builder()
                .user(testUser)
                .company(testCompany)
                .department(testDepartment)
                .role(MembershipRole.COMPANY_ADMIN)
                .status(MembershipStatus.ACTIVE)
                .build();
        membershipRepository.save(membership);

        // Create session
        testSession = Session.builder()
                .company(testCompany)
                .createdBy(testUser)
                .department(testDepartment)
                .status(SessionStatus.UPLOAD_COMPLETED)
                .build();
        testSession = sessionRepository.save(testSession);
        sessionId = testSession.getId();

        // Create session recording
        testRecording = SessionRecording.builder()
                .session(testSession)
                .build();
        testRecording = sessionRecordingRepository.save(testRecording);
    }

    /**
     * Tests that AI_SUBMITTED state transition occurs after STT success.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job exists with STT completed, ready for AI submission</li>
     * <li><strong>When</strong>: pollJob is called and STT returns COMPLETED</li>
     * <li><strong>Then</strong>: Verify job transitions to AI_SUBMITTED state</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>sttStatus is SUCCEEDED</li>
     * <li>minutesStatus is RUNNING</li>
     * <li>aiJobId is set</li>
     * <li>aiStatus is SUBMITTED</li>
     * <li>minutesAsyncClient.submitAsyncJob is called once</li>
     * </ul>
     */
    @Test
    @DisplayName("AI_SUBMITTED state transition after STT success")
    void aiSubmittedStateTransition_AfterSttSuccess() {
        // Given: Create job with STT completed
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(sessionId)
                .templateId(TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .pollAttempts(1)
                .startedAt(LocalDateTime.now())
                .build();
        job.setExternalJobId(STT_JOB_ID);
        job = jobRepository.save(job);
        Long jobId = job.getId();

        // Mock STT poll returns COMPLETED
        when(sttService.pollSessionAudioAsync(STT_JOB_ID, jobId, sessionId)).thenReturn(
                SttAsyncPollResultDto.builder()
                        .jobId(STT_JOB_ID)
                        .status(SttAsyncStatus.COMPLETED)
                        .result(SttResultDto.builder()
                                .fullText("Test transcription")
                                .language("ko")
                                .duration(60.0)
                                .segments(List.of())
                                .speakers(List.of())
                                .build())
                        .build());

        doNothing().when(sttService).saveSessionSttResult(anyLong(), any(SttResultDto.class));

        // Mock AI submit returns success
        when(minutesAsyncClient.submitAsyncJob(any(MinutesGenerationRequestDto.class))).thenReturn(
                AiAsyncSubmitResultDto.builder()
                        .jobId(EXTERNAL_AI_JOB_ID)
                        .status(AiAsyncStatus.SUBMITTED)
                        .build());

        // When
        pipelineService.pollJob(jobId);

        // Then
        MinutesAsyncJob updatedJob = jobRepository.findById(jobId).orElseThrow();
        assertThat(updatedJob.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(updatedJob.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(updatedJob.getAiJobId()).isEqualTo(EXTERNAL_AI_JOB_ID);
        assertThat(updatedJob.getAiStatus()).isEqualTo(AiAsyncStatus.SUBMITTED);
        assertThat(updatedJob.getAiNextPollAt()).isNotNull();
        assertThat(updatedJob.getAiPollAttempts()).isEqualTo(0);

        verify(sttService, times(1)).pollSessionAudioAsync(STT_JOB_ID, jobId, sessionId);
        verify(sttService, times(1)).saveSessionSttResult(anyLong(), any(SttResultDto.class));
        verify(minutesAsyncClient, times(1)).submitAsyncJob(any(MinutesGenerationRequestDto.class));
    }

    /**
     * Tests that AI_POLLING state is maintained during AI processing.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job exists with AI submitted and in PROCESSING state</li>
     * <li><strong>When</strong>: pollJob is called and AI returns PROCESSING</li>
     * <li><strong>Then</strong>: Verify job remains in AI_POLLING state with updated attempt count</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>aiStatus remains PROCESSING</li>
     * <li>aiPollAttempts is incremented</li>
     * <li>aiNextPollAt is updated</li>
     * <li>Job overall status remains RUNNING</li>
     * </ul>
     */
    @Test
    @DisplayName("AI_POLLING state maintained during AI processing")
    void aiPollingState_DuringAiProcessing() {
        // Given: Create job with AI submitted and processing
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(sessionId)
                .templateId(TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .aiJobId(EXTERNAL_AI_JOB_ID)
                .aiStatus(AiAsyncStatus.SUBMITTED)
                .aiPollAttempts(0)
                .aiNextPollAt(LocalDateTime.now())
                .startedAt(LocalDateTime.now())
                .build();
        job = jobRepository.save(job);
        Long jobId = job.getId();

        // Mock AI poll returns PROCESSING
        when(minutesAsyncClient.pollAsyncJob(EXTERNAL_AI_JOB_ID)).thenReturn(
                AiAsyncPollResultDto.builder()
                        .jobId(EXTERNAL_AI_JOB_ID)
                        .status(AiAsyncStatus.PROCESSING)
                        .build());

        // When
        pipelineService.pollJob(jobId);

        // Then
        MinutesAsyncJob updatedJob = jobRepository.findById(jobId).orElseThrow();
        assertThat(updatedJob.getStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(updatedJob.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(updatedJob.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(updatedJob.getAiStatus()).isEqualTo(AiAsyncStatus.PROCESSING);
        assertThat(updatedJob.getAiPollAttempts()).isEqualTo(1);
        assertThat(updatedJob.getAiNextPollAt()).isNotNull();

        verify(minutesAsyncClient, times(1)).pollAsyncJob(EXTERNAL_AI_JOB_ID);
    }

    /**
     * Tests that SUCCEEDED state is reached after AI completion.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job exists with AI processing</li>
     * <li><strong>When</strong>: pollJob is called and AI returns COMPLETED with result</li>
     * <li><strong>Then</strong>: Verify job transitions to SUCCEEDED state</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>status is SUCCEEDED</li>
     * <li>minutesStatus is SUCCEEDED</li>
     * <li>minutesId is set</li>
     * <li>aiStatus is COMPLETED</li>
     * <li>aiNextPollAt is null</li>
     * <li>errorMessage is null</li>
     * </ul>
     */
    @Test
    @DisplayName("SUCCEEDED state after AI completion")
    void succeededState_AfterAiCompletion() {
        // Given: Create job with AI processing
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(sessionId)
                .templateId(TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .aiJobId(EXTERNAL_AI_JOB_ID)
                .aiStatus(AiAsyncStatus.PROCESSING)
                .aiPollAttempts(2)
                .aiNextPollAt(LocalDateTime.now())
                .startedAt(LocalDateTime.now())
                .build();
        job = jobRepository.save(job);
        Long jobId = job.getId();

        // Mock AI poll returns COMPLETED with result
        when(minutesAsyncClient.pollAsyncJob(EXTERNAL_AI_JOB_ID)).thenReturn(
                AiAsyncPollResultDto.builder()
                        .jobId(EXTERNAL_AI_JOB_ID)
                        .status(AiAsyncStatus.COMPLETED)
                        .result(MinutesResultDto.builder()
                                .id(999L)
                                .sessionId(sessionId)
                                .title("Generated Meeting Minutes")
                                .summary("Test summary")
                                .build())
                        .build());

        // When
        pipelineService.pollJob(jobId);

        // Then
        MinutesAsyncJob updatedJob = jobRepository.findById(jobId).orElseThrow();
        assertThat(updatedJob.getStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(updatedJob.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(updatedJob.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(updatedJob.getMinutesId()).isEqualTo(999L);
        assertThat(updatedJob.getAiStatus()).isEqualTo(AiAsyncStatus.COMPLETED);
        assertThat(updatedJob.getAiNextPollAt()).isNull();
        assertThat(updatedJob.getErrorMessage()).isNull();

        verify(minutesAsyncClient, times(1)).pollAsyncJob(EXTERNAL_AI_JOB_ID);
    }

    /**
     * Tests that FAILED state is reached on AI error.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job exists with AI processing</li>
     * <li><strong>When</strong>: pollJob is called and AI returns FAILED with error</li>
     * <li><strong>Then</strong>: Verify job transitions to FAILED state with error message</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>status is FAILED</li>
     * <li>sttStatus is SUCCEEDED (preserved)</li>
     * <li>minutesStatus is FAILED</li>
     * <li>errorMessage contains "AI_FAILED" prefix</li>
     * <li>errorMessage contains the actual error from AI</li>
     * </ul>
     */
    @Test
    @DisplayName("FAILED state on AI error")
    void failedState_OnAiError() {
        // Given: Create job with AI processing
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(sessionId)
                .templateId(TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .aiJobId(EXTERNAL_AI_JOB_ID)
                .aiStatus(AiAsyncStatus.PROCESSING)
                .aiPollAttempts(1)
                .aiNextPollAt(LocalDateTime.now())
                .startedAt(LocalDateTime.now())
                .build();
        job = jobRepository.save(job);
        Long jobId = job.getId();

        // Mock AI poll returns FAILED with error
        when(minutesAsyncClient.pollAsyncJob(EXTERNAL_AI_JOB_ID)).thenReturn(
                AiAsyncPollResultDto.builder()
                        .jobId(EXTERNAL_AI_JOB_ID)
                        .status(AiAsyncStatus.FAILED)
                        .error("AI service returned 500 Internal Server Error")
                        .build());

        // When
        pipelineService.pollJob(jobId);

        // Then
        MinutesAsyncJob updatedJob = jobRepository.findById(jobId).orElseThrow();
        assertThat(updatedJob.getStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(updatedJob.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(updatedJob.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(updatedJob.getErrorMessage()).contains("AI_FAILED");
        assertThat(updatedJob.getErrorMessage()).contains("AI service returned 500 Internal Server Error");

        verify(minutesAsyncClient, times(1)).pollAsyncJob(EXTERNAL_AI_JOB_ID);
    }

    @Test
    @DisplayName("FAILED state stores provider error details separately from user message")
    void failedState_StoresProviderErrorDetailsSeparately() {
        // Given: Create job with AI processing
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(sessionId)
                .templateId(TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .aiJobId(EXTERNAL_AI_JOB_ID)
                .aiStatus(AiAsyncStatus.PROCESSING)
                .aiPollAttempts(1)
                .aiNextPollAt(LocalDateTime.now())
                .startedAt(LocalDateTime.now())
                .build();
        job = jobRepository.save(job);
        Long jobId = job.getId();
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

        when(minutesAsyncClient.pollAsyncJob(EXTERNAL_AI_JOB_ID)).thenReturn(
                AiAsyncPollResultDto.builder()
                        .jobId(EXTERNAL_AI_JOB_ID)
                        .status(AiAsyncStatus.FAILED)
                        .error(failure.getUserMessage())
                        .providerFailure(failure)
                        .build());

        // When
        pipelineService.pollJob(jobId);

        // Then
        MinutesAsyncJob updatedJob = jobRepository.findById(jobId).orElseThrow();
        assertThat(updatedJob.getStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(updatedJob.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(updatedJob.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(updatedJob.getErrorMessage()).isEqualTo(failure.getUserMessage());
        assertThat(updatedJob.getErrorCode()).isEqualTo("GOOGLE_GEMINI_QUOTA_EXHAUSTED");
        assertThat(updatedJob.getRetryAfterSeconds()).isEqualTo(47);
        assertThat(updatedJob.getDeveloperErrorMessage()).contains("generate_content_free_tier_requests");
        assertThat(updatedJob.getErrorMetadata()).containsEntry("providerName", "google-gemini");
        assertThat(updatedJob.getErrorMetadata()).containsEntry("modelName", "gemini-3.1-pro-preview");

        verify(minutesAsyncClient, times(1)).pollAsyncJob(EXTERNAL_AI_JOB_ID);
    }

    /**
     * Tests error message formatting for AI_SUBMIT_FAILED scenario.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job exists with STT completed, ready for AI submission</li>
     * <li><strong>When</strong>: AI submit throws RuntimeException</li>
     * <li><strong>Then</strong>: Verify error message contains "AI_SUBMIT_FAILED" prefix</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>status is FAILED</li>
     * <li>sttStatus is SUCCEEDED (preserved)</li>
     * <li>minutesStatus is FAILED</li>
     * <li>errorMessage contains "AI_SUBMIT_FAILED" prefix</li>
     * <li>errorMessage contains the exception message</li>
     * </ul>
     */
    @Test
    @DisplayName("Error message formatting for AI_SUBMIT_FAILED")
    void errorMessageFormatting_AiSubmitFailed() {
        // Given: Create job with STT completed
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(sessionId)
                .templateId(TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .pollAttempts(1)
                .startedAt(LocalDateTime.now())
                .build();
        job.setExternalJobId(STT_JOB_ID);
        job = jobRepository.save(job);
        Long jobId = job.getId();

        // Mock STT poll returns COMPLETED
        when(sttService.pollSessionAudioAsync(STT_JOB_ID, jobId, sessionId)).thenReturn(
                SttAsyncPollResultDto.builder()
                        .jobId(STT_JOB_ID)
                        .status(SttAsyncStatus.COMPLETED)
                        .result(SttResultDto.builder()
                                .fullText("Test transcription")
                                .language("ko")
                                .duration(60.0)
                                .segments(List.of())
                                .speakers(List.of())
                                .build())
                        .build());

        doNothing().when(sttService).saveSessionSttResult(anyLong(), any(SttResultDto.class));

        // Mock AI submit throws exception
        when(minutesAsyncClient.submitAsyncJob(any(MinutesGenerationRequestDto.class)))
                .thenThrow(new RuntimeException("Vertex AI connection timeout"));

        // When
        pipelineService.pollJob(jobId);

        // Then
        MinutesAsyncJob updatedJob = jobRepository.findById(jobId).orElseThrow();
        assertThat(updatedJob.getStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(updatedJob.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(updatedJob.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(updatedJob.getErrorMessage()).contains("AI_SUBMIT_FAILED");
        assertThat(updatedJob.getErrorMessage()).contains("Vertex AI connection timeout");

        verify(minutesAsyncClient, times(1)).submitAsyncJob(any(MinutesGenerationRequestDto.class));
    }

    /**
     * Tests error message formatting for AI_POLL_TIMEOUT scenario.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job exists with AI submitted but exceeds max poll attempts</li>
     * <li><strong>When</strong>: pollJob is called with max attempts exceeded</li>
     * <li><strong>Then</strong>: Verify error message contains "AI_POLL_TIMEOUT" prefix</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>status is FAILED</li>
     * <li>minutesStatus is FAILED</li>
     * <li>errorMessage contains "AI_POLL_TIMEOUT" prefix</li>
     * <li>errorMessage contains "exceeded AI polling deadline"</li>
     * </ul>
     */
    @Test
    @DisplayName("Error message formatting for AI_POLL_TIMEOUT")
    void errorMessageFormatting_AiPollTimeout() {
        // Given: Create job with AI processing at max attempts
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(sessionId)
                .templateId(TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .aiJobId(EXTERNAL_AI_JOB_ID)
                .aiStatus(AiAsyncStatus.PROCESSING)
                .aiPollAttempts(91)  // Exceeds AI_MAX_POLL_ATTEMPTS (90)
                .aiNextPollAt(LocalDateTime.now())
                .startedAt(LocalDateTime.now().minusMinutes(16))  // Exceeds AI_POLL_TIMEOUT (15 min)
                .build();
        job = jobRepository.save(job);
        Long jobId = job.getId();

        // When
        pipelineService.pollJob(jobId);

        // Then
        MinutesAsyncJob updatedJob = jobRepository.findById(jobId).orElseThrow();
        assertThat(updatedJob.getStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(updatedJob.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(updatedJob.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(updatedJob.getErrorMessage()).contains("AI_POLL_TIMEOUT");
        assertThat(updatedJob.getErrorMessage()).contains("exceeded AI polling deadline");
    }

    /**
     * Tests that FAILED state is reached when AI returns null result after completion.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job exists with AI processing</li>
     * <li><strong>When</strong>: pollJob is called and AI returns COMPLETED but with null result</li>
     * <li><strong>Then</strong>: Verify job transitions to FAILED state with appropriate error</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>status is FAILED</li>
     * <li>minutesStatus is FAILED</li>
     * <li>errorMessage contains "AI_FAILED" prefix</li>
     * <li>errorMessage contains "completed status without minutes result"</li>
     * </ul>
     */
    @Test
    @DisplayName("FAILED state when AI returns null result after completion")
    void failedState_WhenAiReturnsNullResult() {
        // Given: Create job with AI processing
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(sessionId)
                .templateId(TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .aiJobId(EXTERNAL_AI_JOB_ID)
                .aiStatus(AiAsyncStatus.PROCESSING)
                .aiPollAttempts(1)
                .aiNextPollAt(LocalDateTime.now())
                .startedAt(LocalDateTime.now())
                .build();
        job = jobRepository.save(job);
        Long jobId = job.getId();

        // Mock AI poll returns COMPLETED but with null result
        when(minutesAsyncClient.pollAsyncJob(EXTERNAL_AI_JOB_ID)).thenReturn(
                AiAsyncPollResultDto.builder()
                        .jobId(EXTERNAL_AI_JOB_ID)
                        .status(AiAsyncStatus.COMPLETED)
                        .result(null)
                        .build());

        // When
        pipelineService.pollJob(jobId);

        // Then
        MinutesAsyncJob updatedJob = jobRepository.findById(jobId).orElseThrow();
        assertThat(updatedJob.getStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(updatedJob.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(updatedJob.getErrorMessage()).contains("AI_FAILED");
        assertThat(updatedJob.getErrorMessage()).contains("completed status without minutes result");

        verify(minutesAsyncClient, times(1)).pollAsyncJob(EXTERNAL_AI_JOB_ID);
    }

    /**
     * Tests that pollJob handles transient AI poll errors and reschedules.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job exists with AI submitted</li>
     * <li><strong>When</strong>: pollJob is called but AI poll throws exception</li>
     * <li><strong>Then</strong>: Verify job reschedules polling without failing</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>status remains RUNNING</li>
     * <li>aiPollAttempts is incremented</li>
     * <li>aiNextPollAt is updated</li>
     * <li>Job is not marked as FAILED</li>
     * </ul>
     */
    @Test
    @DisplayName("Reschedules polling on transient AI poll error")
    void reschedulesPolling_OnTransientAiPollError() {
        // Given: Create job with AI submitted
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(sessionId)
                .templateId(TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .aiJobId(EXTERNAL_AI_JOB_ID)
                .aiStatus(AiAsyncStatus.SUBMITTED)
                .aiPollAttempts(0)
                .aiNextPollAt(LocalDateTime.now())
                .startedAt(LocalDateTime.now())
                .build();
        job = jobRepository.save(job);
        Long jobId = job.getId();

        // Mock AI poll throws exception
        when(minutesAsyncClient.pollAsyncJob(EXTERNAL_AI_JOB_ID))
                .thenThrow(new RuntimeException("Temporary network error"));

        // When
        pipelineService.pollJob(jobId);

        // Then
        MinutesAsyncJob updatedJob = jobRepository.findById(jobId).orElseThrow();
        assertThat(updatedJob.getStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(updatedJob.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(updatedJob.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(updatedJob.getAiPollAttempts()).isEqualTo(1);
        assertThat(updatedJob.getAiNextPollAt()).isNotNull();
        assertThat(updatedJob.getErrorMessage()).isNull();

        verify(minutesAsyncClient, times(1)).pollAsyncJob(EXTERNAL_AI_JOB_ID);
    }

    /**
     * Tests complete flow from STT success through AI completion.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Job exists with STT running</li>
     * <li><strong>When</strong>: STT completes, AI is submitted, AI processes, AI completes</li>
     * <li><strong>Then</strong>: Verify complete state transitions through all phases</li>
     * </ol>
     *
     * <p>
     * Verification:
     * <ul>
     * <li>Phase 1: STT success -> AI_SUBMITTED</li>
     * <li>Phase 2: AI processing -> AI_POLLING</li>
     * <li>Phase 3: AI complete -> SUCCEEDED</li>
     * </ul>
     */
    @Test
    @DisplayName("Complete flow from STT success through AI completion")
    void completeFlow_FromSttSuccessToAiCompletion() {
        // Given: Create job with STT running
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(sessionId)
                .templateId(TEMPLATE_ID)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .pollAttempts(1)
                .startedAt(LocalDateTime.now())
                .build();
        job.setExternalJobId(STT_JOB_ID);
        job = jobRepository.save(job);
        Long jobId = job.getId();

        // Phase 1: STT completes, AI is submitted
        when(sttService.pollSessionAudioAsync(STT_JOB_ID, jobId, sessionId)).thenReturn(
                SttAsyncPollResultDto.builder()
                        .jobId(STT_JOB_ID)
                        .status(SttAsyncStatus.COMPLETED)
                        .result(SttResultDto.builder()
                                .fullText("Test transcription")
                                .language("ko")
                                .duration(60.0)
                                .segments(List.of())
                                .speakers(List.of())
                                .build())
                        .build());
        doNothing().when(sttService).saveSessionSttResult(anyLong(), any(SttResultDto.class));
        when(minutesAsyncClient.submitAsyncJob(any(MinutesGenerationRequestDto.class))).thenReturn(
                AiAsyncSubmitResultDto.builder()
                        .jobId(EXTERNAL_AI_JOB_ID)
                        .status(AiAsyncStatus.SUBMITTED)
                        .build());

        pipelineService.pollJob(jobId);

        // Verify Phase 1
        MinutesAsyncJob phase1Job = jobRepository.findById(jobId).orElseThrow();
        assertThat(phase1Job.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(phase1Job.getAiJobId()).isEqualTo(EXTERNAL_AI_JOB_ID);
        assertThat(phase1Job.getAiStatus()).isEqualTo(AiAsyncStatus.SUBMITTED);

        // Phase 2: AI processing
        when(minutesAsyncClient.pollAsyncJob(EXTERNAL_AI_JOB_ID)).thenReturn(
                AiAsyncPollResultDto.builder()
                        .jobId(EXTERNAL_AI_JOB_ID)
                        .status(AiAsyncStatus.PROCESSING)
                        .build());

        pipelineService.pollJob(jobId);

        // Verify Phase 2
        MinutesAsyncJob phase2Job = jobRepository.findById(jobId).orElseThrow();
        assertThat(phase2Job.getStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(phase2Job.getAiStatus()).isEqualTo(AiAsyncStatus.PROCESSING);
        assertThat(phase2Job.getAiPollAttempts()).isEqualTo(1);

        // Phase 3: AI completes
        when(minutesAsyncClient.pollAsyncJob(EXTERNAL_AI_JOB_ID)).thenReturn(
                AiAsyncPollResultDto.builder()
                        .jobId(EXTERNAL_AI_JOB_ID)
                        .status(AiAsyncStatus.COMPLETED)
                        .result(MinutesResultDto.builder()
                                .id(888L)
                                .sessionId(sessionId)
                                .title("Final Meeting Minutes")
                                .build())
                        .build());

        pipelineService.pollJob(jobId);

        // Verify Phase 3
        MinutesAsyncJob phase3Job = jobRepository.findById(jobId).orElseThrow();
        assertThat(phase3Job.getStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(phase3Job.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(phase3Job.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(phase3Job.getMinutesId()).isEqualTo(888L);
        assertThat(phase3Job.getAiStatus()).isEqualTo(AiAsyncStatus.COMPLETED);
        assertThat(phase3Job.getAiNextPollAt()).isNull();
    }
}
