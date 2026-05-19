package meetings.stt.client;

import meetings.stt.service.model.SttAsyncPollResultDto;
import meetings.stt.service.model.SttAsyncSubmitRequestDto;
import meetings.stt.service.model.SttAsyncSubmitResultDto;
import org.springframework.core.io.Resource;

/**
 * 비동기 STT 제공자 연동 계약을 정의한다. / Defines async STT provider integration contract.
 *
 * <p>
 * 호출자/맥락: `SttServiceImpl`이 외부 STT 벤더(Weble 등)와 통신할 때 이 인터페이스를 호출한다.
 * Minutes 비동기 파이프라인에서는 "제출(submit)"과 "상태 조회(poll)" 단계를 이 계약으로 분리한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>오디오 파일을 외부 비동기 STT 작업으로 등록</li>
 *   <li>외부 작업 ID 기준으로 처리 상태와 결과를 조회</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service(Resource, 옵션) -> Async Client -> External STT API -> Service DTO
 *
 * <p>
 * 부작용: 외부 네트워크 호출 발생
 *
 * <p>
 * 스레드 안전성: 구현체에 위임되며, 상태를 인스턴스 필드에 저장하지 않는 구현을 권장한다.
 *
 * <p>
 * 아주 친절한 설명: STT는 음성을 텍스트로 바꾸는 기능이다.
 * 이 인터페이스는 "요청 접수"와 "결과 확인" 두 단계를 나눈다.
 * 그래서 긴 작업도 서버 요청을 오래 붙잡지 않고 처리할 수 있다.
 */
public interface SttAsyncClient {

    /**
     * 오디오 파일을 비동기 STT 작업으로 제출한다.
     *
     * <p>
     * 호출자/맥락: `SttServiceImpl.submitSessionAudioAsync`에서 세션 오디오 Resource를 준비한 뒤 호출한다.
     *
     * <p>
     * 반환값: 외부 작업 ID와 초기 상태를 담은 제출 결과
     *
     * <p>
     * 아주 친절한 설명: 여기서 받은 `jobId`가 이후 상태 조회의 기준값이다.
     * `jobId`가 없으면 다음 단계(poll)를 진행할 수 없다.
     *
     * @param audioFile STT 처리 대상 오디오 리소스 (null 불가)
     * @param request 비동기 STT 제출 옵션 (null이면 구현체 기본값 사용 가능)
     * @return 외부 비동기 작업 제출 결과
     * @throws meetings.common.exception.ServerException 외부 STT submit 호출 또는 응답 파싱이 실패한 경우
     */
    SttAsyncSubmitResultDto submitAsyncJob(Resource audioFile, SttAsyncSubmitRequestDto request);

    /**
     * 오디오 파일을 backend-issued async STT grant와 함께 제출한다.
     *
     * @param audioFile STT 처리 대상 오디오 리소스
     * @param request 비동기 STT 제출 옵션
     * @param externalSttToken backend가 발급한 async STT grant JWT
     * @return 외부 비동기 작업 제출 결과
     */
    default SttAsyncSubmitResultDto submitAsyncJob(
            Resource audioFile,
            SttAsyncSubmitRequestDto request,
            String externalSttToken) {
        return submitAsyncJob(audioFile, request);
    }

    /**
     * 외부 비동기 STT 작업 상태를 조회한다.
     *
     * <p>
     * 호출자/맥락: `SttServiceImpl.pollSessionAudioAsync`에서 주기적으로 호출되어 파이프라인 상태 전이를 결정한다.
     *
     * <p>
     * 반환값: 현재 진행 상태와 완료 시 STT 결과를 포함한 조회 결과
     *
     * <p>
     * 아주 친절한 설명: `PENDING/PROCESSING`이면 기다리고,
     * `COMPLETED/FAILED`면 다음 로직으로 분기한다.
     * 상태 문자열은 벤더마다 다를 수 있어 내부 enum으로 다시 변환한다.
     *
     * @param jobId 외부 STT 시스템에서 발급한 작업 ID (null/blank 불가)
     * @return 외부 작업 상태 조회 결과
     * @throws meetings.common.exception.ServerException 외부 STT poll 호출 또는 응답 파싱이 실패한 경우
     */
    SttAsyncPollResultDto pollAsyncJob(String jobId);

    /**
     * backend-issued async STT grant와 함께 외부 비동기 STT 작업 상태를 조회한다.
     *
     * @param jobId 외부 STT 시스템에서 발급한 작업 ID
     * @param externalSttToken backend가 발급한 async STT grant JWT
     * @return 외부 작업 상태 조회 결과
     */
    default SttAsyncPollResultDto pollAsyncJob(String jobId, String externalSttToken) {
        return pollAsyncJob(jobId);
    }
}
