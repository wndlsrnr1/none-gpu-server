package meetings.session.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.entity.SessionRecording;
import meetings.session.repository.SessionRecordingRepository;
import meetings.session.repository.SessionRepository;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.StreamFileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessionAudioSourceResolverTest {

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private SessionRecordingRepository sessionRecordingRepository;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private StreamFileStorageService streamFileStorageService;

    @Mock
    private FileLifecycleService fileLifecycleService;

    @InjectMocks
    private SessionAudioSourceResolver sessionAudioSourceResolver;

    @BeforeEach
    void setUp() {
        lenient().when(fileLifecycleService.isAvailable(any(File.class)))
                .thenAnswer(invocation -> FileStatus.AVAILABLE.equals(invocation.<File>getArgument(0).getStatus()));
    }

    @Test
    void resolveAudioFile_fallsBackToReadableStreamWhenUploadedFileIsDeleted() {
        File deletedUploadedFile = audioFile(100L, "sessions/10/audio.webm", FileStatus.DELETED);
        File streamFile = audioFile(101L, "sessions/10/recording-backup/recording-backup.wav", FileStatus.AVAILABLE);
        SessionRecording recording = SessionRecording.builder()
                .file(deletedUploadedFile)
                .streamFile(streamFile)
                .build();

        when(sessionRepository.existsById(10L)).thenReturn(true);
        when(sessionRecordingRepository.findBySessionIdWithSources(10L)).thenReturn(Optional.of(recording));
        when(streamFileStorageService.hasReadableAudio(streamFile)).thenReturn(true);

        File result = sessionAudioSourceResolver.resolveAudioFile(10L, false);

        assertThat(result).isEqualTo(streamFile);
    }

    @Test
    void resolveAudioFile_prefersAvailableUploadedWhenStreamFileIsDeleted() {
        File uploadedFile = audioFile(100L, "sessions/11/audio.webm", FileStatus.AVAILABLE);
        File deletedStreamFile = audioFile(101L, "sessions/11/recording-backup/recording-backup.wav", FileStatus.DELETED);
        SessionRecording recording = SessionRecording.builder()
                .file(uploadedFile)
                .streamFile(deletedStreamFile)
                .build();

        when(sessionRepository.existsById(11L)).thenReturn(true);
        when(sessionRecordingRepository.findBySessionIdWithSources(11L)).thenReturn(Optional.of(recording));

        File result = sessionAudioSourceResolver.resolveAudioFile(11L, true);

        assertThat(result).isEqualTo(uploadedFile);
    }

    @Test
    void resolveAudioFile_throwsNotFoundWhenAllSourcesAreDeleted() {
        File deletedUploadedFile = audioFile(100L, "sessions/12/audio.webm", FileStatus.DELETED);
        File deletedStreamFile = audioFile(101L, "sessions/12/recording-backup/recording-backup.wav", FileStatus.DELETED);
        SessionRecording recording = SessionRecording.builder()
                .file(deletedUploadedFile)
                .streamFile(deletedStreamFile)
                .build();

        when(sessionRepository.existsById(12L)).thenReturn(true);
        when(sessionRecordingRepository.findBySessionIdWithSources(12L)).thenReturn(Optional.of(recording));

        ClientException exception = assertThrows(
                ClientException.class,
                () -> sessionAudioSourceResolver.resolveAudioFile(12L, true)
        );

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Audio file not found for session");
    }

    private File audioFile(Long id, String filePath, FileStatus status) {
        File file = File.builder()
                .filePath(filePath)
                .sizeBytes(100L)
                .extension(filePath.substring(filePath.lastIndexOf('.') + 1))
                .durationSec(10L)
                .status(status)
                .deletedAt(FileStatus.DELETED.equals(status) ? LocalDateTime.of(2026, 2, 18, 3, 0) : null)
                .build();
        file.setId(id);
        return file;
    }
}
