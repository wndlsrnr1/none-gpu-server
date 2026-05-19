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
import meetings.session.service.model.AudioUploadResultDto;
import meetings.session.service.model.SessionDto;
import meetings.storage.service.model.FileDto;
import meetings.session.validator.SessionValidator;
import meetings.storage.config.StoragePaths;
import meetings.storage.entity.File;
import meetings.storage.service.FileLifecycleService;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.StreamFileStorageService;
import meetings.storage.util.AudioMetadataExtractor;
import meetings.storage.util.FileStorageUtils;
import meetings.wallet.validator.WalletCreditValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.LocalDateTime;
import java.nio.file.Path;

/**
 * 세션 관련 비즈니스 로직을 처리하는 서비스 구현체.
 *
 * <p>
 * 맥락: 세션 도메인의 핵심 비즈니스 로직을 수행하며, 다양한 리포지토리 및 타 도메인 서비스(Storage, Wallet)와 협업.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>세션 생성 및 조회 (getOrCreateSession)</li>
 *   <li>사용자 권한 및 세션 소유권 검증</li>
 *   <li>오디오 파일 업로드 처리 및 스토리지 연동</li>
 *   <li>트랜잭션 관리를 통한 데이터 일관성 보장</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> SessionServiceImpl -> Repositories/FileStorageService -> Controller
 *
 * <p>
 * 부작용: DB 세션/녹음 정보 생성/수정, 파일 시스템 실매체 저장, 지갑 크레딧 검증 및 차감 로직 트리거
 *
 * Service implementation class for handling session-related business logic.
 * 
 * <p>
 * This class is an implementation of the {@link SessionService} interface,
 * implementing business logic such as session creation, validation, and audio
 * file upload.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Session creation and retrieval (getOrCreate)</li>
 * <li>Session validation (ownership and validity checks)</li>
 * <li>Audio file upload and storage</li>
 * <li>Transaction management (ensuring data consistency)</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class SessionServiceImpl implements SessionService {

        private final SessionRepository sessionRepository;
        private final SessionRecordingRepository sessionRecordingRepository;
        private final UserRepository userRepository;
        private final MembershipRepository membershipRepository;
        private final FileStorageService fileStorageService;
        private final FileLifecycleService fileLifecycleService;
        private final SessionValidator sessionValidator;
        private final WalletCreditValidator walletCreditValidator;
        private final StreamFileStorageService streamFileStorageService;
        private final StoragePaths storagePaths;

        @Override
        @Transactional
        public AudioUploadResultDto uploadAudioFile(Long sessionId, MultipartFile audioFile, Long userId) {
                // Validate sessionId is provided (required for PUT endpoint)
                // sessionId can be null for POST requests (creates new session)
                // Validation for PUT (required sessionId) should be handled by Controller or
                // separate method if strictly needed,
                // but here we defer to getOrCreateSession Logic.

                // Get or create session
                Session session = getOrCreateSession(sessionId, userId);

                // Validate session ownership
                sessionValidator.validateSessionOwnership(session, userId);

                // Get file extension from original filename
                String originalFilename = audioFile.getOriginalFilename();
                String fileExtension = FileStorageUtils.extractFileExtension(originalFilename);

                // Build file path: sessions/{sessionId}/audio.{ext}
                String filePath = "sessions/%d/audio%s".formatted(session.getId(),
                                fileExtension != null ? "." + fileExtension : "");

                // Save file using FileStorageService
                FileDto fileDto = fileStorageService.saveFile(audioFile, filePath);

                // Get or create SessionRecording
                SessionRecording recording = sessionRecordingRepository.findBySessionId(session.getId())
                                .orElseGet(() -> {
                                        SessionRecording newRecording = SessionRecording.builder()
                                                        .session(session)
                                                        .build();
                                        return sessionRecordingRepository.save(newRecording);
                                });

                File fileEntity = fileLifecycleService.requireAvailableFile(fileDto.getId(), "Audio file");
                recording.setFile(fileEntity);
                recording.setStoppedAt(recording.getStoppedAt() != null ? recording.getStoppedAt() : java.time.LocalDateTime.now());
                recording.setDurationSec(fileEntity.getDurationSec());
                sessionRecordingRepository.save(recording);
                session.setStatus(SessionStatus.UPLOAD_COMPLETED);
                sessionRepository.save(session);

                // Validate wallet credit
                walletCreditValidator.validateAndHandleCredit(fileDto.getDurationSec(), session.getCompany().getId());

                // Convert to DTO and return
                SessionDto sessionDto = SessionDto.of(session);
                return AudioUploadResultDto.builder()
                                .session(sessionDto)
                                .file(fileDto)
                                .build();
        }

        /**
         * Gets an existing session or creates a new one.
         * 
         * <p>
         * If sessionId is null or empty, creates a new session. Otherwise, retrieves
         * the existing session.
         * 
         * @param sessionId Session ID (may be null to create a new session)
         * @param userId    User ID who owns the session (must not be null)
         * @return Session entity (existing or newly created)
         * @throws ClientException if session not found or user/company validation fails
         */
        private Session getOrCreateSession(Long sessionId, Long userId) {
                if (sessionId == null) {
                        // Create new session
                        return createNewSession(userId);
                }

                // Get existing session
                return sessionRepository.findById(sessionId)
                                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                                                "Session not found. sessionId=%s".formatted(sessionId)));
        }

        /**
         * Creates a new session for the user.
         * 
         * <p>
         * This method creates a new session with the user's company information from
         * their active membership.
         * 
         * @param userId User ID who will own the session (must not be null)
         * @return Newly created Session entity
         * @throws ClientException if user not found or user does not have active
         *                         membership
         */
        private Session createNewSession(Long userId) {
                // Get user
                User user = userRepository.findById(userId)
                                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                                                "User not found. userId=%s".formatted(userId)));

                // Get user's active membership to get company
                Membership membership = membershipRepository
                                .findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE)
                                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                                                "User does not have an active membership. userId=%s"
                                                                .formatted(userId)));

                Company company = membership.getCompany();
                Department department = membership.getDepartment();

                // Create new session
                Session session = Session.builder()
                                .company(company)
                                .createdBy(user)
                                .department(department)
                                .status(SessionStatus.TEMP_CREATED)
                                .build();

                return sessionRepository.save(session);
        }

        @Override
        @Transactional(readOnly = true)
        public FileDto getAudioFile(Long sessionId, Long userId) {
                // Get session
                Session session = sessionRepository.findById(sessionId)
                                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                                                "Session not found. sessionId=%s".formatted(sessionId)));

                // Validate session ownership
                sessionValidator.validateSessionOwnership(session, userId);

                // Get SessionRecording
                SessionRecording recording = sessionRecordingRepository.findBySessionId(sessionId)
                                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                                                "Session recording not found. sessionId=%s".formatted(sessionId)));

                File audioFile = recording.getFile();
                if (!isAvailableFile(audioFile)) {
                        throw new ClientException(ErrorCode.NOT_FOUND,
                                        "Audio file not found for session. sessionId=%s".formatted(sessionId));
                }

                // Convert to DTO and return
                return FileDto.of(audioFile);
        }

        @Override
        @Transactional
        public FileDto getDownloadAudioFile(Long sessionId, Long userId) {
                Session session = sessionRepository.findById(sessionId)
                                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                                                "Session not found. sessionId=%s".formatted(sessionId)));

                sessionValidator.validateSessionOwnership(session, userId);

                SessionRecording recording = sessionRecordingRepository.findBySessionIdWithSources(sessionId)
                                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                                                "Session recording not found. sessionId=%s".formatted(sessionId)));

                File uploadedFile = recording.getFile();
                File streamFile = recording.getStreamFile();
                boolean hasUploadedFile = isAvailableFile(uploadedFile);
                boolean hasReadableStreamFile = isAvailableFile(streamFile)
                                && streamFileStorageService.hasReadableAudio(streamFile);

                if (!hasUploadedFile && !hasReadableStreamFile) {
                        throw new ClientException(ErrorCode.NOT_FOUND,
                                        "Audio file not found for session. sessionId=%s".formatted(sessionId));
                }

                if (hasUploadedFile && !hasReadableStreamFile) {
                        Long uploadedDurationSec = uploadedFile.getDurationSec();
                        if (uploadedDurationSec == null || uploadedDurationSec <= 0L) {
                                Path uploadedPath = storagePaths.root().resolve(uploadedFile.getFilePath());
                                Long recalculatedDurationSec = AudioMetadataExtractor.extractDuration(uploadedPath);

                                if (recalculatedDurationSec == null || recalculatedDurationSec <= 0L) {
                                        recalculatedDurationSec = recording.getDurationSec();
                                }
                                if ((recalculatedDurationSec == null || recalculatedDurationSec <= 0L)
                                                && recording.getActiveDurationMs() != null
                                                && recording.getActiveDurationMs() > 0L) {
                                        recalculatedDurationSec = (long) Math.ceil(recording.getActiveDurationMs() / 1000.0);
                                }
                                if ((recalculatedDurationSec == null || recalculatedDurationSec <= 0L)
                                                && recording.getRecordingStartedAt() != null
                                                && recording.getStoppedAt() != null) {
                                        long elapsedMillis = Duration.between(
                                                        recording.getRecordingStartedAt(),
                                                        recording.getStoppedAt()).toMillis();
                                        if (elapsedMillis > 0L) {
                                                recalculatedDurationSec = (long) Math.ceil(elapsedMillis / 1000.0);
                                        }
                                }
                                if (recalculatedDurationSec != null && recalculatedDurationSec > 0L) {
                                        fileLifecycleService.updateDuration(uploadedFile, recalculatedDurationSec);
                                }
                        }
                        Long selectedDurationSec = uploadedFile.getDurationSec();
                        if (selectedDurationSec != null && selectedDurationSec > 0L) {
                                recording.setDurationSec(selectedDurationSec);
                                recording.setActiveDurationMs(selectedDurationSec * 1000L);
                                sessionRecordingRepository.save(recording);
                        }
                        return FileDto.of(uploadedFile);
                }

                if (!hasUploadedFile) {
                        Long streamDurationSec = streamFile.getDurationSec();
                        boolean hasValidStreamMetadata = streamDurationSec != null
                                        && streamDurationSec > 0L
                                        && streamFile.getSizeBytes() != null
                                        && streamFile.getSizeBytes() > 0L;
                        if (!hasValidStreamMetadata) {
                                streamFile = streamFileStorageService.finalizeFile(streamFile);
                                streamDurationSec = streamFile.getDurationSec();
                        }
                        if (streamDurationSec == null || streamDurationSec <= 0L) {
                                streamDurationSec = recording.getDurationSec();
                        }
                        if ((streamDurationSec == null || streamDurationSec <= 0L)
                                        && recording.getActiveDurationMs() != null
                                        && recording.getActiveDurationMs() > 0L) {
                                streamDurationSec = (long) Math.ceil(recording.getActiveDurationMs() / 1000.0);
                        }
                        if ((streamDurationSec == null || streamDurationSec <= 0L)
                                        && recording.getRecordingStartedAt() != null
                                        && recording.getStoppedAt() != null) {
                                long elapsedMillis = Duration.between(
                                                recording.getRecordingStartedAt(),
                                                recording.getStoppedAt()).toMillis();
                                if (elapsedMillis > 0L) {
                                        streamDurationSec = (long) Math.ceil(elapsedMillis / 1000.0);
                                }
                        }
                        if (streamDurationSec != null && streamDurationSec > 0L) {
                                if (!streamDurationSec.equals(streamFile.getDurationSec())) {
                                        fileLifecycleService.updateDuration(streamFile, streamDurationSec);
                                }
                                recording.setDurationSec(streamDurationSec);
                                recording.setActiveDurationMs(streamDurationSec * 1000L);
                                sessionRecordingRepository.save(recording);
                        }
                        return FileDto.of(streamFile);
                }

                Long uploadedDurationSec = uploadedFile.getDurationSec();
                Long streamDurationSec = streamFile.getDurationSec();

                if (uploadedDurationSec == null || uploadedDurationSec <= 0L) {
                        Path uploadedPath = storagePaths.root().resolve(uploadedFile.getFilePath());
                        Long recalculatedDurationSec = AudioMetadataExtractor.extractDuration(uploadedPath);

                        if (recalculatedDurationSec == null || recalculatedDurationSec <= 0L) {
                                recalculatedDurationSec = recording.getDurationSec();
                        }
                        if ((recalculatedDurationSec == null || recalculatedDurationSec <= 0L)
                                        && recording.getActiveDurationMs() != null
                                        && recording.getActiveDurationMs() > 0L) {
                                recalculatedDurationSec = (long) Math.ceil(recording.getActiveDurationMs() / 1000.0);
                        }
                        if ((recalculatedDurationSec == null || recalculatedDurationSec <= 0L)
                                        && recording.getRecordingStartedAt() != null
                                        && recording.getStoppedAt() != null) {
                                long elapsedMillis = Duration.between(
                                                recording.getRecordingStartedAt(),
                                                recording.getStoppedAt()).toMillis();
                                if (elapsedMillis > 0L) {
                                        recalculatedDurationSec = (long) Math.ceil(elapsedMillis / 1000.0);
                                }
                        }
                        if (recalculatedDurationSec != null && recalculatedDurationSec > 0L) {
                                uploadedDurationSec = recalculatedDurationSec;
                                fileLifecycleService.updateDuration(uploadedFile, recalculatedDurationSec);
                        }
                }

                if (streamDurationSec == null || streamDurationSec <= 0L) {
                        File finalizedStreamFile = streamFileStorageService.finalizeFile(streamFile);
                        streamFile = finalizedStreamFile;
                        streamDurationSec = finalizedStreamFile.getDurationSec();

                        if (streamDurationSec == null || streamDurationSec <= 0L) {
                                streamDurationSec = recording.getDurationSec();
                        }
                        if ((streamDurationSec == null || streamDurationSec <= 0L)
                                        && recording.getActiveDurationMs() != null
                                        && recording.getActiveDurationMs() > 0L) {
                                streamDurationSec = (long) Math.ceil(recording.getActiveDurationMs() / 1000.0);
                        }
                        if ((streamDurationSec == null || streamDurationSec <= 0L)
                                        && recording.getRecordingStartedAt() != null
                                        && recording.getStoppedAt() != null) {
                                long elapsedMillis = Duration.between(
                                                recording.getRecordingStartedAt(),
                                                recording.getStoppedAt()).toMillis();
                                if (elapsedMillis > 0L) {
                                        streamDurationSec = (long) Math.ceil(elapsedMillis / 1000.0);
                                }
                        }
                        if (streamDurationSec != null && streamDurationSec > 0L) {
                                fileLifecycleService.updateDuration(streamFile, streamDurationSec);
                        }
                }

                long uploadedCompareDurationSec = uploadedDurationSec != null && uploadedDurationSec > 0L
                                ? uploadedDurationSec
                                : 0L;
                long streamCompareDurationSec = streamDurationSec != null && streamDurationSec > 0L
                                ? streamDurationSec
                                : 0L;
                File selectedFile = streamCompareDurationSec > uploadedCompareDurationSec ? streamFile : uploadedFile;
                long selectedDurationSec = streamCompareDurationSec > uploadedCompareDurationSec
                                ? streamCompareDurationSec
                                : uploadedCompareDurationSec;

                if (selectedDurationSec > 0L) {
                        recording.setDurationSec(selectedDurationSec);
                        recording.setActiveDurationMs(selectedDurationSec * 1000L);
                        sessionRecordingRepository.save(recording);
                }

                return FileDto.of(selectedFile);
        }

        private boolean isAvailableFile(File file) {
                return fileLifecycleService.isAvailable(file);
        }

        @Override
        @Transactional(readOnly = true)
        public long getSessionCountByCompany(Long companyId) {
                return sessionRepository.countByCompanyId(companyId);
        }
}
