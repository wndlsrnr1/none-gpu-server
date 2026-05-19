package meetings.stt.service;

import meetings.stt.service.model.SttResultDto;
import meetings.stt.service.model.SttAsyncPollResultDto;
import meetings.stt.service.model.SttAsyncSubmitResultDto;

/**
 * STT 변환 도메인 서비스 계약이다. / Service contract for STT conversion domain.
 *
 * <p>
 * 호출자/맥락: `SttController`, `MinutesAsyncPipelineServiceImpl`이 세션 오디오를 텍스트로 변환하거나
 * 저장된 STT 결과를 조회할 때 사용한다. 구현체는 세션/파일 저장소와 외부 STT 제공자를 연결한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>동기 STT 변환 요청 처리</li>
 *   <li>비동기 STT 제출/상태 조회 처리</li>
 *   <li>세션별 STT 결과 영속화 및 재조회</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller/Pipeline -> SttService -> Repository/Storage/External STT -> DTO 반환
 *
 * <p>
 * 아주 친절한 설명: STT는 음성을 글자로 바꾸는 과정이다.
 * 이 인터페이스는 "변환 실행"과 "결과 저장/조회"를 분리해 책임을 명확히 한다.
 * 그래서 동기 API와 비동기 파이프라인이 같은 규칙으로 결과를 다룰 수 있다.
 */
public interface SttService {

    /**
     * 세션 오디오를 동기 STT로 변환하고 결과를 저장한다.
     *
     * <p>
     * 호출자/맥락: 기존 동기 STT API(`POST /api/v1/stt/sessions/{id}/convert`)에서 사용된다.
     *
     * <p>
     * 데이터 흐름: sessionId -> 오디오 파일 조회 -> STT 변환 호출 -> SessionStt/세그먼트/화자 저장 -> 결과 반환
     *
     * <p>
     * 부작용: DB의 `session_stts`, `stt_segments`, `stt_speakers` 데이터가 생성/갱신된다.
     *
     * <p>
     * 아주 친절한 설명: 이 메서드는 "한 번에 변환+저장"을 수행한다.
     * 세션이나 파일이 없으면 바로 예외가 나고, 성공하면 조회 가능한 STT 결과가 남는다.
     *
     * @param sessionId 변환 대상 세션 ID (null 불가)
     * @param userId 요청 사용자 ID (null 불가)
     * @return 변환된 STT 결과 DTO
     * @throws meetings.common.exception.ClientException 세션/녹음/파일이 없거나 요청 값이 잘못된 경우
     * @throws meetings.common.exception.ServerException 외부 STT 호출 또는 파싱 처리 중 서버 오류가 발생한 경우
     */
    SttResultDto convertSessionAudio(Long sessionId, Long userId);

    /**
     * 세션 오디오를 비동기 STT 작업으로 제출한다.
     *
     * <p>
     * 호출자/맥락: `MinutesAsyncPipelineServiceImpl.processJob`에서 STT submit 단계로 호출된다.
     *
     * <p>
     * 반환값: 외부 작업 ID가 포함된 제출 결과
     *
     * <p>
     * 아주 친절한 설명: 이 단계는 "작업 접수"만 수행한다.
     * 실제 변환 완료 여부는 이후 polling 단계에서 확인한다.
     *
     * @param sessionId 제출 대상 세션 ID (null 불가)
     * @param userId 요청 사용자 ID (null 불가)
     * @return 비동기 STT 제출 결과 DTO
     * @throws meetings.common.exception.ClientException 세션/녹음/파일 조회 실패 시
     * @throws meetings.common.exception.ServerException 외부 STT submit 호출 실패 시
     */
    SttAsyncSubmitResultDto submitSessionAudioAsync(Long sessionId, Long userId);

    SttAsyncSubmitResultDto submitSessionAudioAsync(Long sessionId, Long userId, boolean preferStreamSource);

    /**
     * 세션 오디오를 backend async job context로 보호된 외부 STT 작업으로 제출한다.
     *
     * @param sessionId 제출 대상 세션 ID (null 불가)
     * @param userId 요청 사용자 ID (null 불가)
     * @param preferStreamSource 복구/스트림 원본 우선 사용 여부
     * @param minutesAsyncJobId backend 회의록 비동기 작업 ID (null 불가)
     * @return 비동기 STT 제출 결과 DTO
     */
    SttAsyncSubmitResultDto submitSessionAudioAsync(
            Long sessionId,
            Long userId,
            boolean preferStreamSource,
            Long minutesAsyncJobId);

    /**
     * 외부 비동기 STT 작업 상태를 조회한다.
     *
     * <p>
     * 호출자/맥락: 스케줄러가 실행한 `MinutesAsyncPipelineServiceImpl.pollJob`에서 반복 호출한다.
     *
     * <p>
     * 아주 친절한 설명: `externalJobId`는 submit 단계에서 받은 추적 키다.
     * 값이 비어 있으면 어떤 작업을 조회할지 알 수 없어 즉시 예외가 발생한다.
     *
     * @param externalJobId 외부 STT 작업 ID (null/blank 불가)
     * @return 비동기 STT polling 결과 DTO
     * @throws meetings.common.exception.ClientException 작업 ID가 비어 있는 경우
     * @throws meetings.common.exception.ServerException 외부 STT poll 호출 실패 시
     */
    SttAsyncPollResultDto pollSessionAudioAsync(String externalJobId);

    /**
     * backend async job context로 보호된 외부 비동기 STT 작업 상태를 조회한다.
     *
     * @param externalJobId 외부 STT 작업 ID (null/blank 불가)
     * @param minutesAsyncJobId backend 회의록 비동기 작업 ID (null 불가)
     * @param sessionId STT 처리 대상 세션 ID (null 불가)
     * @return 비동기 STT polling 결과 DTO
     */
    SttAsyncPollResultDto pollSessionAudioAsync(String externalJobId, Long minutesAsyncJobId, Long sessionId);

    /**
     * 세션의 STT 결과 payload를 영속화한다.
     *
     * <p>
     * 호출자/맥락: 동기 변환 완료 직후 또는 비동기 poll 완료 직후에 호출된다.
     *
     * <p>
     * 부작용: 기존 세그먼트/화자 데이터를 정리한 뒤 새로운 결과를 저장한다.
     * 반환값: 반환값 없음
     *
     * <p>
     * 아주 친절한 설명: 같은 세션을 다시 변환하면 이전 STT 하위 데이터는 교체된다.
     * 따라서 호출 시점의 payload가 "최종 원본"으로 간주된다.
     *
     * @param sessionId STT 결과를 저장할 세션 ID (null 불가)
     * @param sttResult 저장할 STT 결과 payload (null 불가)
     * @throws meetings.common.exception.ClientException 세션 미존재 또는 payload 누락 시
     */
    void saveSessionSttResult(Long sessionId, SttResultDto sttResult);

    /**
     * 세션의 STT 결과를 조회한다.
     *
     * <p>
     * 호출자/맥락: `SttController` 조회 API에서 사용자 권한 검증과 함께 호출된다.
     *
     * <p>
     * 데이터 흐름: sessionId/userId -> 세션 조회 -> 소유권 검증 -> STT 결과 조회 -> DTO 반환
     *
     * <p>
     * 반환값: 반환값은 STT 전체 텍스트, 세그먼트, 화자 정보를 포함한다.
     *
     * <p>
     * 아주 친절한 설명: 이 메서드는 "누가 어떤 세션 결과를 볼 수 있는지"를 함께 확인한다.
     * 세션은 있어도 결과가 아직 없으면 NOT_FOUND 예외가 발생할 수 있다.
     *
     * @param sessionId 조회 대상 세션 ID (null 불가)
     * @param userId 접근 권한 검증용 사용자 ID (null 불가)
     * @return 저장된 STT 결과 DTO
     * @throws meetings.common.exception.ClientException 세션/권한/결과 조회 조건을 만족하지 못한 경우
     */
    SttResultDto getSessionSttResult(Long sessionId, Long userId);
}
