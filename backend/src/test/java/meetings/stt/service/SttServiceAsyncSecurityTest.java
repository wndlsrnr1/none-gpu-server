package meetings.stt.service;

import meetings.accounts.service.MembershipQueryService;
import meetings.session.repository.SessionRepository;
import meetings.session.service.SessionAudioSourceResolver;
import meetings.session.validator.SessionValidator;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.service.FileStorageService;
import meetings.stt.client.SttAsyncClient;
import meetings.stt.client.SttClient;
import meetings.stt.externalgrant.ExternalSttGrantIssueDto;
import meetings.stt.externalgrant.ExternalSttGrantService;
import meetings.stt.repository.SessionSttRepository;
import meetings.stt.repository.SttSegmentRepository;
import meetings.stt.repository.SttSpeakerRepository;
import meetings.stt.service.model.SttAsyncPollResultDto;
import meetings.stt.service.model.SttAsyncStatus;
import meetings.stt.service.model.SttAsyncSubmitRequestDto;
import meetings.stt.service.model.SttAsyncSubmitResultDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SttServiceAsyncSecurityTest {

    private static final Long SESSION_ID = 100L;
    private static final Long USER_ID = 1L;
    private static final Long COMPANY_ID = 10L;

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private SessionSttRepository sessionSttRepository;

    @Mock
    private SttSegmentRepository sttSegmentRepository;

    @Mock
    private SttSpeakerRepository sttSpeakerRepository;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private SessionAudioSourceResolver sessionAudioSourceResolver;

    @Mock
    private SttClient sttClient;

    @Mock
    private SttAsyncClient sttAsyncClient;

    @Mock
    private SessionValidator sessionValidator;

    @Mock
    private MembershipQueryService membershipQueryService;

    @Mock
    private ExternalSttGrantService externalSttGrantService;

    private SttService sttService;

    @BeforeEach
    void setUp() {
        sttService = new SttServiceImpl(
                sessionRepository,
                sessionSttRepository,
                sttSegmentRepository,
                sttSpeakerRepository,
                fileStorageService,
                sessionAudioSourceResolver,
                sttClient,
                sttAsyncClient,
                sessionValidator,
                membershipQueryService,
                externalSttGrantService);
    }

    @Test
    void submitSessionAudioAsync_WithBackendJobIssuesAsyncGrantAndSendsBearerToken() {
        Long minutesAsyncJobId = 777L;
        Resource audioResource = new ByteArrayResource("audio".getBytes());
        File audioFile = File.builder()
                .filePath("sessions/100/audio.webm")
                .sizeBytes(5L)
                .extension("webm")
                .status(FileStatus.AVAILABLE)
                .build();
        audioFile.setId(200L);

        ExternalSttGrantIssueDto grant = ExternalSttGrantIssueDto.builder()
                .externalSttToken("async-grant-token")
                .build();
        SttAsyncSubmitResultDto submitResult = SttAsyncSubmitResultDto.builder()
                .jobId("external-job-1")
                .status(SttAsyncStatus.PENDING)
                .build();

        when(sessionRepository.existsById(SESSION_ID)).thenReturn(true);
        when(membershipQueryService.getCompanyIdFromUser(USER_ID)).thenReturn(COMPANY_ID);
        when(sessionRepository.existsByIdAndCompany_Id(SESSION_ID, COMPANY_ID)).thenReturn(true);
        when(sessionAudioSourceResolver.resolveAudioFile(SESSION_ID, false)).thenReturn(audioFile);
        when(fileStorageService.getFileContent(200L)).thenReturn(audioResource);
        when(externalSttGrantService.issueAsyncGrant(minutesAsyncJobId, SESSION_ID)).thenReturn(grant);
        when(sttAsyncClient.submitAsyncJob(
                any(Resource.class),
                any(SttAsyncSubmitRequestDto.class),
                eq("async-grant-token")))
                .thenReturn(submitResult);

        SttAsyncSubmitResultDto result = sttService.submitSessionAudioAsync(
                SESSION_ID,
                USER_ID,
                false,
                minutesAsyncJobId);

        assertThat(result.getJobId()).isEqualTo("external-job-1");
        verify(externalSttGrantService).issueAsyncGrant(minutesAsyncJobId, SESSION_ID);
        verify(sttAsyncClient).submitAsyncJob(
                any(Resource.class),
                any(SttAsyncSubmitRequestDto.class),
                eq("async-grant-token"));
    }

    @Test
    void pollSessionAudioAsync_WithBackendJobIssuesFreshAsyncGrantAndSendsBearerToken() {
        Long minutesAsyncJobId = 778L;
        ExternalSttGrantIssueDto grant = ExternalSttGrantIssueDto.builder()
                .externalSttToken("poll-grant-token")
                .build();
        SttAsyncPollResultDto pollResult = SttAsyncPollResultDto.builder()
                .jobId("external-job-2")
                .status(SttAsyncStatus.PROCESSING)
                .build();

        when(externalSttGrantService.issueAsyncGrant(minutesAsyncJobId, SESSION_ID)).thenReturn(grant);
        when(sttAsyncClient.pollAsyncJob("external-job-2", "poll-grant-token")).thenReturn(pollResult);

        SttAsyncPollResultDto result = sttService.pollSessionAudioAsync(
                "external-job-2",
                minutesAsyncJobId,
                SESSION_ID);

        assertThat(result.getJobId()).isEqualTo("external-job-2");
        verify(externalSttGrantService).issueAsyncGrant(minutesAsyncJobId, SESSION_ID);
        verify(sttAsyncClient).pollAsyncJob("external-job-2", "poll-grant-token");
    }
}
