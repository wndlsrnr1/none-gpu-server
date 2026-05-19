package meetings.stt.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.accounts.service.MembershipQueryService;
import meetings.stt.client.SttAsyncClient;
import meetings.stt.client.SttClient;
import meetings.stt.entity.SessionStt;
import meetings.stt.entity.SttSegment;
import meetings.stt.entity.SttSpeaker;
import meetings.stt.externalgrant.ExternalSttGrantIssueDto;
import meetings.stt.externalgrant.ExternalSttGrantService;
import meetings.stt.repository.SessionSttRepository;
import meetings.stt.repository.SttSegmentRepository;
import meetings.stt.repository.SttSpeakerRepository;
import meetings.stt.service.model.SttAsyncPollResultDto;
import meetings.stt.service.model.SttAsyncSubmitRequestDto;
import meetings.stt.service.model.SttAsyncSubmitResultDto;
import meetings.stt.service.model.SttResultDto;
import meetings.stt.service.model.SttSegmentDto;
import meetings.stt.service.model.SttSpeakerDto;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import meetings.session.service.SessionAudioSourceResolver;
import meetings.session.validator.SessionValidator;
import meetings.storage.entity.File;
import meetings.storage.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * STT 서비스 구현체이다.
 *
 * <p>
 * 호출자/맥락: 동기 STT 컨트롤러와 Minutes 비동기 파이프라인에서 공통으로 사용된다.
 * 세션 녹음 파일 조회, 외부 STT 호출, 결과 영속화를 단일 도메인 서비스에서 관리한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>동기 STT 변환 실행 및 결과 저장</li>
 *   <li>비동기 STT submit/poll 수행</li>
 *   <li>세션 기준 STT 결과(본문/세그먼트/화자) 저장 및 조회</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller/Pipeline -> SttServiceImpl -> Session/Storage/External STT -> Repository
 *
 * <p>
 * 아주 친절한 설명: 이 클래스는 "파일 찾기 -> STT 호출 -> 결과 저장" 흐름을 표준화한다.
 * 비동기 submit/poll은 트랜잭션 밖에서 실행해 DB 잠금을 오래 잡지 않도록 구성되어 있다.
 * 같은 세션의 재변환 시 이전 세그먼트/화자 데이터는 교체된다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SttServiceImpl implements SttService {

        private final SessionRepository sessionRepository;
        private final SessionSttRepository sessionSttRepository;
        private final SttSegmentRepository sttSegmentRepository;
        private final SttSpeakerRepository sttSpeakerRepository;
        private final FileStorageService fileStorageService;
        private final SessionAudioSourceResolver sessionAudioSourceResolver;
        private final SttClient sttClient;
        private final SttAsyncClient sttAsyncClient;
        private final SessionValidator sessionValidator;
        private final MembershipQueryService membershipQueryService;
        private final ExternalSttGrantService externalSttGrantService;

        /**
         * 세션 오디오를 동기 STT로 변환하고 즉시 저장한다.
         *
         * <p>
         * 호출자/맥락: `SttController`의 동기 변환 API에서 사용된다.
         *
         * <p>
         * 데이터 흐름: sessionId -> recording/file 조회 -> sttClient.convertAudio -> saveSessionSttResult
         *
         * <p>
         * 아주 친절한 설명: 이 메서드는 요청 한 번으로 변환과 저장을 끝낸다.
         * 그래서 호출자는 별도 저장 로직 없이 즉시 결과를 받을 수 있다.
         * 다만 세션 파일이 없으면 변환을 시작하기 전에 바로 예외가 발생한다.
         *
         * <p>
         * @param sessionId 변환 대상 세션 ID
         * @param userId 요청 사용자 ID
         * @return 변환 완료된 STT 결과 DTO
         * @throws ClientException 세션/녹음/파일 조회 실패 시
         * @throws meetings.common.exception.ServerException 외부 STT 동기 호출 실패 시
         */
        @Override
        public SttResultDto convertSessionAudio(Long sessionId, Long userId) {
                validateSessionAccess(sessionId, userId);
                File audioFile = sessionAudioSourceResolver.resolveAudioFile(sessionId, false);
                Resource audioResource = fileStorageService.getFileContent(audioFile.getId());
                SttResultDto sttResult = sttClient.convertAudio(audioResource, "ko");
                saveSessionSttResult(sessionId, sttResult);
                return sttResult;
        }

        /**
         * 세션 오디오를 외부 비동기 STT 작업으로 제출한다.
         *
         * <p>
         * 호출자/맥락: `MinutesAsyncPipelineServiceImpl.processJob`의 submit 단계에서 호출된다.
         *
         * <p>
         * 반환값: 반환값은 외부 작업 ID와 초기 상태를 포함한다.
         *
         * <p>
         * 아주 친절한 설명: 이 단계는 작업 접수만 하고 바로 종료된다.
         * 실제 완료 여부는 polling 단계에서 별도로 확인한다.
         *
         * @param sessionId 제출 대상 세션 ID
         * @param userId 요청 사용자 ID
         * @return 비동기 STT 제출 결과 DTO
         * @throws ClientException 세션/녹음/파일 조회 실패 시
         * @throws meetings.common.exception.ServerException 외부 STT submit 호출 실패 시
         */
        @Override
        @Transactional(propagation = Propagation.NOT_SUPPORTED)
        public SttAsyncSubmitResultDto submitSessionAudioAsync(Long sessionId, Long userId) {
                return submitSessionAudioAsync(sessionId, userId, false);
        }

        @Override
        @Transactional(propagation = Propagation.NOT_SUPPORTED)
        public SttAsyncSubmitResultDto submitSessionAudioAsync(Long sessionId, Long userId, boolean preferStreamSource) {
                validateSessionAccess(sessionId, userId);
                Resource audioResource = resolveSessionAudioResource(sessionId, preferStreamSource);
                return sttAsyncClient.submitAsyncJob(audioResource, SttAsyncSubmitRequestDto.defaultKo());
        }

        @Override
        @Transactional(propagation = Propagation.NOT_SUPPORTED)
        public SttAsyncSubmitResultDto submitSessionAudioAsync(
                        Long sessionId,
                        Long userId,
                        boolean preferStreamSource,
                        Long minutesAsyncJobId) {
                validateSessionAccess(sessionId, userId);
                Resource audioResource = resolveSessionAudioResource(sessionId, preferStreamSource);
                String externalSttToken = issueAsyncExternalSttToken(minutesAsyncJobId, sessionId);
                return sttAsyncClient.submitAsyncJob(
                                audioResource,
                                SttAsyncSubmitRequestDto.defaultKo(),
                                externalSttToken);
        }

        /**
         * 외부 비동기 STT 작업 상태를 조회한다.
         *
         * <p>
         * 호출자/맥락: `MinutesAsyncPipelineServiceImpl.pollJob`에서 scheduler 주기로 호출된다.
         *
         * <p>
         * 아주 친절한 설명: jobId가 비어 있으면 어떤 작업을 조회할지 알 수 없으므로 즉시 예외를 던진다.
         *
         * @param externalJobId 외부 STT 작업 ID
         * @return 비동기 STT polling 결과 DTO
         * @throws ClientException 작업 ID가 null/blank인 경우
         * @throws meetings.common.exception.ServerException 외부 STT poll 호출 실패 시
         */
        @Override
        @Transactional(propagation = Propagation.NOT_SUPPORTED)
        public SttAsyncPollResultDto pollSessionAudioAsync(String externalJobId) {
                validateExternalJobId(externalJobId);
                return sttAsyncClient.pollAsyncJob(externalJobId);
        }

        @Override
        @Transactional(propagation = Propagation.NOT_SUPPORTED)
        public SttAsyncPollResultDto pollSessionAudioAsync(
                        String externalJobId,
                        Long minutesAsyncJobId,
                        Long sessionId) {
                validateExternalJobId(externalJobId);
                String externalSttToken = issueAsyncExternalSttToken(minutesAsyncJobId, sessionId);
                return sttAsyncClient.pollAsyncJob(externalJobId, externalSttToken);
        }

        private void validateExternalJobId(String externalJobId) {
                if (externalJobId == null || externalJobId.isBlank()) {
                        throw new ClientException(ErrorCode.BAD_REQUEST,
                                        "External STT job id is required.");
                }
        }

        private Resource resolveSessionAudioResource(Long sessionId, boolean preferStreamSource) {
                File audioFile = sessionAudioSourceResolver.resolveAudioFile(sessionId, preferStreamSource);
                return fileStorageService.getFileContent(audioFile.getId());
        }

        private String issueAsyncExternalSttToken(Long minutesAsyncJobId, Long sessionId) {
                ExternalSttGrantIssueDto grant = externalSttGrantService.issueAsyncGrant(minutesAsyncJobId, sessionId);
                return grant.getExternalSttToken();
        }

        /**
         * 세션 STT 결과를 저장/교체한다.
         *
         * <p>
         * 호출자/맥락: 동기 변환 직후 또는 비동기 poll 완료 직후 호출된다.
         *
         * <p>
         * 부작용: 기존 세그먼트/화자 데이터 삭제 후 새 데이터 저장
         * 반환값: 반환값 없음
         *
         * <p>
         * 아주 친절한 설명: 같은 세션을 다시 변환하면 이전 상세 결과는 지우고 새 결과로 덮는다.
         * 그래서 조회 시점에는 항상 최신 STT 결과만 남는다.
         *
         * @param sessionId 결과를 저장할 세션 ID
         * @param sttResult 저장할 STT 결과 payload
         * @throws ClientException payload가 null이거나 세션이 없는 경우
         */
        @Override
        @Transactional(propagation = Propagation.REQUIRES_NEW)
        public void saveSessionSttResult(Long sessionId, SttResultDto sttResult) {
                if (sttResult == null) {
                        throw new ClientException(ErrorCode.BAD_REQUEST,
                                        "STT result payload is required.");
                }

                log.info("Saving STT result to DB. sessionId={}, fullTextBlank={}, segmentsSize={}, speakersSize={}",
                        sessionId,
                        sttResult.getFullText() == null || sttResult.getFullText().isBlank(),
                        sttResult.getSegments() != null ? sttResult.getSegments().size() : 0,
                        sttResult.getSpeakers() != null ? sttResult.getSpeakers().size() : 0);

                Session session = sessionRepository.findById(sessionId)
                                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                                                "Session not found. sessionId=%s".formatted(sessionId)));

                SessionStt sessionStt = sessionSttRepository.findBySessionId(sessionId)
                                .orElseGet(() -> SessionStt.builder()
                                                .session(session)
                                                .build());

                if (sessionStt.getId() != null) {
                        sttSegmentRepository.deleteBySessionSttId(sessionStt.getId());
                        sttSpeakerRepository.deleteBySessionSttId(sessionStt.getId());
                }

                sessionStt.setFullText(sttResult.getFullText());
                sessionStt.setLanguage(sttResult.getLanguage());
                sessionStt.setDuration(sttResult.getDuration());

                List<SttSegment> segments = new ArrayList<>();
                if (sttResult.getSegments() != null) {
                        for (SttSegmentDto segmentDto : sttResult.getSegments()) {
                                SttSegment segment = SttSegment.builder()
                                                .sessionStt(sessionStt)
                                                .segmentId(segmentDto.getId())
                                                .start(segmentDto.getStart())
                                                .end(segmentDto.getEnd())
                                                .text(segmentDto.getText())
                                                .speaker(segmentDto.getSpeaker())
                                                .build();
                                segments.add(segment);
                        }
                }
                sessionStt.setSegments(segments);

                List<SttSpeaker> speakers = new ArrayList<>();
                if (sttResult.getSpeakers() != null) {
                        for (SttSpeakerDto speakerDto : sttResult.getSpeakers()) {
                                SttSpeaker speaker = SttSpeaker.builder()
                                                .sessionStt(sessionStt)
                                                .speakerId(speakerDto.getSpeakerId())
                                                .totalTime(speakerDto.getTotalTime())
                                                .segmentCount(speakerDto.getSegmentCount())
                                                .wordCount(speakerDto.getWordCount())
                                                .build();
                                speakers.add(speaker);
                        }
                }
                sessionStt.setSpeakers(speakers);

                sessionSttRepository.save(sessionStt);
        }

        /**
         * 세션 STT 결과를 조회한다.
         *
         * <p>
         * 호출자/맥락: `SttController` 조회 API에서 사용자 권한 검증과 함께 호출된다.
         *
         * <p>
         * 데이터 흐름: session 조회 -> 소유권 검증 -> STT+세그먼트+화자 조회 -> DTO 변환
         *
         * <p>
         * 아주 친절한 설명: 조회 전에 반드시 소유권 검증을 수행해 다른 사용자의 세션 접근을 막는다.
         * 결과가 아직 저장되지 않은 세션은 NOT_FOUND 예외로 응답된다.
         *
         * <p>
         * @param sessionId 조회 대상 세션 ID
         * @param userId 조회 요청 사용자 ID
         * @return 저장된 STT 결과 DTO
         * @throws ClientException 세션/권한/STT 결과가 없는 경우
         */
        @Override
        @Transactional(readOnly = true)
        public SttResultDto getSessionSttResult(Long sessionId, Long userId) {
                // 1. Retrieve session
                Session session = sessionRepository.findById(sessionId)
                                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                                                "Session not found. sessionId=%s".formatted(sessionId)));

                // 2. Validate session ownership
                sessionValidator.validateSessionOwnership(session, userId);

                // 3. Retrieve SessionStt with segments and speakers
                SessionStt sessionStt = sessionSttRepository.findWithSegmentsAndSpeakersBySessionId(sessionId)
                                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                                                "STT results not found for session. sessionId=%s"
                                                                .formatted(sessionId)));

                // 4. Initialize speakers collection to avoid LazyInitializationException
                // Speakers are loaded separately to avoid MultipleBagFetchException
                sessionStt.getSpeakers().size();

                // 5. Convert SessionStt to SttResultDto
                SttResultDto result = SttResultDto.of(sessionStt);
                
                log.info("Retrieved STT result from DB. sessionId={}, fullTextBlank={}, segmentsSize={}, speakersSize={}",
                        sessionId,
                        result.getFullText() == null || result.getFullText().isBlank(),
                        result.getSegments() != null ? result.getSegments().size() : 0,
                        result.getSpeakers() != null ? result.getSpeakers().size() : 0);
                
                return result;
        }

        private void validateSessionAccess(Long sessionId, Long userId) {
                if (!sessionRepository.existsById(sessionId)) {
                        throw new ClientException(ErrorCode.NOT_FOUND,
                                        "Session not found. sessionId=%s".formatted(sessionId));
                }
                Long companyId = membershipQueryService.getCompanyIdFromUser(userId);
                if (!sessionRepository.existsByIdAndCompany_Id(sessionId, companyId)) {
                        throw new ClientException(ErrorCode.FORBIDDEN,
                                        "Session company does not match user's company. sessionId=%s, userId=%s"
                                                        .formatted(sessionId, userId));
                }
        }
}
