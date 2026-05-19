package meetings.minutes.client.error;

import meetings.common.exception.ErrorCode;
import meetings.common.exception.ServerException;

/**
 * 구조화된 AI provider 실패를 보존하는 서버 예외다.
 *
 * <p>
 * 호출자/맥락: {@code GoogleVertexClient}가 Google Gemini 호출 실패를 감지하면 이 예외를 던지고,
 * {@code GoogleVertexAsyncClient}와 {@code MinutesAsyncPipelineServiceImpl}이 이를 잡아 안전 메시지와
 * 개발자 상세 정보를 분리 저장한다.
 *
 * <p>
 * 책임/계약: 상위 {@link ServerException} 메시지는 사용자용 안전 메시지로 설정한다.
 * 원인 분석에 필요한 provider 상태, quota metadata, retry-after 값은 {@link #getFailure()}로만 접근한다.
 *
 * <p>
 * 설명: provider 원문 JSON을 일반 예외 메시지로 흘리지 않기 위한 경계 예외다.
 * Controller까지 전달되기 전에 async 파이프라인에서 구조화 실패로 변환된다.
 */
public class AiProviderException extends ServerException {

    private final AiProviderFailure failure;

    /**
     * provider 실패만으로 예외를 생성한다.
     *
     * <p>
     * 호출자/맥락: provider HTTP 응답이 정상적으로 분류되었고 별도 Java cause가 필요 없을 때 사용한다.
     *
     * <p>
     * 설명: {@code failure.getUserMessage()}가 일반 예외 메시지가 된다.
     * 개발자 상세는 예외 message가 아니라 {@code failure}에 남긴다.
     *
     * @param failure 구조화된 provider 실패 정보
     */
    public AiProviderException(AiProviderFailure failure) {
        super(ErrorCode.INTERNAL_SERVER_ERROR, failure.getUserMessage());
        this.failure = failure;
    }

    /**
     * provider 실패와 원인 예외를 함께 보존한다.
     *
     * <p>
     * 호출자/맥락: {@code RestTemplate}이 {@code HttpStatusCodeException} 또는
     * {@code RestClientException}을 던진 경우 client adapter가 사용한다.
     *
     * <p>
     * 설명: cause는 서버 로그 추적용이다.
     * 사용자/API 응답에는 {@code failure.userMessage}만 전달되는 계약을 유지한다.
     *
     * @param failure 구조화된 provider 실패 정보
     * @param cause provider 호출 중 발생한 원인 예외
     */
    public AiProviderException(AiProviderFailure failure, Throwable cause) {
        super(ErrorCode.INTERNAL_SERVER_ERROR, failure.getUserMessage(), cause);
        this.failure = failure;
    }

    /**
     * 구조화된 provider 실패 정보를 반환한다.
     *
     * <p>
     * 호출자/맥락: async client와 pipeline service가 실패 상태 DTO/DB 컬럼을 채울 때 호출한다.
     *
     * <p>
     * 설명: 반환값에는 개발자 전용 메시지가 포함된다.
     * public API 응답을 만들 때는 {@code userMessage}와 허용된 코드/재시도 값만 사용한다.
     *
     * @return 이 예외가 감싼 provider 실패 정보
     */
    public AiProviderFailure getFailure() {
        return failure;
    }
}
