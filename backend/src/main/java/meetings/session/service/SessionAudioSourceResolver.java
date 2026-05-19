package meetings.session.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.entity.SessionRecording;
import meetings.session.repository.SessionRecordingRepository;
import meetings.session.repository.SessionRepository;
import meetings.storage.entity.File;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.StreamFileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SessionAudioSourceResolver {

    private final SessionRepository sessionRepository;
    private final SessionRecordingRepository sessionRecordingRepository;
    private final FileStorageService fileStorageService;
    private final StreamFileStorageService streamFileStorageService;
    private final FileLifecycleService fileLifecycleService;

    public File resolveAudioFile(Long sessionId, boolean preferStreamSource) {
        if (!sessionRepository.existsById(sessionId)) {
            throw new ClientException(ErrorCode.NOT_FOUND,
                    "Session not found. sessionId=%s".formatted(sessionId));
        }

        SessionRecording recording = sessionRecordingRepository.findBySessionIdWithSources(sessionId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Session recording not found. sessionId=%s".formatted(sessionId)));

        File uploadedFile = recording.getFile();
        File streamFile = recording.getStreamFile();
        boolean hasUploadedFile = isAvailableFile(uploadedFile);
        boolean hasReadableStreamFile = isAvailableFile(streamFile) && streamFileStorageService.hasReadableAudio(streamFile);

        File preferredFile = selectPreferredFile(
                uploadedFile,
                streamFile,
                preferStreamSource,
                hasUploadedFile,
                hasReadableStreamFile
        );
        if (preferredFile == null) {
            throw new ClientException(ErrorCode.NOT_FOUND,
                    "Audio file not found for session. sessionId=%s".formatted(sessionId));
        }
        return preferredFile;
    }

    public Resource getFileContent(File file) {
        if (file == null || file.getId() == null) {
            throw new ClientException(ErrorCode.NOT_FOUND, "File not found.");
        }
        return fileStorageService.getFileContent(file.getId());
    }

    private File selectPreferredFile(
            File uploadedFile,
            File streamFile,
            boolean preferStreamSource,
            boolean hasUploadedFile,
            boolean hasReadableStreamFile
    ) {
        if (preferStreamSource && hasReadableStreamFile) {
            return streamFile;
        }
        if (hasUploadedFile) {
            return uploadedFile;
        }
        if (hasReadableStreamFile) {
            return streamFile;
        }
        return null;
    }

    private boolean isAvailableFile(File file) {
        return fileLifecycleService.isAvailable(file);
    }
}
