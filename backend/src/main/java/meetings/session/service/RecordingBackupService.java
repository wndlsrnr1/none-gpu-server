package meetings.session.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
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
import meetings.storage.service.StreamFileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional
public class RecordingBackupService {

    private static final String BACKUP_WS_PATH_TEMPLATE = "/ws/sessions/%s/recording-backup";

    private final SessionRepository sessionRepository;
    private final SessionRecordingRepository sessionRecordingRepository;
    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final SessionValidator sessionValidator;
    private final StreamFileStorageService streamFileStorageService;

    public RecordingStartResultDto startRecording(Long userId, Long requestedSessionId, boolean recoveryMode) {
        if (recoveryMode && requestedSessionId == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "Recovery recording requires sessionId.");
        }

        Session session = requestedSessionId == null
                ? createNewSession(userId)
                : getExistingSession(requestedSessionId, userId);

        SessionRecording recording = sessionRecordingRepository.findBySessionId(session.getId())
                .orElseGet(() -> sessionRecordingRepository.save(SessionRecording.builder()
                        .session(session)
                        .build()));

        LocalDateTime now = LocalDateTime.now();
        if (recording.getRecordingStartedAt() == null) {
            recording.setRecordingStartedAt(now);
        }
        recording.setLastResumedAt(now);
        recording.setPausedAt(null);
        recording.setStoppedAt(null);
        if (recording.getStreamPreparedAt() == null) {
            recording.setStreamPreparedAt(now);
        }
        File preparedStreamFile = streamFileStorageService.prepareStreamFile(session.getId(), recording.getStreamFile());
        recording.setStreamFile(preparedStreamFile);

        session.setStatus(SessionStatus.RECORDING);
        sessionRepository.save(session);
        sessionRecordingRepository.save(recording);

        return RecordingStartResultDto.builder()
                .sessionId(session.getId())
                .backupWsUrl(BACKUP_WS_PATH_TEMPLATE.formatted(session.getId()))
                .recoveryMode(recoveryMode)
                .build();
    }

    public void validateSocketAccess(Long sessionId, Long userId) {
        getExistingSession(sessionId, userId);
    }

    public RecordingBackupAckDto appendChunk(Long sessionId, Long userId, byte[] chunkBytes) {
        Session session = getExistingSession(sessionId, userId);
        SessionRecording recording = sessionRecordingRepository.findBySessionId(sessionId)
                .orElseGet(() -> sessionRecordingRepository.save(SessionRecording.builder()
                        .session(session)
                        .build()));

        long nextSequence = (recording.getStreamChunkCount() != null ? recording.getStreamChunkCount() : 0L) + 1L;
        File streamFile = streamFileStorageService.appendPcmChunk(
                sessionId,
                recording.getStreamFile(),
                nextSequence,
                chunkBytes);

        LocalDateTime now = LocalDateTime.now();
        if (recording.getRecordingStartedAt() == null) {
            recording.setRecordingStartedAt(now);
        }
        recording.setStreamFile(streamFile);
        recording.setStreamPreparedAt(recording.getStreamPreparedAt() != null ? recording.getStreamPreparedAt() : now);
        recording.setStreamLastReceivedAt(now);
        recording.setStreamChunkCount(nextSequence);
        recording.setLastResumedAt(now);
        recording.setStoppedAt(null);
        session.setStatus(SessionStatus.RECORDING);

        sessionRepository.save(session);
        sessionRecordingRepository.save(recording);

        return RecordingBackupAckDto.builder()
                .sessionId(sessionId)
                .receivedChunkCount(nextSequence)
                .savedAt(now)
                .build();
    }

    public void finalizeRecording(Long sessionId, Long userId) {
        Session session = getExistingSession(sessionId, userId);
        SessionRecording recording = sessionRecordingRepository.findBySessionIdWithSources(sessionId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Session recording not found. sessionId=%s".formatted(sessionId)));

        if (recording.getStreamFile() == null) {
            throw new ClientException(ErrorCode.NOT_FOUND,
                    "Stream backup file not found. sessionId=%s".formatted(sessionId));
        }

        File finalizedFile = streamFileStorageService.finalizeFile(recording.getStreamFile());
        LocalDateTime now = LocalDateTime.now();

        recording.setStreamFile(finalizedFile);
        recording.setStreamCompletedAt(now);
        recording.setStreamLastReceivedAt(now);
        recording.setStoppedAt(now);
        if (finalizedFile.getDurationSec() != null) {
            recording.setDurationSec(finalizedFile.getDurationSec());
            recording.setActiveDurationMs(finalizedFile.getDurationSec() * 1000L);
        }

        session.setStatus(SessionStatus.STOPPED);
        sessionRepository.save(session);
        sessionRecordingRepository.save(recording);
    }

    public void markInterrupted(Long sessionId, Long userId) {
        Session session = getExistingSession(sessionId, userId);
        SessionRecording recording = sessionRecordingRepository.findBySessionId(sessionId).orElse(null);
        LocalDateTime now = LocalDateTime.now();

        if (recording != null && recording.getStoppedAt() == null) {
            recording.setStoppedAt(now);
            sessionRecordingRepository.save(recording);
        }

        if (session.getStatus() == SessionStatus.RECORDING) {
            session.setStatus(SessionStatus.FAILED);
            sessionRepository.save(session);
        }
    }

    private Session getExistingSession(Long sessionId, Long userId) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Session not found. sessionId=%s".formatted(sessionId)));
        sessionValidator.validateSessionOwnership(session, userId);
        return session;
    }

    private Session createNewSession(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "User not found. userId=%s".formatted(userId)));

        Membership membership = membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                        "User does not have an active membership. userId=%s".formatted(userId)));

        Company company = membership.getCompany();
        Department department = membership.getDepartment();

        return sessionRepository.save(Session.builder()
                .company(company)
                .createdBy(user)
                .department(department)
                .status(SessionStatus.TEMP_CREATED)
                .build());
    }
}
