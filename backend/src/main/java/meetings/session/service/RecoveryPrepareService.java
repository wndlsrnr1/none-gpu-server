package meetings.session.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.entity.Session;
import meetings.session.entity.SessionRecording;
import meetings.session.repository.SessionRecordingRepository;
import meetings.session.repository.SessionRepository;
import meetings.session.validator.SessionValidator;
import meetings.storage.entity.File;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.StreamFileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional
public class RecoveryPrepareService {

    private final SessionRepository sessionRepository;
    private final SessionRecordingRepository sessionRecordingRepository;
    private final SessionValidator sessionValidator;
    private final StreamFileStorageService streamFileStorageService;
    private final SessionAudioSourceResolver sessionAudioSourceResolver;
    private final FileLifecycleService fileLifecycleService;

    public RecoveryPrepareResultDto prepareRecoverySource(Long sessionId, Long userId) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Session not found. sessionId=%s".formatted(sessionId)));
        sessionValidator.validateSessionOwnership(session, userId);

        SessionRecording recording = sessionRecordingRepository.findBySessionIdWithSources(sessionId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Session recording not found. sessionId=%s".formatted(sessionId)));

        File streamFile = recording.getStreamFile();
        if (isAvailableFile(streamFile) && streamFileStorageService.hasReadableAudio(streamFile)) {
            return RecoveryPrepareResultDto.builder()
                    .sessionId(sessionId)
                    .preparedRecoveryFileId(streamFile.getId())
                    .sourceType(RecoverySourceType.STREAM)
                    .build();
        }

        File uploadedFile = recording.getFile();
        if (!isAvailableFile(uploadedFile)) {
            throw new ClientException(ErrorCode.NOT_FOUND,
                    "Recovery source not found. sessionId=%s".formatted(sessionId));
        }

        Resource uploadedContent = sessionAudioSourceResolver.getFileContent(uploadedFile);
        File finalizedStreamFile = streamFileStorageService.transcodeToWav(sessionId, uploadedContent);
        recording.setStreamFile(finalizedStreamFile);
        recording.setStreamPreparedAt(LocalDateTime.now());
        recording.setStreamCompletedAt(LocalDateTime.now());
        recording.setStreamLastReceivedAt(LocalDateTime.now());
        recording.setStreamChunkCount(1L);
        sessionRecordingRepository.save(recording);

        return RecoveryPrepareResultDto.builder()
                .sessionId(sessionId)
                .preparedRecoveryFileId(finalizedStreamFile.getId())
                .sourceType(RecoverySourceType.UPLOADED_COPIED)
                .build();
    }

    private boolean isAvailableFile(File file) {
        return fileLifecycleService.isAvailable(file);
    }
}
