package meetings.session.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.MinutesAsyncJob;
import meetings.minutes.entity.MinutesAsyncJobStatus;
import meetings.minutes.repository.MinutesAsyncJobRepository;
import meetings.minutes.repository.MinutesRepository;
import meetings.accounts.service.MembershipQueryService;
import meetings.session.entity.Session;
import meetings.session.entity.SessionRecording;
import meetings.session.entity.SessionStatus;
import meetings.session.repository.SessionRecordingRepository;
import meetings.session.repository.SessionRepository;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.StreamFileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessionRecoveryQueryServiceTest {

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private SessionRecordingRepository sessionRecordingRepository;

    @Mock
    private MinutesRepository minutesRepository;

    @Mock
    private MinutesAsyncJobRepository minutesAsyncJobRepository;

    @Mock
    private StreamFileStorageService streamFileStorageService;

    @Mock
    private MembershipQueryService membershipQueryService;

    @Mock
    private FileLifecycleService fileLifecycleService;

    @InjectMocks
    private SessionRecoveryQueryService sessionRecoveryQueryService;

    @BeforeEach
    void setUp() {
        lenient().when(fileLifecycleService.isAvailable(any(File.class)))
                .thenAnswer(invocation -> FileStatus.AVAILABLE.equals(invocation.<File>getArgument(0).getStatus()));
    }

    @Test
    @DisplayName("minutes가 이미 있는 세션은 recovery 목록에서 제외한다")
    void getRecoverySessions_hidesSessionWhenMinutesExist() {
        Session session = createSession(10L, 1L, SessionStatus.FAILED);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(File.builder().filePath("sessions/10/audio.webm").sizeBytes(10L).extension("webm").build())
                .build();

        when(membershipQueryService.getCompanyIdFromUser(1L)).thenReturn(100L);
        when(sessionRepository.findByCompanyIdOrderByCreatedAtDescIdDesc(100L)).thenReturn(List.of(session));
        when(sessionRecordingRepository.findBySessionIdWithSources(10L)).thenReturn(Optional.of(recording));
        when(minutesRepository.findTopBySessionIdOrderByUpdatedAtDescIdDesc(10L))
                .thenReturn(Optional.of(Minutes.builder().build()));

        List<SessionRecoveryItemDto> result = sessionRecoveryQueryService.getRecoverySessions(1L);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("uploaded file만 있고 latest job이 없으면 RECOVERABLE로 계산한다")
    void getRecoverySessions_marksUploadedOnlySessionRecoverable() {
        Session session = createSession(11L, 1L, SessionStatus.FAILED);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .recordingStartedAt(LocalDateTime.of(2026, 3, 31, 10, 0))
                .durationSec(120L)
                .file(File.builder().filePath("sessions/11/audio.webm").sizeBytes(10L).extension("webm").build())
                .build();

        when(membershipQueryService.getCompanyIdFromUser(1L)).thenReturn(100L);
        when(sessionRepository.findByCompanyIdOrderByCreatedAtDescIdDesc(100L)).thenReturn(List.of(session));
        when(sessionRecordingRepository.findBySessionIdWithSources(11L)).thenReturn(Optional.of(recording));
        when(minutesRepository.findTopBySessionIdOrderByUpdatedAtDescIdDesc(11L)).thenReturn(Optional.empty());
        when(minutesAsyncJobRepository.findTopBySessionIdOrderByCreatedAtDescIdDesc(11L)).thenReturn(Optional.empty());

        List<SessionRecoveryItemDto> result = sessionRecoveryQueryService.getRecoverySessions(1L);

        assertThat(result).hasSize(1);
        SessionRecoveryItemDto item = result.get(0);
        assertThat(item.getSessionId()).isEqualTo(11L);
        assertThat(item.getRecoveryState()).isEqualTo(SessionRecoveryState.RECOVERABLE);
        assertThat(item.getLatestAsyncJobStatus()).isEqualTo("NONE");
        assertThat(item.isCanResume()).isTrue();
        assertThat(item.isCanConvert()).isTrue();
        assertThat(item.isHasUploadedFile()).isTrue();
        assertThat(item.isHasStreamSource()).isFalse();
    }

    @Test
    @DisplayName("latest async job이 RUNNING이면 IN_PROGRESS로 계산한다")
    void getRecoverySessions_marksRunningAsyncJobInProgress() {
        Session session = createSession(12L, 1L, SessionStatus.PROCESSING);
        File streamFile = File.builder()
                .filePath("sessions/12/recording-backup/recording-backup.wav")
                .sizeBytes(10L)
                .extension("wav")
                .build();
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .streamFile(streamFile)
                .build();
        MinutesAsyncJob job = MinutesAsyncJob.builder()
                .sessionId(12L)
                .templateId(1L)
                .meetingDateTime(LocalDateTime.now())
                .status(MinutesAsyncJobStatus.RUNNING)
                .sttStatus(MinutesAsyncJobStatus.RUNNING)
                .minutesStatus(MinutesAsyncJobStatus.PENDING)
                .build();

        when(membershipQueryService.getCompanyIdFromUser(1L)).thenReturn(100L);
        when(sessionRepository.findByCompanyIdOrderByCreatedAtDescIdDesc(100L)).thenReturn(List.of(session));
        when(sessionRecordingRepository.findBySessionIdWithSources(12L)).thenReturn(Optional.of(recording));
        when(streamFileStorageService.hasReadableAudio(streamFile)).thenReturn(true);
        when(minutesRepository.findTopBySessionIdOrderByUpdatedAtDescIdDesc(12L)).thenReturn(Optional.empty());
        when(minutesAsyncJobRepository.findTopBySessionIdOrderByCreatedAtDescIdDesc(12L)).thenReturn(Optional.of(job));

        List<SessionRecoveryItemDto> result = sessionRecoveryQueryService.getRecoverySessions(1L);

        assertThat(result).hasSize(1);
        SessionRecoveryItemDto item = result.get(0);
        assertThat(item.getRecoveryState()).isEqualTo(SessionRecoveryState.IN_PROGRESS);
        assertThat(item.isCanResume()).isFalse();
        assertThat(item.isCanConvert()).isFalse();
        assertThat(item.getLatestAsyncJobStatus()).isEqualTo("RUNNING");
    }

    @Test
    @DisplayName("stream file 메타만 있고 실제 읽을 수 없는 source면 recovery 목록에서 제외한다")
    void getRecoverySessions_hidesUnreadableStreamSource() {
        Session session = createSession(13L, 1L, SessionStatus.FAILED);
        File streamFile = File.builder()
                .filePath("sessions/13/recording-backup/recording-backup.wav")
                .sizeBytes(44L)
                .extension("wav")
                .build();
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .streamFile(streamFile)
                .build();

        when(membershipQueryService.getCompanyIdFromUser(1L)).thenReturn(100L);
        when(sessionRepository.findByCompanyIdOrderByCreatedAtDescIdDesc(100L)).thenReturn(List.of(session));
        when(sessionRecordingRepository.findBySessionIdWithSources(13L)).thenReturn(Optional.of(recording));
        when(streamFileStorageService.hasReadableAudio(streamFile)).thenReturn(false);
        when(minutesRepository.findTopBySessionIdOrderByUpdatedAtDescIdDesc(13L)).thenReturn(Optional.empty());

        List<SessionRecoveryItemDto> result = sessionRecoveryQueryService.getRecoverySessions(1L);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("삭제된 uploaded file만 있으면 recovery 목록에서 제외한다")
    void getRecoverySessions_hidesDeletedUploadedFileSource() {
        Session session = createSession(14L, 1L, SessionStatus.FAILED);
        File deletedUploadedFile = File.builder()
                .filePath("sessions/14/audio.webm")
                .sizeBytes(10L)
                .extension("webm")
                .status(FileStatus.DELETED)
                .deletedAt(LocalDateTime.of(2026, 2, 18, 3, 0))
                .build();
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(deletedUploadedFile)
                .build();

        when(membershipQueryService.getCompanyIdFromUser(1L)).thenReturn(100L);
        when(sessionRepository.findByCompanyIdOrderByCreatedAtDescIdDesc(100L)).thenReturn(List.of(session));
        when(sessionRecordingRepository.findBySessionIdWithSources(14L)).thenReturn(Optional.of(recording));
        when(minutesRepository.findTopBySessionIdOrderByUpdatedAtDescIdDesc(14L)).thenReturn(Optional.empty());

        List<SessionRecoveryItemDto> result = sessionRecoveryQueryService.getRecoverySessions(1L);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("삭제된 stream file은 물리적으로 읽혀도 recovery 목록에서 제외한다")
    void getRecoverySessions_hidesDeletedReadableStreamSource() {
        Session session = createSession(15L, 1L, SessionStatus.FAILED);
        File deletedStreamFile = File.builder()
                .filePath("sessions/15/recording-backup/recording-backup.wav")
                .sizeBytes(44L)
                .extension("wav")
                .status(FileStatus.DELETED)
                .deletedAt(LocalDateTime.of(2026, 2, 18, 3, 0))
                .build();
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .streamFile(deletedStreamFile)
                .build();

        when(membershipQueryService.getCompanyIdFromUser(1L)).thenReturn(100L);
        when(sessionRepository.findByCompanyIdOrderByCreatedAtDescIdDesc(100L)).thenReturn(List.of(session));
        when(sessionRecordingRepository.findBySessionIdWithSources(15L)).thenReturn(Optional.of(recording));
        when(minutesRepository.findTopBySessionIdOrderByUpdatedAtDescIdDesc(15L)).thenReturn(Optional.empty());

        List<SessionRecoveryItemDto> result = sessionRecoveryQueryService.getRecoverySessions(1L);

        assertThat(result).isEmpty();
    }

    private Session createSession(Long sessionId, Long userId, SessionStatus status) {
        Company company = Company.builder().name("core").build();
        company.setId(100L);
        User user = User.builder().email("user@example.com").username("user").build();
        user.setId(userId);

        Session session = Session.builder()
                .company(company)
                .createdBy(user)
                .status(status)
                .build();
        session.setId(sessionId);
        return session;
    }
}
