package meetings.session.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.entity.Session;
import meetings.session.entity.SessionRecording;
import meetings.session.entity.SessionStatus;
import meetings.session.repository.SessionRecordingRepository;
import meetings.session.repository.SessionRepository;
import meetings.session.validator.SessionValidator;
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
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecoveryPrepareServiceTest {

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private SessionRecordingRepository sessionRecordingRepository;

    @Mock
    private SessionValidator sessionValidator;

    @Mock
    private StreamFileStorageService streamFileStorageService;

    @Mock
    private SessionAudioSourceResolver sessionAudioSourceResolver;

    @Mock
    private FileLifecycleService fileLifecycleService;

    @InjectMocks
    private RecoveryPrepareService recoveryPrepareService;

    @BeforeEach
    void setUp() {
        lenient().when(fileLifecycleService.isAvailable(any(File.class)))
                .thenAnswer(invocation -> FileStatus.AVAILABLE.equals(invocation.<File>getArgument(0).getStatus()));
    }

    @Test
    @DisplayName("stream source가 이미 있으면 기존 source를 재사용한다")
    void prepareRecoverySource_reusesExistingStreamSource() {
        Session session = createSession(30L, 1L);
        File streamFile = File.builder()
                .filePath("sessions/30/recording-backup/recording-backup.wav")
                .sizeBytes(100L)
                .extension("wav")
                .build();
        streamFile.setId(300L);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .streamFile(streamFile)
                .streamPreparedAt(LocalDateTime.now())
                .build();

        when(sessionRepository.findById(30L)).thenReturn(Optional.of(session));
        when(sessionRecordingRepository.findBySessionIdWithSources(30L)).thenReturn(Optional.of(recording));
        when(streamFileStorageService.hasReadableAudio(streamFile)).thenReturn(true);

        RecoveryPrepareResultDto result = recoveryPrepareService.prepareRecoverySource(30L, 1L);

        assertThat(result.getSessionId()).isEqualTo(30L);
        assertThat(result.getPreparedRecoveryFileId()).isEqualTo(300L);
        assertThat(result.getSourceType()).isEqualTo(RecoverySourceType.STREAM);
        verify(streamFileStorageService, never()).transcodeToWav(any(), any());
    }

    @Test
    @DisplayName("uploaded-only 세션이면 업로드 파일을 wav source로 변환한다")
    void prepareRecoverySource_copiesUploadedFileToStreamSource() throws Exception {
        Session session = createSession(31L, 1L);
        File uploadedFile = File.builder()
                .filePath("sessions/31/audio.webm")
                .sizeBytes(4L)
                .extension("webm")
                .build();
        uploadedFile.setId(310L);
        File streamFile = File.builder()
                .filePath("sessions/31/recording-backup/recording-backup.wav")
                .sizeBytes(4L)
                .extension("wav")
                .build();
        streamFile.setId(311L);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(uploadedFile)
                .build();

        when(sessionRepository.findById(31L)).thenReturn(Optional.of(session));
        when(sessionRecordingRepository.findBySessionIdWithSources(31L)).thenReturn(Optional.of(recording));
        when(sessionAudioSourceResolver.getFileContent(uploadedFile)).thenReturn(new ByteArrayResource("copy".getBytes()));
        when(streamFileStorageService.transcodeToWav(eq(31L), any(Resource.class))).thenReturn(streamFile);
        when(sessionRecordingRepository.save(recording)).thenAnswer(invocation -> invocation.getArgument(0));

        RecoveryPrepareResultDto result = recoveryPrepareService.prepareRecoverySource(31L, 1L);

        assertThat(result.getPreparedRecoveryFileId()).isEqualTo(311L);
        assertThat(result.getSourceType()).isEqualTo(RecoverySourceType.UPLOADED_COPIED);
        assertThat(recording.getStreamFile()).isEqualTo(streamFile);
        assertThat(recording.getStreamPreparedAt()).isNotNull();
        assertThat(recording.getStreamCompletedAt()).isNotNull();
        verify(streamFileStorageService).transcodeToWav(eq(31L), any(Resource.class));
    }

    @Test
    @DisplayName("삭제된 stream source는 재사용하지 않고 사용 가능한 uploaded file을 복사한다")
    void prepareRecoverySource_copiesUploadedFileWhenStreamSourceIsDeleted() {
        Session session = createSession(32L, 1L);
        File deletedStreamFile = File.builder()
                .filePath("sessions/32/recording-backup/recording-backup.wav")
                .sizeBytes(100L)
                .extension("wav")
                .status(FileStatus.DELETED)
                .deletedAt(LocalDateTime.of(2026, 2, 18, 3, 0))
                .build();
        deletedStreamFile.setId(320L);
        File uploadedFile = File.builder()
                .filePath("sessions/32/audio.webm")
                .sizeBytes(4L)
                .extension("webm")
                .status(FileStatus.AVAILABLE)
                .build();
        uploadedFile.setId(321L);
        File preparedStreamFile = File.builder()
                .filePath("sessions/32/recording-backup/new.wav")
                .sizeBytes(4L)
                .extension("wav")
                .status(FileStatus.AVAILABLE)
                .build();
        preparedStreamFile.setId(322L);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(uploadedFile)
                .streamFile(deletedStreamFile)
                .build();

        when(sessionRepository.findById(32L)).thenReturn(Optional.of(session));
        when(sessionRecordingRepository.findBySessionIdWithSources(32L)).thenReturn(Optional.of(recording));
        when(sessionAudioSourceResolver.getFileContent(uploadedFile)).thenReturn(new ByteArrayResource("copy".getBytes()));
        when(streamFileStorageService.transcodeToWav(eq(32L), any(Resource.class))).thenReturn(preparedStreamFile);
        when(sessionRecordingRepository.save(recording)).thenAnswer(invocation -> invocation.getArgument(0));

        RecoveryPrepareResultDto result = recoveryPrepareService.prepareRecoverySource(32L, 1L);

        assertThat(result.getPreparedRecoveryFileId()).isEqualTo(322L);
        assertThat(result.getSourceType()).isEqualTo(RecoverySourceType.UPLOADED_COPIED);
        verify(streamFileStorageService, never()).hasReadableAudio(deletedStreamFile);
    }

    @Test
    @DisplayName("삭제된 stream source만 있으면 NOT_FOUND 예외를 던진다")
    void prepareRecoverySource_throwsNotFoundWhenOnlyDeletedStreamSourceExists() {
        Session session = createSession(33L, 1L);
        File deletedStreamFile = File.builder()
                .filePath("sessions/33/recording-backup/recording-backup.wav")
                .sizeBytes(100L)
                .extension("wav")
                .status(FileStatus.DELETED)
                .deletedAt(LocalDateTime.of(2026, 2, 18, 3, 0))
                .build();
        deletedStreamFile.setId(330L);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .streamFile(deletedStreamFile)
                .build();

        when(sessionRepository.findById(33L)).thenReturn(Optional.of(session));
        when(sessionRecordingRepository.findBySessionIdWithSources(33L)).thenReturn(Optional.of(recording));

        ClientException exception = assertThrows(
                ClientException.class,
                () -> recoveryPrepareService.prepareRecoverySource(33L, 1L)
        );

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Recovery source not found");
    }

    private Session createSession(Long sessionId, Long userId) {
        Company company = Company.builder().name("core").build();
        company.setId(100L);
        User user = User.builder().email("user@example.com").username("user").build();
        user.setId(userId);

        Session session = Session.builder()
                .company(company)
                .createdBy(user)
                .status(SessionStatus.FAILED)
                .build();
        session.setId(sessionId);
        return session;
    }
}
