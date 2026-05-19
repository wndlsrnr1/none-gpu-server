package meetings.session.service;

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
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.StreamFileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SessionRecoveryQueryService {

    private static final EnumSet<SessionStatus> RECOVERY_ELIGIBLE_STATUSES = EnumSet.of(
            SessionStatus.STOPPED,
            SessionStatus.UPLOAD_COMPLETED,
            SessionStatus.PROCESSING,
            SessionStatus.FAILED);

    private final SessionRepository sessionRepository;
    private final SessionRecordingRepository sessionRecordingRepository;
    private final MinutesRepository minutesRepository;
    private final MinutesAsyncJobRepository minutesAsyncJobRepository;
    private final StreamFileStorageService streamFileStorageService;
    private final MembershipQueryService membershipQueryService;
    private final FileLifecycleService fileLifecycleService;

    public List<SessionRecoveryItemDto> getRecoverySessions(Long userId) {
        Long companyId = membershipQueryService.getCompanyIdFromUser(userId);
        return sessionRepository.findByCompanyIdOrderByCreatedAtDescIdDesc(companyId).stream()
                .map(this::mapRecoveryItem)
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<SessionRecoveryItemDto> mapRecoveryItem(Session session) {
        if (!RECOVERY_ELIGIBLE_STATUSES.contains(session.getStatus())) {
            return Optional.empty();
        }

        SessionRecording recording = sessionRecordingRepository.findBySessionIdWithSources(session.getId()).orElse(null);
        boolean hasStreamSource = recording != null
                && isAvailableFile(recording.getStreamFile())
                && streamFileStorageService.hasReadableAudio(recording.getStreamFile());
        boolean hasUploadedFile = recording != null && isAvailableFile(recording.getFile());
        boolean hasRecoverySource = hasStreamSource || hasUploadedFile;
        boolean hasMinutes = minutesRepository.findTopBySessionIdOrderByUpdatedAtDescIdDesc(session.getId()).isPresent();
        if (hasMinutes || !hasRecoverySource) {
            return Optional.empty();
        }

        MinutesAsyncJob latestJob = minutesAsyncJobRepository
                .findTopBySessionIdOrderByCreatedAtDescIdDesc(session.getId())
                .orElse(null);
        String latestAsyncJobStatus = latestJob == null ? "NONE" : latestJob.getStatus().name();
        boolean inProgress = latestJob != null
                && (latestJob.getStatus() == MinutesAsyncJobStatus.PENDING
                || latestJob.getStatus() == MinutesAsyncJobStatus.RUNNING);

        SessionRecoveryState recoveryState = inProgress
                ? SessionRecoveryState.IN_PROGRESS
                : SessionRecoveryState.RECOVERABLE;

        return Optional.of(SessionRecoveryItemDto.builder()
                .sessionId(session.getId())
                .recoveryState(recoveryState)
                .hasStreamSource(hasStreamSource)
                .hasUploadedFile(hasUploadedFile)
                .hasMinutes(false)
                .latestAsyncJobStatus(latestAsyncJobStatus)
                .canResume(recoveryState == SessionRecoveryState.RECOVERABLE)
                .canConvert(recoveryState == SessionRecoveryState.RECOVERABLE)
                .recordingStartedAt(recording != null ? recording.getRecordingStartedAt() : null)
                .durationSec(recording != null ? recording.getDurationSec() : null)
                .userMessage(recoveryState == SessionRecoveryState.IN_PROGRESS
                        ? "변환 진행 중이라 잠시 기다려야 함."
                        : "이어 녹음 또는 변환 복구 가능.")
                .build());
    }

    private boolean isAvailableFile(File file) {
        return fileLifecycleService.isAvailable(file);
    }
}
