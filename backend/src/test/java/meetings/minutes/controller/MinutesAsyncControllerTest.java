package meetings.minutes.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import meetings.accounts.entity.User;
import meetings.accounts.filter.JwtAuthenticationFilter;
import meetings.accounts.repository.UserRepository;
import meetings.common.exception.ResourceNotFoundException;
import meetings.config.SecurityConfig;
import meetings.minutes.controller.model.MinutesAsyncRecoveryStartRequest;
import meetings.minutes.controller.model.MinutesAsyncStartRequest;
import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import meetings.minutes.repository.MinutesAsyncJobRepository;
import meetings.minutes.service.MinutesAsyncPipelineService;
import meetings.minutes.service.MinutesService;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.minutes.service.model.MinutesAsyncStatusDto;
import meetings.session.service.RecoveryPrepareService;
import meetings.session.service.SessionService;
import meetings.session.service.model.AudioUploadResultDto;
import meetings.session.service.model.SessionDto;
import meetings.storage.service.model.FileDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test class for validating behavior of {@link MinutesAsyncController}.
 *
 * <p>
 * This test class contains unit tests for endpoints of the MinutesAsyncController.
 * It uses MockMvc to simulate HTTP requests and mocks the service and repository layers.
 *
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses MockMvc for web layer testing</li>
 * <li>Mocks {@link MinutesAsyncPipelineService}, {@link MinutesAsyncJobRepository}, and {@link UserRepository}</li>
 * <li>Validates success and error scenarios for startJob and getJobStatus endpoints</li>
 * </ul>
 */
@WebMvcTest(controllers = MinutesAsyncController.class, excludeAutoConfiguration = SecurityAutoConfiguration.class, excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class),
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class)
})
@AutoConfigureMockMvc(addFilters = false)
class MinutesAsyncControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MinutesAsyncPipelineService minutesAsyncPipelineService;

    @MockBean
    private MinutesAsyncJobRepository minutesAsyncJobRepository;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private SessionService sessionService;

    @MockBean
    private MinutesService minutesService;

    @MockBean
    private RecoveryPrepareService recoveryPrepareService;

    private Authentication authentication;

    /**
     * Sets up the test environment.
     * Mocks the authenticated user and their claims.
     */
    @BeforeEach
    void setUp() {
        User user = User.builder()
                .email("user@example.com")
                .username("TestUser")
                .build();
        when(userRepository.findById(any())).thenReturn(Optional.of(user));

        // Mock Claims and Authentication for JwtAuthenticationUtils.getUserId()
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(1L);
        when(claims.getSubject()).thenReturn("user@example.com");

        authentication = mock(Authentication.class);
        when(authentication.getDetails()).thenReturn(claims);
    }

    /**
     * Tests successful async job start.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid start request</li>
     * <li><strong>When</strong>: POST /api/v1/minutes/async is called</li>
     * <li><strong>Then</strong>: Returns 202 Accepted and the job ID</li>
     * </ol>
     */
    @Test
    @DisplayName("Start Job: Success")
    void startJob_Success() throws Exception {
        // Given
        MinutesAsyncStartRequest request = MinutesAsyncStartRequest.builder()
                .sessionId(1L)
                .templateId(1L)
                .meetingDateTime(LocalDateTime.now())
                .build();

        when(minutesAsyncPipelineService.startJob(any(), any())).thenReturn(123L);

        // When & Then
        mockMvc.perform(post("/api/v1/minutes/async")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.body.jobId").value(123L))
                .andExpect(jsonPath("$.body.sessionId").value(1L));
    }

    @Test
    @DisplayName("Start Upload Job: Success")
    void startUploadJob_Success() throws Exception {
        MockMultipartFile audio = new MockMultipartFile(
                "audio",
                "test-audio.webm",
                "audio/webm",
                "audio-bytes".getBytes());

        AudioUploadResultDto uploadResult = AudioUploadResultDto.builder()
                .session(SessionDto.builder().id(55L).build())
                .file(FileDto.builder().id(88L).build())
                .build();

        when(sessionService.uploadAudioFile(any(), any(), any())).thenReturn(uploadResult);
        when(minutesAsyncPipelineService.startJob(any(), any())).thenReturn(123L);

        mockMvc.perform(multipart("/api/v1/minutes/async/upload")
                        .file(audio)
                        .param("templateId", "1")
                        .param("meetingDateTime", "2026-02-07T10:00:00")
                        .principal(authentication))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.body.jobId").value(123L))
                .andExpect(jsonPath("$.body.sessionId").value(55L));
    }

    @Test
    @DisplayName("Start Upload Job: Missing audio returns 400")
    void startUploadJob_MissingAudio_BadRequest() throws Exception {
        mockMvc.perform(multipart("/api/v1/minutes/async/upload")
                        .param("templateId", "1")
                        .param("meetingDateTime", "2026-02-07T10:00:00")
                        .principal(authentication))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("BAD_REQUEST"));
    }

    @Test
    @DisplayName("Start Recovery Job: Success")
    void startRecoveryJob_Success() throws Exception {
        MinutesAsyncRecoveryStartRequest request = MinutesAsyncRecoveryStartRequest.builder()
                .templateId(7L)
                .meetingDateTime(LocalDateTime.of(2026, 3, 31, 9, 0))
                .build();

        when(minutesAsyncPipelineService.startJob(any(), any())).thenReturn(777L);

        mockMvc.perform(post("/api/v1/minutes/async/sessions/55/recovery")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.body.jobId").value(777L))
                .andExpect(jsonPath("$.body.sessionId").value(55L));
    }

    /**
     * Tests successful job status retrieval.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Existing job ID</li>
     * <li><strong>When</strong>: GET /api/v1/minutes/async/status/{jobId} is called</li>
     * <li><strong>Then</strong>: Returns 200 OK and job status</li>
     * </ol>
     */
    @Test
    @DisplayName("Get Job Status: Success")
    void getJobStatus_Success() throws Exception {
        // Given
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(1L)
                .templateId(1L)
                .status(MinutesAsyncJobStatus.SUCCEEDED)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .build();

        when(minutesAsyncPipelineService.getJobStatus(any(), eq(123L))).thenReturn(MinutesAsyncStatusDto.of(job));

        // When & Then
        mockMvc.perform(get("/api/v1/minutes/async/status/123")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.body.sessionId").value(1L))
                .andExpect(jsonPath("$.body.sttStatus").value("SUCCEEDED"))
                .andExpect(jsonPath("$.body.minutesStatus").value("SUCCEEDED"))
                .andExpect(jsonPath("$.body.stage").value("COMPLETED"))
                .andExpect(jsonPath("$.body.progressStep").value(5));
    }

    @Test
    @DisplayName("Get Job Status: Running excludes result")
    void getJobStatus_Running_WithoutResult() throws Exception {
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(1L)
                .templateId(1L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .build();

        when(minutesAsyncPipelineService.getJobStatus(any(), eq(321L))).thenReturn(MinutesAsyncStatusDto.of(job));

        mockMvc.perform(get("/api/v1/minutes/async/status/321")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.status").value("RUNNING"))
                .andExpect(jsonPath("$.body.sessionId").value(1L))
                .andExpect(jsonPath("$.body.sttStatus").value("RUNNING"))
                .andExpect(jsonPath("$.body.minutesStatus").value("PENDING"))
                .andExpect(jsonPath("$.body.stage").value("STT_IN_PROGRESS"))
                .andExpect(jsonPath("$.body.progressStep").value(2))
                .andExpect(jsonPath("$.body.result").doesNotExist());
    }

    @Test
    @DisplayName("Get Job Status: Provider failure exposes safe error fields only")
    void getJobStatus_ProviderFailure_ExposesSafeErrorFieldsOnly() throws Exception {
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(1L)
                .templateId(1L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .build();
        job.updateStatus(MinutesAsyncJobStatus.FAILED);
        job.updateMinutesStatus(MinutesAsyncJobStatus.FAILED);
        job.setErrorMessage("Google Gemini 사용량 한도를 초과해 회의록 생성이 일시 중단되었습니다. 잠시 후 다시 시도하거나 관리자에게 문의해 주세요.");
        job.setErrorCode("GOOGLE_GEMINI_QUOTA_EXHAUSTED");
        job.setDeveloperErrorMessage("Quota exceeded for metric: generativelanguage.googleapis.com/generate_content_free_tier_requests");
        job.setRetryAfterSeconds(47);

        when(minutesAsyncPipelineService.getJobStatus(any(), eq(429L))).thenReturn(MinutesAsyncStatusDto.of(job));

        mockMvc.perform(get("/api/v1/minutes/async/status/429")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.status").value("FAILED"))
                .andExpect(jsonPath("$.body.errorCode").value("GOOGLE_GEMINI_QUOTA_EXHAUSTED"))
                .andExpect(jsonPath("$.body.retryAfterSeconds").value(47))
                .andExpect(jsonPath("$.body.errorMessage").value("Google Gemini 사용량 한도를 초과해 회의록 생성이 일시 중단되었습니다. 잠시 후 다시 시도하거나 관리자에게 문의해 주세요."))
                .andExpect(jsonPath("$.body.errorMessage").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("generativelanguage.googleapis.com"))))
                .andExpect(jsonPath("$.body.developerErrorMessage").doesNotExist());
    }

    @Test
    @DisplayName("Get Job Status: Minutes stage running maps progress")
    void getJobStatus_MinutesRunning_MapsStage() throws Exception {
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(1L)
                .templateId(1L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .build();

        when(minutesAsyncPipelineService.getJobStatus(any(), eq(654L))).thenReturn(MinutesAsyncStatusDto.of(job));

        mockMvc.perform(get("/api/v1/minutes/async/status/654")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.status").value("RUNNING"))
                .andExpect(jsonPath("$.body.sessionId").value(1L))
                .andExpect(jsonPath("$.body.sttStatus").value("SUCCEEDED"))
                .andExpect(jsonPath("$.body.minutesStatus").value("RUNNING"))
                .andExpect(jsonPath("$.body.stage").value("MINUTES_IN_PROGRESS"))
                .andExpect(jsonPath("$.body.progressStep").value(3))
                .andExpect(jsonPath("$.body.result").doesNotExist());
    }

    @Test
    @DisplayName("Get Job Status: Succeeded includes result")
    void getJobStatus_Succeeded_WithResult() throws Exception {
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(1L)
                .templateId(1L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.SUCCEEDED)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .build();
        job.setMinutesId(444L);
        job.markEmailRunning(2);
        job.recordEmailResult(List.of("a@test.com", "b@test.com"), List.of("a@test.com", "b@test.com"), List.of());

        MinutesResultDto result = MinutesResultDto.builder()
                .id(444L)
                .title("회의록")
                .summary("요약")
                .build();

        when(minutesAsyncPipelineService.getJobStatus(any(), eq(123L))).thenReturn(MinutesAsyncStatusDto.of(job, result));

        mockMvc.perform(get("/api/v1/minutes/async/status/123")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.body.sessionId").value(1L))
                .andExpect(jsonPath("$.body.sttStatus").value("SUCCEEDED"))
                .andExpect(jsonPath("$.body.minutesStatus").value("SUCCEEDED"))
                .andExpect(jsonPath("$.body.stage").value("COMPLETED"))
                .andExpect(jsonPath("$.body.progressStep").value(5))
                .andExpect(jsonPath("$.body.minutesId").value(444L))
                .andExpect(jsonPath("$.body.result.id").value(444L))
                .andExpect(jsonPath("$.body.result.title").value("회의록"));

    }

    @Test
    @DisplayName("Get Job Status: Succeeded includes automatic email delivery status")
    void getJobStatus_Succeeded_IncludesEmailStatus() throws Exception {
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(1L)
                .templateId(1L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.SUCCEEDED)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .build();
        job.setMinutesId(444L);
        job.markEmailRunning(2);
        job.recordEmailResult(List.of("a@test.com", "b@test.com"), List.of("a@test.com", "b@test.com"), List.of());

        MinutesResultDto result = MinutesResultDto.builder()
                .id(444L)
                .title("회의록")
                .summary("요약")
                .build();

        when(minutesAsyncPipelineService.getJobStatus(any(), eq(123L))).thenReturn(MinutesAsyncStatusDto.of(job, result));

        mockMvc.perform(get("/api/v1/minutes/async/status/123")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.emailStatus").value("SENT"))
                .andExpect(jsonPath("$.body.emailRequestedCount").value(2))
                .andExpect(jsonPath("$.body.emailSentCount").value(2))
                .andExpect(jsonPath("$.body.emailFailedCount").value(0))
                .andExpect(jsonPath("$.body.emailFailedRecipients").isArray());
    }

    @Test
    @DisplayName("Get Job Status: Result fetch failure returns FAILED payload")
    void getJobStatus_Succeeded_ResultFetchFails_ReturnsFailedStatus() throws Exception {
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(1L)
                .templateId(1L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.SUCCEEDED)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .build();
        job.setMinutesId(444L);

        when(minutesAsyncPipelineService.getJobStatus(any(), eq(123L)))
                .thenReturn(MinutesAsyncStatusDto.ofResultFetchFailure(job,
                        "RESULT_FETCH_FAILED: minutes payload missing"));

        mockMvc.perform(get("/api/v1/minutes/async/status/123")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.status").value("FAILED"))
                .andExpect(jsonPath("$.body.sessionId").value(1L))
                .andExpect(jsonPath("$.body.sttStatus").value("SUCCEEDED"))
                .andExpect(jsonPath("$.body.minutesStatus").value("FAILED"))
                .andExpect(jsonPath("$.body.stage").value("FAILED"))
                .andExpect(jsonPath("$.body.progressStep").value(3))
                .andExpect(jsonPath("$.body.failedStage").value("MINUTES"))
                .andExpect(jsonPath("$.body.errorMessage").value("RESULT_FETCH_FAILED: minutes payload missing"))
                .andExpect(jsonPath("$.body.result").doesNotExist());
    }

    @Test
    @DisplayName("Get Job Status: STT failure maps failedStage STT")
    void getJobStatus_FailedStt_MapsFailedStageStt() throws Exception {
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(1L)
                .templateId(1L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.FAILED)
                .sttStatus(MinutesAsyncJobStatus.FAILED)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .build();
        job.setErrorMessage("STT_POLL_FAILED: provider timeout");

        when(minutesAsyncPipelineService.getJobStatus(any(), eq(222L))).thenReturn(MinutesAsyncStatusDto.of(job));

        mockMvc.perform(get("/api/v1/minutes/async/status/222")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.status").value("FAILED"))
                .andExpect(jsonPath("$.body.failedStage").value("STT"))
                .andExpect(jsonPath("$.body.stage").value("FAILED"))
                .andExpect(jsonPath("$.body.progressStep").value(2))
                .andExpect(jsonPath("$.body.errorMessage").value("STT_POLL_FAILED: provider timeout"));
    }

    @Test
    @DisplayName("Get Job Status: Minutes failure maps failedStage MINUTES")
    void getJobStatus_FailedMinutes_MapsFailedStageMinutes() throws Exception {
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(1L)
                .templateId(1L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.FAILED)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.FAILED)
                .build();
        job.setErrorMessage("GEMINI_FAILED: model error");

        when(minutesAsyncPipelineService.getJobStatus(any(), eq(333L))).thenReturn(MinutesAsyncStatusDto.of(job));

        mockMvc.perform(get("/api/v1/minutes/async/status/333")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.status").value("FAILED"))
                .andExpect(jsonPath("$.body.failedStage").value("MINUTES"))
                .andExpect(jsonPath("$.body.stage").value("FAILED"))
                .andExpect(jsonPath("$.body.progressStep").value(3))
                .andExpect(jsonPath("$.body.errorMessage").value("GEMINI_FAILED: model error"));
    }

    /**
     * Tests job status retrieval when job is not found.
     *
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Non-existent job ID</li>
     * <li><strong>When</strong>: GET /api/v1/minutes/async/status/{jobId} is called</li>
     * <li><strong>Then</strong>: Returns 404 Not Found</li>
     * </ol>
     */
    @Test
    @DisplayName("Get Job Status: Not Found")
    void getJobStatus_NotFound() throws Exception {
        // Given
        when(minutesAsyncPipelineService.getJobStatus(any(), eq(999L)))
                .thenThrow(new ResourceNotFoundException("MinutesAsyncJob", 999L));

        // When & Then
        mockMvc.perform(get("/api/v1/minutes/async/status/999")
                        .principal(authentication))
                .andExpect(status().isNotFound());
    }
}
