package meetings.session.service;

import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.repository.UserRepository;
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
import meetings.storage.service.StreamFileStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecordingBackupServiceTest {

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private SessionRecordingRepository sessionRecordingRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MembershipRepository membershipRepository;

    @Mock
    private SessionValidator sessionValidator;

    @Mock
    private StreamFileStorageService streamFileStorageService;

    @InjectMocks
    private RecordingBackupService recordingBackupService;

    @Test
    void startRecording_rejectsDeletedStreamFileWithoutResurrection() {
        Session session = session(10L);
        File deletedStreamFile = deletedStreamFile();
        SessionRecording recording = recording(session, deletedStreamFile);
        ClientException expectedException = new ClientException(
                ErrorCode.NOT_FOUND,
                "Recording backup file is no longer available.");

        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(sessionRecordingRepository.findBySessionId(10L)).thenReturn(Optional.of(recording));
        when(streamFileStorageService.prepareStreamFile(10L, deletedStreamFile)).thenThrow(expectedException);

        ClientException exception = assertThrows(
                ClientException.class,
                () -> recordingBackupService.startRecording(1L, 10L, false));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(deletedStreamFile.getStatus()).isEqualTo(FileStatus.DELETED);
        assertThat(session.getStatus()).isEqualTo(SessionStatus.STOPPED);
        verify(sessionRepository, never()).save(any());
        verify(sessionRecordingRepository, never()).save(any());
    }

    @Test
    void appendChunk_rejectsDeletedStreamFileWithoutResurrection() {
        Session session = session(11L);
        File deletedStreamFile = deletedStreamFile();
        SessionRecording recording = recording(session, deletedStreamFile);
        ClientException expectedException = new ClientException(
                ErrorCode.NOT_FOUND,
                "Recording backup file is no longer available.");

        when(sessionRepository.findById(11L)).thenReturn(Optional.of(session));
        when(sessionRecordingRepository.findBySessionId(11L)).thenReturn(Optional.of(recording));
        when(streamFileStorageService.appendPcmChunk(eq(11L), eq(deletedStreamFile), eq(1L), any(byte[].class)))
                .thenThrow(expectedException);

        ClientException exception = assertThrows(
                ClientException.class,
                () -> recordingBackupService.appendChunk(11L, 1L, new byte[] { 1, 2 }));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(deletedStreamFile.getStatus()).isEqualTo(FileStatus.DELETED);
        assertThat(session.getStatus()).isEqualTo(SessionStatus.STOPPED);
        verify(sessionRepository, never()).save(any());
        verify(sessionRecordingRepository, never()).save(any());
    }

    @Test
    void finalizeRecording_rejectsDeletedStreamFileWithoutResurrection() {
        Session session = session(12L);
        File deletedStreamFile = deletedStreamFile();
        SessionRecording recording = recording(session, deletedStreamFile);
        ClientException expectedException = new ClientException(
                ErrorCode.NOT_FOUND,
                "Recording backup file is no longer available.");

        when(sessionRepository.findById(12L)).thenReturn(Optional.of(session));
        when(sessionRecordingRepository.findBySessionIdWithSources(12L)).thenReturn(Optional.of(recording));
        when(streamFileStorageService.finalizeFile(deletedStreamFile)).thenThrow(expectedException);

        ClientException exception = assertThrows(
                ClientException.class,
                () -> recordingBackupService.finalizeRecording(12L, 1L));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(deletedStreamFile.getStatus()).isEqualTo(FileStatus.DELETED);
        assertThat(session.getStatus()).isEqualTo(SessionStatus.STOPPED);
        verify(sessionRepository, never()).save(any());
        verify(sessionRecordingRepository, never()).save(any());
    }

    private Session session(Long sessionId) {
        Session session = Session.builder()
                .status(SessionStatus.STOPPED)
                .build();
        session.setId(sessionId);
        return session;
    }

    private SessionRecording recording(Session session, File streamFile) {
        return SessionRecording.builder()
                .session(session)
                .streamFile(streamFile)
                .streamChunkCount(0L)
                .build();
    }

    private File deletedStreamFile() {
        File file = File.builder()
                .filePath("sessions/10/recording-backup/recording-backup.wav")
                .sizeBytes(44L)
                .extension("wav")
                .status(FileStatus.DELETED)
                .build();
        file.setId(100L);
        return file;
    }
}
