package meetings.wallet.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.entity.SessionRecording;
import meetings.session.repository.SessionRecordingRepository;
import meetings.storage.config.StoragePaths;
import meetings.storage.entity.File;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.StreamFileStorageService;
import meetings.storage.util.AudioMetadataExtractor;
import meetings.wallet.policy.WalletCreditPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.file.Path;

/**
 * Service implementation class for wallet credit deduction operations.
 * 
 * <p>
 * This class is an implementation of the {@link WalletCreditService} interface,
 * implementing business logic for credit deduction based on session audio file
 * duration.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Credit deduction for session audio files</li>
 * <li>Transaction management (ensuring data consistency)</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class WalletCreditServiceImpl implements WalletCreditService {

    private final WalletService walletService;
    private final WalletCreditPolicy walletCreditPolicy;
    private final SessionRecordingRepository sessionRecordingRepository;
    private final FileLifecycleService fileLifecycleService;
    private final StoragePaths storagePaths;
    private final StreamFileStorageService streamFileStorageService;

    @Override
    public void deductCreditForSession(Long sessionId, Long companyId) {
        log.info("Starting credit deduction for session. sessionId={}, companyId={}", sessionId, companyId);
        
        // Get session recording with file eagerly loaded to prevent deadlocks
        SessionRecording recording = sessionRecordingRepository.findBySessionIdWithSources(sessionId)
                .orElseThrow(() -> {
                    log.error("Session recording not found. sessionId={}", sessionId);
                    return new ClientException(ErrorCode.NOT_FOUND,
                            "Session recording not found. sessionId=%s".formatted(sessionId));
                });

        File audioSource = selectAvailableAudioSource(recording);
        if (audioSource == null) {
            log.warn("Audio file not found for session. sessionId={}", sessionId);
            throw new ClientException(ErrorCode.NOT_FOUND,
                    "Audio file not found for session. sessionId=%s".formatted(sessionId));
        }

        Long durationSec = audioSource.getDurationSec();
        log.debug("File duration for session. sessionId={}, durationSec={}", sessionId, durationSec);

        // If duration is null, try to extract from file (for legacy files uploaded before FFmpeg fix)
        if (durationSec == null) {
            log.info("File duration is null, attempting to extract from audio file. sessionId={}", sessionId);
            durationSec = extractDurationFromFile(audioSource);

            if (durationSec != null && durationSec > 0) {
                fileLifecycleService.updateDuration(audioSource, durationSec);
                log.info("Updated file duration from extraction. sessionId={}, durationSec={}", sessionId, durationSec);
            }
        }

        if (durationSec == null || durationSec <= 0) {
            log.warn("File duration is not available for wallet deduction. sessionId={}, durationSec={}", sessionId, durationSec);
            return; // No deduction if duration is not available
        }

        // Calculate credit to deduct
        Long creditToDeduct = walletCreditPolicy.calculateCreditToDeduct(durationSec);
        log.debug("Calculated credit to deduct. sessionId={}, durationSec={}, creditToDeduct={}", 
                sessionId, durationSec, creditToDeduct);
        
        if (creditToDeduct == null || creditToDeduct <= 0) {
            log.info("No credit to deduct. sessionId={}, durationSec={}, creditToDeduct={}", 
                    sessionId, durationSec, creditToDeduct);
            return; // No deduction if calculated amount is 0 or less
        }

        // Deduct credit
        try {
            log.info("Attempting to deduct {} credits from wallet. sessionId={}, companyId={}", 
                    creditToDeduct, sessionId, companyId);
            walletService.useCredit(companyId, BigDecimal.valueOf(creditToDeduct));
            log.info("Successfully deducted {} credits from wallet for session {}. companyId={}, durationSec={}",
                    creditToDeduct, sessionId, companyId, durationSec);
        } catch (ClientException e) {
            // Re-throw ClientException (e.g., insufficient balance) as-is
            log.error("Failed to deduct wallet credit for session {}. companyId={}, error={}",
                    sessionId, companyId, e.getMessage(), e);
            throw e;
        } catch (Exception e) {
            // Log unexpected errors but don't fail minutes generation
            log.error("Unexpected error while deducting wallet credit for session {}. companyId={}",
                    sessionId, companyId, e);
            // Note: We don't throw here to avoid failing minutes generation
            // This is a business decision: minutes generation should succeed even if credit
            // deduction fails
        }
    }

    /**
     * Extracts audio duration from file using FFprobe.
     *
     * <p>
     * This method attempts to extract the audio duration from the actual file
     * on disk. Used as a fallback when File entity has no durationSec set.
     *
     * @param file The file entity containing file path information
     * @return Duration in seconds, or null if extraction fails
     */
    private Long extractDurationFromFile(File file) {
        try {
            Path filePath = storagePaths.root().resolve(file.getFilePath());
            return AudioMetadataExtractor.extractDuration(filePath);
        } catch (Exception e) {
            log.error("Failed to extract duration from file. fileId={}, error={}", file.getId(), e.getMessage());
            return null;
        }
    }

    private File selectAvailableAudioSource(SessionRecording recording) {
        File uploadedFile = recording.getFile();
        if (isAvailableFile(uploadedFile)) {
            return uploadedFile;
        }

        File streamFile = recording.getStreamFile();
        if (isAvailableFile(streamFile) && streamFileStorageService.hasReadableAudio(streamFile)) {
            return streamFile;
        }
        return null;
    }

    private boolean isAvailableFile(File file) {
        return fileLifecycleService.isAvailable(file);
    }
}
