package meetings.wallet.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.entity.Session;
import meetings.session.entity.SessionRecording;
import meetings.session.repository.SessionRecordingRepository;
import meetings.storage.config.StoragePaths;
import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.StreamFileStorageService;
import meetings.wallet.policy.WalletCreditPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Test class for validating business logic of {@link WalletCreditServiceImpl}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the wallet credit service
 * implementation class.
 * It tests the {@link WalletCreditServiceImpl} class which implements the
 * {@link WalletCreditService} interface.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without a real database</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates both success cases and exception cases</li>
 * </ul>
 */
@DisplayName("Wallet Credit Service Implementation Tests")
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { WalletCreditServiceImpl.class })
class WalletCreditServiceImplTest {

    @MockBean
    private WalletService walletService;

    @MockBean
    private WalletCreditPolicy walletCreditPolicy;

    @MockBean
    private SessionRecordingRepository sessionRecordingRepository;

    @MockBean
    private FileLifecycleService fileLifecycleService;

    @MockBean
    private StoragePaths storagePaths;

    @MockBean
    private StreamFileStorageService streamFileStorageService;

    @Autowired
    private WalletCreditService walletCreditService;

    private Long sessionId;
    private Long companyId;
    private SessionRecording sessionRecording;
    private File audioFile;
    private Session session;

    @BeforeEach
    void setUp() {
        sessionId = 100L;
        companyId = 10L;

        session = Mockito.mock(Session.class);

        audioFile = File.builder()
                .filePath("sessions/%d/audio.wav".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("wav")
                .durationSec(600L) // 10 minutes
                .status(FileStatus.AVAILABLE)
                .build();
        audioFile.setId(200L);

        sessionRecording = SessionRecording.builder()
                .session(session)
                .file(audioFile)
                .build();
        sessionRecording.setId(1L);

        when(fileLifecycleService.isAvailable(any(File.class)))
                .thenAnswer(invocation -> FileStatus.AVAILABLE.equals(invocation.<File>getArgument(0).getStatus()));
    }

    @Test
    @DisplayName("deductCreditForSession: Should deduct credit successfully")
    void testDeductCreditForSession_Success() {
        // Given: SessionRecording, File, and durationSec exist
        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.of(sessionRecording));
        when(walletCreditPolicy.calculateCreditToDeduct(600L)).thenReturn(10L);
        doNothing().when(walletService).useCredit(eq(companyId), eq(BigDecimal.valueOf(10L)));

        // When: Deduct credit for session
        walletCreditService.deductCreditForSession(sessionId, companyId);

        // Then: Should call WalletService.useCredit
        verify(sessionRecordingRepository, times(1)).findBySessionIdWithSources(sessionId);
        verify(walletCreditPolicy, times(1)).calculateCreditToDeduct(600L);
        verify(walletService, times(1)).useCredit(eq(companyId), eq(BigDecimal.valueOf(10L)));
    }

    @Test
    @DisplayName("deductCreditForSession: Should throw exception when SessionRecording not found")
    void testDeductCreditForSession_SessionRecordingNotFound() {
        // Given: SessionRecording does not exist
        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.empty());

        // When/Then: Should throw NOT_FOUND exception
        ClientException exception = assertThrows(ClientException.class,
                () -> walletCreditService.deductCreditForSession(sessionId, companyId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Session recording not found");

        verify(sessionRecordingRepository, times(1)).findBySessionIdWithSources(sessionId);
        verify(walletCreditPolicy, never()).calculateCreditToDeduct(any());
        verify(walletService, never()).useCredit(any(), any());
    }

    @Test
    @DisplayName("deductCreditForSession: Should throw exception when File not found")
    void testDeductCreditForSession_FileNotFound() {
        // Given: SessionRecording exists but File is null
        SessionRecording recordingWithoutFile = SessionRecording.builder()
                .session(session)
                .file(null)
                .build();
        recordingWithoutFile.setId(1L);

        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.of(recordingWithoutFile));

        // When/Then: Should throw NOT_FOUND exception
        ClientException exception = assertThrows(ClientException.class,
                () -> walletCreditService.deductCreditForSession(sessionId, companyId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Audio file not found for session");

        verify(sessionRecordingRepository, times(1)).findBySessionIdWithSources(sessionId);
        verify(walletCreditPolicy, never()).calculateCreditToDeduct(any());
        verify(walletService, never()).useCredit(any(), any());
    }

    @Test
    @DisplayName("deductCreditForSession: Should fallback to readable stream file when uploaded file is missing")
    void testDeductCreditForSession_UsesReadableStreamFileFallback() {
        File streamFile = File.builder()
                .filePath("sessions/%d/recording-backup/recording-backup.wav".formatted(sessionId))
                .sizeBytes(4096L)
                .extension("wav")
                .durationSec(480L)
                .status(FileStatus.AVAILABLE)
                .build();
        streamFile.setId(201L);

        SessionRecording recordingWithStreamOnly = SessionRecording.builder()
                .session(session)
                .file(null)
                .streamFile(streamFile)
                .build();
        recordingWithStreamOnly.setId(1L);

        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.of(recordingWithStreamOnly));
        when(streamFileStorageService.hasReadableAudio(streamFile)).thenReturn(true);
        when(walletCreditPolicy.calculateCreditToDeduct(480L)).thenReturn(8L);

        walletCreditService.deductCreditForSession(sessionId, companyId);

        verify(streamFileStorageService, times(1)).hasReadableAudio(streamFile);
        verify(walletCreditPolicy, times(1)).calculateCreditToDeduct(480L);
        verify(walletService, times(1)).useCredit(eq(companyId), eq(BigDecimal.valueOf(8L)));
    }

    @Test
    @DisplayName("deductCreditForSession: Should fallback to readable stream when uploaded file is deleted")
    void testDeductCreditForSession_UsesReadableStreamWhenUploadedFileIsDeleted() {
        File deletedUploadedFile = File.builder()
                .filePath("sessions/%d/audio.wav".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("wav")
                .durationSec(600L)
                .status(FileStatus.DELETED)
                .build();
        deletedUploadedFile.setId(200L);
        File streamFile = File.builder()
                .filePath("sessions/%d/recording-backup/recording-backup.wav".formatted(sessionId))
                .sizeBytes(4096L)
                .extension("wav")
                .durationSec(480L)
                .status(FileStatus.AVAILABLE)
                .build();
        streamFile.setId(201L);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(deletedUploadedFile)
                .streamFile(streamFile)
                .build();
        recording.setId(1L);

        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.of(recording));
        when(streamFileStorageService.hasReadableAudio(streamFile)).thenReturn(true);
        when(walletCreditPolicy.calculateCreditToDeduct(480L)).thenReturn(8L);

        walletCreditService.deductCreditForSession(sessionId, companyId);

        verify(walletCreditPolicy, times(1)).calculateCreditToDeduct(480L);
        verify(walletService, times(1)).useCredit(eq(companyId), eq(BigDecimal.valueOf(8L)));
    }

    @Test
    @DisplayName("deductCreditForSession: Should throw not-found when all sources are deleted")
    void testDeductCreditForSession_AllSourcesDeletedFails() {
        File deletedUploadedFile = File.builder()
                .filePath("sessions/%d/audio.wav".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("wav")
                .durationSec(600L)
                .status(FileStatus.DELETED)
                .build();
        deletedUploadedFile.setId(200L);
        File deletedStreamFile = File.builder()
                .filePath("sessions/%d/recording-backup/recording-backup.wav".formatted(sessionId))
                .sizeBytes(4096L)
                .extension("wav")
                .durationSec(480L)
                .status(FileStatus.DELETED)
                .build();
        deletedStreamFile.setId(201L);
        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(deletedUploadedFile)
                .streamFile(deletedStreamFile)
                .build();
        recording.setId(1L);

        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.of(recording));

        ClientException exception = assertThrows(
                ClientException.class,
                () -> walletCreditService.deductCreditForSession(sessionId, companyId)
        );

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        verify(walletCreditPolicy, never()).calculateCreditToDeduct(any());
        verify(walletService, never()).useCredit(any(), any());
    }

    @Test
    @DisplayName("deductCreditForSession: Should keep not-found when stream file is unreadable")
    void testDeductCreditForSession_UnreadableStreamFileStillFails() {
        File streamFile = File.builder()
                .filePath("sessions/%d/recording-backup/recording-backup.wav".formatted(sessionId))
                .sizeBytes(4096L)
                .extension("wav")
                .durationSec(480L)
                .status(FileStatus.AVAILABLE)
                .build();
        streamFile.setId(201L);

        SessionRecording recordingWithUnreadableStream = SessionRecording.builder()
                .session(session)
                .file(null)
                .streamFile(streamFile)
                .build();
        recordingWithUnreadableStream.setId(1L);

        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.of(recordingWithUnreadableStream));
        when(streamFileStorageService.hasReadableAudio(streamFile)).thenReturn(false);

        ClientException exception = assertThrows(ClientException.class,
                () -> walletCreditService.deductCreditForSession(sessionId, companyId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Audio file not found for session");

        verify(streamFileStorageService, times(1)).hasReadableAudio(streamFile);
        verify(walletCreditPolicy, never()).calculateCreditToDeduct(any());
        verify(walletService, never()).useCredit(any(), any());
    }

    @Test
    @DisplayName("deductCreditForSession: Should skip deduction when durationSec is null")
    void testDeductCreditForSession_NullDurationSec() {
        // Given: File exists but durationSec is null
        File fileWithoutDuration = File.builder()
                .filePath("sessions/%d/audio.wav".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("wav")
                .durationSec(null)
                .status(FileStatus.AVAILABLE)
                .build();
        fileWithoutDuration.setId(200L);

        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(fileWithoutDuration)
                .build();
        recording.setId(1L);

        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.of(recording));

        // When: Deduct credit for session
        walletCreditService.deductCreditForSession(sessionId, companyId);

        // Then: Should skip deduction (early return)
        verify(sessionRecordingRepository, times(1)).findBySessionIdWithSources(sessionId);
        verify(walletCreditPolicy, never()).calculateCreditToDeduct(any());
        verify(walletService, never()).useCredit(any(), any());
    }

    @Test
    @DisplayName("deductCreditForSession: Should skip deduction when durationSec is zero")
    void testDeductCreditForSession_ZeroDurationSec() {
        // Given: File exists but durationSec is 0
        File fileWithZeroDuration = File.builder()
                .filePath("sessions/%d/audio.wav".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("wav")
                .durationSec(0L)
                .status(FileStatus.AVAILABLE)
                .build();
        fileWithZeroDuration.setId(200L);

        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(fileWithZeroDuration)
                .build();
        recording.setId(1L);

        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.of(recording));

        // When: Deduct credit for session
        walletCreditService.deductCreditForSession(sessionId, companyId);

        // Then: Should skip deduction (early return)
        verify(sessionRecordingRepository, times(1)).findBySessionIdWithSources(sessionId);
        verify(walletCreditPolicy, never()).calculateCreditToDeduct(any());
        verify(walletService, never()).useCredit(any(), any());
    }

    @Test
    @DisplayName("deductCreditForSession: Should skip deduction when creditToDeduct is zero")
    void testDeductCreditForSession_ZeroCreditToDeduct() {
        // Given: File exists but calculated credit to deduct is 0
        File fileWithShortDuration = File.builder()
                .filePath("sessions/%d/audio.wav".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("wav")
                .durationSec(50L) // Less than 1 minute
                .status(FileStatus.AVAILABLE)
                .build();
        fileWithShortDuration.setId(200L);

        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(fileWithShortDuration)
                .build();
        recording.setId(1L);

        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.of(recording));
        when(walletCreditPolicy.calculateCreditToDeduct(50L)).thenReturn(0L);

        // When: Deduct credit for session
        walletCreditService.deductCreditForSession(sessionId, companyId);

        // Then: Should skip deduction (early return)
        verify(sessionRecordingRepository, times(1)).findBySessionIdWithSources(sessionId);
        verify(walletCreditPolicy, times(1)).calculateCreditToDeduct(50L);
        verify(walletService, never()).useCredit(any(), any());
    }

    @Test
    @DisplayName("deductCreditForSession: Should re-throw ClientException when WalletService.useCredit fails")
    void testDeductCreditForSession_WalletServiceClientException() {
        // Given: WalletService.useCredit throws ClientException (e.g., insufficient balance)
        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.of(sessionRecording));
        when(walletCreditPolicy.calculateCreditToDeduct(600L)).thenReturn(10L);
        doThrow(new ClientException(ErrorCode.INSUFFICIENT_BALANCE, "Insufficient credit balance"))
                .when(walletService).useCredit(eq(companyId), eq(BigDecimal.valueOf(10L)));

        // When/Then: Should re-throw ClientException
        ClientException exception = assertThrows(ClientException.class,
                () -> walletCreditService.deductCreditForSession(sessionId, companyId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(exception.getMessage()).contains("Insufficient credit balance");

        verify(sessionRecordingRepository, times(1)).findBySessionIdWithSources(sessionId);
        verify(walletCreditPolicy, times(1)).calculateCreditToDeduct(600L);
        verify(walletService, times(1)).useCredit(eq(companyId), eq(BigDecimal.valueOf(10L)));
    }

    @Test
    @DisplayName("deductCreditForSession: Should not throw exception for unexpected errors")
    void testDeductCreditForSession_UnexpectedException() {
        // Given: WalletService.useCredit throws unexpected exception
        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.of(sessionRecording));
        when(walletCreditPolicy.calculateCreditToDeduct(600L)).thenReturn(10L);
        doThrow(new RuntimeException("Unexpected database error"))
                .when(walletService).useCredit(eq(companyId), eq(BigDecimal.valueOf(10L)));

        // When: Deduct credit for session
        walletCreditService.deductCreditForSession(sessionId, companyId);

        // Then: Should not throw exception (only logs error)
        // Method should complete without throwing
        verify(sessionRecordingRepository, times(1)).findBySessionIdWithSources(sessionId);
        verify(walletCreditPolicy, times(1)).calculateCreditToDeduct(600L);
        verify(walletService, times(1)).useCredit(eq(companyId), eq(BigDecimal.valueOf(10L)));
    }

    @Test
    @DisplayName("deductCreditForSession: Should handle 1 minute 50 seconds correctly (1 minute deduction)")
    void testDeductCreditForSession_OneMinuteFiftySeconds() {
        // Given: File with 110 seconds (1 minute 50 seconds)
        File fileWith110Seconds = File.builder()
                .filePath("sessions/%d/audio.wav".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("wav")
                .durationSec(110L) // 1 minute 50 seconds
                .status(FileStatus.AVAILABLE)
                .build();
        fileWith110Seconds.setId(200L);

        SessionRecording recording = SessionRecording.builder()
                .session(session)
                .file(fileWith110Seconds)
                .build();
        recording.setId(1L);

        when(sessionRecordingRepository.findBySessionIdWithSources(sessionId))
                .thenReturn(Optional.of(recording));
        when(walletCreditPolicy.calculateCreditToDeduct(110L)).thenReturn(1L);
        doNothing().when(walletService).useCredit(eq(companyId), eq(BigDecimal.valueOf(1L)));

        // When: Deduct credit for session
        walletCreditService.deductCreditForSession(sessionId, companyId);

        // Then: Should deduct 1 minute (floor rounding)
        verify(sessionRecordingRepository, times(1)).findBySessionIdWithSources(sessionId);
        verify(walletCreditPolicy, times(1)).calculateCreditToDeduct(110L);
        verify(walletService, times(1)).useCredit(eq(companyId), eq(BigDecimal.valueOf(1L)));
    }
}
