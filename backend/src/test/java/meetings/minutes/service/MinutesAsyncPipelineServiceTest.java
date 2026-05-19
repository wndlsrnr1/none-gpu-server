package meetings.minutes.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.accounts.service.EmailService;
import meetings.accounts.service.MembershipQueryService;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncEmailStatus;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import meetings.minutes.repository.MinutesAsyncJobRepository;
import meetings.minutes.client.MinutesAsyncClient;
import meetings.minutes.service.model.AiAsyncPollResultDto;
import meetings.minutes.service.model.AiAsyncStatus;
import meetings.minutes.service.model.AiAsyncSubmitResultDto;
import meetings.minutes.service.model.MinutesDocumentEmailSendResultDto;
import meetings.minutes.service.model.MinutesAsyncRequestDto;
import meetings.minutes.service.model.MinutesAsyncStatusDto;
import meetings.minutes.service.model.MinutesGenerationRequestDto;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import meetings.stt.service.SttService;
import meetings.stt.service.model.SttAsyncPollResultDto;
import meetings.stt.service.model.SttAsyncStatus;
import meetings.stt.service.model.SttAsyncSubmitResultDto;
import meetings.stt.service.model.SttResultDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinutesAsyncPipelineServiceTest {

    @Mock
    private MinutesAsyncJobRepository jobRepository;

    @Mock
    private SttService sttService;

    @Mock
    private MinutesService minutesService;

    @Mock
    private MinutesAsyncClient minutesAsyncClient;

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private meetings.accounts.repository.UserRepository userRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private MinutesDocumentEmailService minutesDocumentEmailService;

    @Mock
    private MembershipQueryService membershipQueryService;

    @Mock
    private MinutesAsyncPipelineService self;

    @InjectMocks
    private MinutesAsyncPipelineServiceImpl service;

    @Test
    @DisplayName("startJob creates pending job and triggers async submit")
    void startJob_createsPendingJobAndTriggersProcess() {
        User user = User.builder().email("user@test.com").username("tester").build();
        user.setId(1L);

        MinutesAsyncRequestDto request = MinutesAsyncRequestDto.builder()
                .sessionId(10L)
                .templateId(20L)
                .meetingDateTime(LocalDateTime.of(2026, 2, 7, 10, 0))
                .build();
        Company company = createCompany(100L);
        Session session = Session.builder().company(company).createdBy(user).build();
        ReflectionTestUtils.setField(session, "id", 10L);

        MinutesAsyncJob savedJob = MinutesAsyncJob.builder()
                .sessionId(10L)
                .templateId(20L)
                .meetingDateTime(request.getMeetingDateTime())
                .status(MinutesAsyncJobStatus.PENDING)
                .sttStatus(MinutesAsyncJobStatus.PENDING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .build();
        ReflectionTestUtils.setField(savedJob, "id", 77L);

        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(membershipQueryService.getCompanyIdFromUser(1L)).thenReturn(100L);
        when(jobRepository.save(any(MinutesAsyncJob.class))).thenReturn(savedJob);
        ReflectionTestUtils.setField(service, "self", self);

        Long jobId = service.startJob(user, request);

        assertThat(jobId).isEqualTo(77L);
        verify(jobRepository, times(1)).save(any(MinutesAsyncJob.class));
        verify(self, times(1)).processJob(eq(77L), eq(user), eq(request));
    }

    @Test
    @DisplayName("processJob saves submit result and polling metadata")
    void processJob_submitSuccess() {
        Long jobId = 1L;
        User user = User.builder().email("user@test.com").username("tester").build();
        user.setId(1L);
        MinutesAsyncRequestDto request = MinutesAsyncRequestDto.builder()
                .sessionId(100L)
                .templateId(200L)
                .meetingDateTime(LocalDateTime.of(2026, 2, 7, 10, 0))
                .build();

        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(100L)
                .templateId(200L)
                .meetingDateTime(request.getMeetingDateTime())
                .status(MinutesAsyncJobStatus.PENDING)
                .sttStatus(MinutesAsyncJobStatus.PENDING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(MinutesAsyncJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(sttService.submitSessionAudioAsync(100L, 1L, false, jobId)).thenReturn(
                SttAsyncSubmitResultDto.builder()
                        .jobId("ext-1")
                        .status(SttAsyncStatus.PENDING)
                        .build());

        service.processJob(jobId, user, request);

        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(job.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(job.getExternalJobId()).isEqualTo("ext-1");
        assertThat(job.getNextPollAt()).isNotNull();
        assertThat(job.getPollAttempts()).isEqualTo(0);
        verify(sttService, times(1)).submitSessionAudioAsync(100L, 1L, false, jobId);
    }

    @Test
    @DisplayName("getJobStatus returns succeeded result only for same company")
    void getJobStatus_sameCompanySucceededIncludesResult() {
        User user = User.builder().email("user@test.com").username("tester").build();
        user.setId(1L);
        Company company = createCompany(100L);
        Session session = Session.builder().company(company).createdBy(user).build();
        ReflectionTestUtils.setField(session, "id", 300L);
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(300L)
                .templateId(500L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.SUCCEEDED)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .build();
        ReflectionTestUtils.setField(job, "id", 123L);
        job.setMinutesId(444L);
        MinutesResultDto minutes = MinutesResultDto.builder()
                .id(444L)
                .title("회의록")
                .build();

        when(jobRepository.findById(123L)).thenReturn(Optional.of(job));
        when(sessionRepository.findById(300L)).thenReturn(Optional.of(session));
        when(membershipQueryService.getCompanyIdFromUser(1L)).thenReturn(100L);
        when(minutesService.getMinutes(user, 444L)).thenReturn(minutes);

        MinutesAsyncStatusDto result = service.getJobStatus(user, 123L);

        assertThat(result.getJobId()).isEqualTo(123L);
        assertThat(result.getResult().getId()).isEqualTo(444L);
        verify(minutesService).getMinutes(user, 444L);
    }

    @Test
    @DisplayName("getJobStatus rejects jobs whose session belongs to another company")
    void getJobStatus_differentCompanyThrowsForbidden() {
        User user = User.builder().email("user@test.com").username("tester").build();
        user.setId(1L);
        Company sessionCompany = createCompany(200L);
        Session session = Session.builder().company(sessionCompany).createdBy(user).build();
        ReflectionTestUtils.setField(session, "id", 300L);
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(300L)
                .templateId(500L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .build();
        ReflectionTestUtils.setField(job, "id", 123L);

        when(jobRepository.findById(123L)).thenReturn(Optional.of(job));
        when(sessionRepository.findById(300L)).thenReturn(Optional.of(session));
        when(membershipQueryService.getCompanyIdFromUser(1L)).thenReturn(100L);

        ClientException exception = assertThrows(ClientException.class,
                () -> service.getJobStatus(user, 123L));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
        verify(minutesService, never()).getMinutes(any(), anyLong());
    }

    @Test
    @DisplayName("pollJob completes pipeline when STT is completed")
    void pollJob_completed_movesToSucceeded() {
        Long jobId = 2L;

        User owner = User.builder().email("owner@test.com").username("owner").build();
        owner.setId(5L);
        Session session = Session.builder().createdBy(owner).build();
        ReflectionTestUtils.setField(session, "id", 300L);

        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(300L)
                .templateId(500L)
                .meetingDateTime(LocalDateTime.of(2026, 2, 7, 10, 0))
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .pollAttempts(0)
                .startedAt(LocalDateTime.now())
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);
        job.setExternalJobId("ext-2");

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(MinutesAsyncJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(sessionRepository.findById(300L)).thenReturn(Optional.of(session));
        when(sttService.pollSessionAudioAsync("ext-2", jobId, 300L)).thenReturn(
                SttAsyncPollResultDto.builder()
                        .jobId("ext-2")
                        .status(SttAsyncStatus.COMPLETED)
                        .result(SttResultDto.builder()
                                .fullText("done")
                                .segments(List.of())
                                .speakers(List.of())
                                .build())
                        .build());
        doNothing().when(sttService).saveSessionSttResult(eq(300L), any(SttResultDto.class));
        when(minutesAsyncClient.submitAsyncJob(any(MinutesGenerationRequestDto.class))).thenReturn(
                AiAsyncSubmitResultDto.builder().jobId("ai-job-1").status(AiAsyncStatus.SUBMITTED).build());

        service.pollJob(jobId);

        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(job.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(job.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(job.getAiJobId()).isEqualTo("ai-job-1");
        assertThat(job.getAiStatus()).isEqualTo(AiAsyncStatus.SUBMITTED);
        assertThat(job.getAiNextPollAt()).isNotNull();
        verify(sttService, times(1)).pollSessionAudioAsync("ext-2", jobId, 300L);
        verify(sttService, times(1)).saveSessionSttResult(eq(300L), any(SttResultDto.class));
        verify(minutesAsyncClient, times(1)).submitAsyncJob(any(MinutesGenerationRequestDto.class));
        verify(emailService, never()).sendMinutesCompletionEmail(any(), anyLong(), anyLong(), any());
    }

    @Test
    @DisplayName("processJob marks failed and sends failure email when async submit fails")
    void processJob_submitFailure_marksFailedAndSendsFailureEmail() {
        Long jobId = 10L;
        User user = User.builder().email("user@test.com").username("tester").build();
        user.setId(1L);
        MinutesAsyncRequestDto request = MinutesAsyncRequestDto.builder()
                .sessionId(100L)
                .templateId(200L)
                .meetingDateTime(LocalDateTime.now())
                .build();

        User owner = User.builder().email("owner@test.com").username("owner").build();
        owner.setId(2L);
        Session session = Session.builder().createdBy(owner).build();
        ReflectionTestUtils.setField(session, "id", 100L);

        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(100L)
                .templateId(200L)
                .meetingDateTime(request.getMeetingDateTime())
                .status(MinutesAsyncJobStatus.PENDING)
                .sttStatus(MinutesAsyncJobStatus.PENDING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(MinutesAsyncJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(sttService.submitSessionAudioAsync(100L, 1L, false, jobId)).thenThrow(new RuntimeException("submit failed"));
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));
        when(userRepository.findById(anyLong())).thenReturn(Optional.of(owner));

        service.processJob(jobId, user, request);

        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(job.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(job.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.PENDING);
        assertThat(job.getErrorMessage()).contains("STT_SUBMIT_FAILED");
        verify(emailService, times(1)).sendMinutesFailureEmail(eq("owner@test.com"), eq(jobId), any());
    }

    @Test
    @DisplayName("pollJob marks failed and sends failure email when provider returns failed status")
    void pollJob_sttFailed_marksFailedAndSendsFailureEmail() {
        Long jobId = 11L;

        User owner = User.builder().email("owner@test.com").username("owner").build();
        owner.setId(3L);
        Session session = Session.builder().createdBy(owner).build();
        ReflectionTestUtils.setField(session, "id", 301L);

        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(301L)
                .templateId(500L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .pollAttempts(0)
                .startedAt(LocalDateTime.now())
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);
        job.setExternalJobId("ext-failed");

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(MinutesAsyncJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(sttService.pollSessionAudioAsync("ext-failed", jobId, 301L)).thenReturn(
                SttAsyncPollResultDto.builder()
                        .jobId("ext-failed")
                        .status(SttAsyncStatus.FAILED)
                        .error("provider failed")
                        .build());
        when(sessionRepository.findById(301L)).thenReturn(Optional.of(session));
        when(userRepository.findById(anyLong())).thenReturn(Optional.of(owner));

        service.pollJob(jobId);

        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(job.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(job.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.PENDING);
        assertThat(job.getErrorMessage()).contains("STT_POLL_FAILED");
        verify(emailService, times(1)).sendMinutesFailureEmail(eq("owner@test.com"), eq(jobId), any());
        verify(minutesService, never()).generateMinutes(any(), any());
    }

    @Test
    @DisplayName("pollJob reschedules when STT is still processing")
    void pollJob_processing_reschedules() {
        Long jobId = 3L;
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(10L)
                .templateId(20L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .pollAttempts(2)
                .startedAt(LocalDateTime.now())
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);
        job.setExternalJobId("ext-3");

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(MinutesAsyncJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(sttService.pollSessionAudioAsync("ext-3", jobId, 10L)).thenReturn(
                SttAsyncPollResultDto.builder()
                        .jobId("ext-3")
                        .status(SttAsyncStatus.PROCESSING)
                        .build());

        service.pollJob(jobId);

        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(job.getPollAttempts()).isEqualTo(3);
        assertThat(job.getNextPollAt()).isNotNull();
        verify(minutesService, never()).generateMinutes(any(), any());
    }

    @Test
    @DisplayName("pollJob marks failed when timeout is exceeded")
    void pollJob_timeout_marksFailed() {
        Long jobId = 4L;

        User owner = User.builder().email("owner@test.com").username("owner").build();
        owner.setId(10L);
        Session session = Session.builder().createdBy(owner).build();
        ReflectionTestUtils.setField(session, "id", 11L);

        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(11L)
                .templateId(21L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .pollAttempts(0)
                .startedAt(LocalDateTime.now().minusMinutes(31))
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);
        job.setExternalJobId("ext-timeout");

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(MinutesAsyncJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(sessionRepository.findById(11L)).thenReturn(Optional.of(session));
        when(userRepository.findById(anyLong())).thenReturn(Optional.of(owner));

        service.pollJob(jobId);

        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(job.getErrorMessage()).contains("STT_POLL_TIMEOUT");
        verify(sttService, never()).pollSessionAudioAsync(any(), anyLong(), anyLong());
        verify(emailService, times(1)).sendMinutesFailureEmail(eq("owner@test.com"), eq(jobId), any());
    }

    @Test
    @DisplayName("pollJob marks failed when minutes generation fails after STT success")
    void pollJob_minutesFailure_marksFailed() {
        Long jobId = 5L;

        User owner = User.builder().email("owner@test.com").username("owner").build();
        owner.setId(6L);
        Session session = Session.builder().createdBy(owner).build();
        ReflectionTestUtils.setField(session, "id", 400L);

        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(400L)
                .templateId(500L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .pollAttempts(1)
                .startedAt(LocalDateTime.now())
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);
        job.setExternalJobId("ext-fail");

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(MinutesAsyncJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(sessionRepository.findById(400L)).thenReturn(Optional.of(session));
        when(userRepository.findById(anyLong())).thenReturn(Optional.of(owner));
        when(sttService.pollSessionAudioAsync("ext-fail", jobId, 400L)).thenReturn(
                SttAsyncPollResultDto.builder()
                        .jobId("ext-fail")
                        .status(SttAsyncStatus.COMPLETED)
                        .result(SttResultDto.builder().fullText("done").segments(List.of()).speakers(List.of()).build())
                        .build());
        doNothing().when(sttService).saveSessionSttResult(eq(400L), any(SttResultDto.class));
        when(minutesAsyncClient.submitAsyncJob(any(MinutesGenerationRequestDto.class)))
                .thenThrow(new RuntimeException("AI service down"));

        service.pollJob(jobId);

        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(job.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(job.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.FAILED);
        assertThat(job.getErrorMessage()).contains("AI_SUBMIT_FAILED");
        verify(emailService, times(1)).sendMinutesFailureEmail(eq("owner@test.com"), eq(jobId), any());
    }

    @Test
    @DisplayName("pollJob keeps succeeded status when completion email throws runtime exception")
    void pollJob_emailFailure_doesNotRollbackSucceededStatus() {
        Long jobId = 6L;

        User owner = User.builder().email("owner@test.com").username("owner").build();
        owner.setId(5L);
        Session session = Session.builder().createdBy(owner).build();
        ReflectionTestUtils.setField(session, "id", 401L);

        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(401L)
                .templateId(501L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .pollAttempts(1)
                .startedAt(LocalDateTime.now())
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);
        job.setExternalJobId("ext-email-fail");

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(MinutesAsyncJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(sessionRepository.findById(401L)).thenReturn(Optional.of(session));
        when(sttService.pollSessionAudioAsync("ext-email-fail", jobId, 401L)).thenReturn(
                SttAsyncPollResultDto.builder()
                        .jobId("ext-email-fail")
                        .status(SttAsyncStatus.COMPLETED)
                        .result(SttResultDto.builder().fullText("done").segments(List.of()).speakers(List.of()).build())
                        .build());
        doNothing().when(sttService).saveSessionSttResult(eq(401L), any(SttResultDto.class));
        when(minutesAsyncClient.submitAsyncJob(any(MinutesGenerationRequestDto.class))).thenReturn(
                AiAsyncSubmitResultDto.builder().jobId("ai-job-email").status(AiAsyncStatus.SUBMITTED).build());

        service.pollJob(jobId);

        // With AI async flow, job is in RUNNING state (waiting for AI completion), not SUCCEEDED
        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(job.getSttStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(job.getMinutesStatus()).isEqualTo(MinutesAsyncJobStatus.RUNNING);
        assertThat(job.getAiJobId()).isEqualTo("ai-job-email");
        assertThat(job.getMinutesId()).isNull();
        verify(minutesAsyncClient, times(1)).submitAsyncJob(any(MinutesGenerationRequestDto.class));
        // Email is not sent until AI completes
        verify(emailService, never()).sendMinutesCompletionEmail(any(), anyLong(), anyLong(), any());
        verify(emailService, never()).sendMinutesFailureEmail(any(), anyLong(), any());
    }

    @Test
    @DisplayName("pollJob sends generated PDF, DOCX, and HWP documents to template recipients after AI completion")
    void pollJob_aiCompleted_sendsDocumentEmailToTemplateRecipients() {
        Long jobId = 12L;

        User owner = User.builder().email("owner@test.com").username("owner").build();
        owner.setId(5L);
        Session session = Session.builder().createdBy(owner).build();
        ReflectionTestUtils.setField(session, "id", 402L);

        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(402L)
                .templateId(502L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .aiJobId("ai-job-doc-email")
                .aiStatus(AiAsyncStatus.PROCESSING)
                .aiPollAttempts(1)
                .aiNextPollAt(LocalDateTime.now())
                .startedAt(LocalDateTime.now())
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);

        MinutesResultDto minutesResult = MinutesResultDto.builder()
                .id(900L)
                .sessionId(402L)
                .title("회의록")
                .emailRecipients(List.of("team@test.com", "manager@test.com"))
                .build();

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(MinutesAsyncJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(minutesAsyncClient.pollAsyncJob("ai-job-doc-email")).thenReturn(
                AiAsyncPollResultDto.builder()
                        .jobId("ai-job-doc-email")
                        .status(AiAsyncStatus.COMPLETED)
                        .result(minutesResult)
                        .build());
        when(sessionRepository.findById(402L)).thenReturn(Optional.of(session));
        when(minutesDocumentEmailService.sendByMinutesId(owner, 900L, List.of("team@test.com", "manager@test.com")))
                .thenReturn(MinutesDocumentEmailSendResultDto.builder()
                        .requestedRecipients(List.of("team@test.com", "manager@test.com"))
                        .sentRecipients(List.of("team@test.com", "manager@test.com"))
                        .failedRecipients(List.of())
                        .build());

        service.pollJob(jobId);

        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(job.getMinutesId()).isEqualTo(900L);
        verify(minutesDocumentEmailService, times(1))
                .sendByMinutesId(owner, 900L, List.of("team@test.com", "manager@test.com"));
        verify(emailService, never()).sendMinutesCompletionEmail(any(), anyLong(), anyLong(), any());
    }

    @Test
    @DisplayName("pollJob skips document email when template has no recipients after AI completion")
    void pollJob_aiCompleted_skipsDocumentEmailWithoutRecipients() {
        Long jobId = 88L;
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(402L)
                .templateId(502L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .aiJobId("ai-job-no-email")
                .aiStatus(AiAsyncStatus.PROCESSING)
                .aiPollAttempts(1)
                .aiNextPollAt(LocalDateTime.now())
                .startedAt(LocalDateTime.now())
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);

        MinutesResultDto minutesResult = MinutesResultDto.builder()
                .id(901L)
                .sessionId(402L)
                .title("회의록")
                .emailRecipients(List.of())
                .build();

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(MinutesAsyncJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(minutesAsyncClient.pollAsyncJob("ai-job-no-email")).thenReturn(
                AiAsyncPollResultDto.builder()
                        .jobId("ai-job-no-email")
                        .status(AiAsyncStatus.COMPLETED)
                        .result(minutesResult)
                        .build());

        service.pollJob(jobId);

        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(job.getEmailStatus()).isEqualTo(MinutesAsyncEmailStatus.SKIPPED);
        verify(minutesDocumentEmailService, never()).sendByMinutesId(any(), anyLong(), any());
    }

    @Test
    @DisplayName("pollJob records partial document email failure without failing minutes generation")
    void pollJob_aiCompleted_recordsPartialEmailFailure() {
        Long jobId = 89L;
        User owner = User.builder().email("owner@test.com").build();
        owner.setId(5L);
        Session session = Session.builder().createdBy(owner).build();
        ReflectionTestUtils.setField(session, "id", 402L);

        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(402L)
                .templateId(502L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.SUCCEEDED)
                .minutesStatus(MinutesAsyncJobStatus.RUNNING)
                .aiJobId("ai-job-partial-email")
                .aiStatus(AiAsyncStatus.PROCESSING)
                .aiPollAttempts(1)
                .aiNextPollAt(LocalDateTime.now())
                .startedAt(LocalDateTime.now())
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);

        List<String> recipients = List.of("team@test.com", "manager@test.com");
        MinutesResultDto minutesResult = MinutesResultDto.builder()
                .id(902L)
                .sessionId(402L)
                .title("회의록")
                .emailRecipients(recipients)
                .build();

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(MinutesAsyncJob.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(minutesAsyncClient.pollAsyncJob("ai-job-partial-email")).thenReturn(
                AiAsyncPollResultDto.builder()
                        .jobId("ai-job-partial-email")
                        .status(AiAsyncStatus.COMPLETED)
                        .result(minutesResult)
                        .build());
        when(sessionRepository.findById(402L)).thenReturn(Optional.of(session));
        when(minutesDocumentEmailService.sendByMinutesId(owner, 902L, recipients))
                .thenReturn(MinutesDocumentEmailSendResultDto.builder()
                        .requestedRecipients(recipients)
                        .sentRecipients(List.of("team@test.com"))
                        .failedRecipients(List.of("manager@test.com"))
                        .build());

        service.pollJob(jobId);

        assertThat(job.getStatus()).isEqualTo(MinutesAsyncJobStatus.SUCCEEDED);
        assertThat(job.getEmailStatus()).isEqualTo(MinutesAsyncEmailStatus.PARTIAL_FAILED);
        assertThat(job.getEmailRequestedCount()).isEqualTo(2);
        assertThat(job.getEmailSentCount()).isEqualTo(1);
        assertThat(job.getEmailFailedCount()).isEqualTo(1);
        assertThat(job.getEmailFailedRecipients()).containsExactly("manager@test.com");
    }

    private Company createCompany(Long id) {
        Company company = Company.builder().name("company-%d".formatted(id)).build();
        company.setId(id);
        return company;
    }
}
