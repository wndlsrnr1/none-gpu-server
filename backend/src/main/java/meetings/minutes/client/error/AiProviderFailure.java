package meetings.minutes.client.error;

import lombok.Builder;
import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 외부 AI provider 실패를 사용자 안내와 개발자 진단 정보로 분리해 담는다.
 *
 * <p>
 * 호출자/맥락: Google Gemini HTTP client와 async client가 provider 오류를 이 모델로 변환하고,
 * {@code MinutesAsyncPipelineServiceImpl}이 {@code minutes_async_jobs} 오류 컬럼과 개발자 로그에 저장한다.
 *
 * <p>
 * 책임/계약: {@code userMessage}는 API/메일/프론트에 노출 가능한 안전한 문구만 담는다.
 * {@code developerMessage}와 {@code metadata}는 DB와 전용 로그에서 운영자가 원인을 추적하는 용도다.
 *
 * <p>
 * 설명: provider 원문 JSON, prompt, API key는 이 객체에 통째로 넣지 않는다.
 * metadata는 quota metric/id처럼 진단에 필요한 구조화 값만 보존한다.
 */
@Getter
public class AiProviderFailure {

    /** 실패가 발생한 외부 provider 식별자다. 예: {@code google-gemini}. */
    private final String providerName;

    /** provider 호출에 사용한 모델명이다. 예: {@code gemini-3.1-pro-preview}. */
    private final String modelName;

    /** provider HTTP 응답 코드다. 네트워크 예외처럼 응답이 없으면 null일 수 있다. */
    private final Integer httpStatus;

    /** provider JSON 오류의 상태 문자열이다. 예: {@code RESOURCE_EXHAUSTED}. */
    private final String providerStatus;

    /** DB/API에서 참조하는 표준화된 provider 오류 코드다. */
    private final AiProviderErrorCode errorCode;

    /** 사용자 API와 실패 메일에 노출할 안전한 한국어 메시지다. */
    private final String userMessage;

    /** 개발자 전용 DB 컬럼과 전용 로그에 남길 상세 원인 메시지다. */
    private final String developerMessage;

    /** provider가 제안한 재시도 대기 시간(초)이다. 없으면 null이다. */
    private final Integer retryAfterSeconds;

    /** quota metric/id 등 운영 진단용 구조화 메타데이터다. */
    private final Map<String, Object> metadata;

    /**
     * 구조화된 provider 실패 모델을 생성한다.
     *
     * <p>
     * 호출자/맥락: classifier, 테스트, 비동기 client가 provider 실패를 명시적으로 전달할 때 사용한다.
     *
     * <p>
     * 책임/계약: 전달받은 metadata는 내부 복사본으로 보관해 호출자가 이후 변경해도 저장 값이 흔들리지 않는다.
     * 사용자 노출 가능 문구와 개발자 전용 문구는 생성 시점부터 분리되어야 한다.
     *
     * <p>
     * 설명: 이 생성자는 유효성 검증 경계가 아니라 분류 결과를 담는 그릇이다.
     * 누락 가능한 provider 값은 null로 보존하고, metadata null은 빈 map으로 정규화한다.
     *
     * @param providerName provider 식별자
     * @param modelName 호출 모델명
     * @param httpStatus provider HTTP 상태 코드
     * @param providerStatus provider 오류 상태 문자열
     * @param errorCode 표준 provider 오류 코드
     * @param userMessage 사용자에게 노출 가능한 안전 메시지
     * @param developerMessage 개발자 전용 상세 메시지
     * @param retryAfterSeconds 권장 재시도 대기 시간(초)
     * @param metadata 운영 진단용 구조화 메타데이터
     */
    @Builder
    public AiProviderFailure(String providerName,
                             String modelName,
                             Integer httpStatus,
                             String providerStatus,
                             AiProviderErrorCode errorCode,
                             String userMessage,
                             String developerMessage,
                             Integer retryAfterSeconds,
                             Map<String, Object> metadata) {
        this.providerName = providerName;
        this.modelName = modelName;
        this.httpStatus = httpStatus;
        this.providerStatus = providerStatus;
        this.errorCode = errorCode;
        this.userMessage = userMessage;
        this.developerMessage = developerMessage;
        this.retryAfterSeconds = retryAfterSeconds;
        this.metadata = metadata == null ? new LinkedHashMap<>() : new LinkedHashMap<>(metadata);
    }

    /**
     * {@code minutes_async_jobs.error_metadata}에 저장할 메타데이터를 구성한다.
     *
     * <p>
     * 호출자/맥락: {@code MinutesAsyncPipelineServiceImpl.markFailed(..., AiProviderFailure)}가
     * provider 실패를 DB에 기록할 때 호출한다.
     *
     * <p>
     * 책임/계약: classifier가 추출한 metadata에 provider/model/status/errorCode/retryAfterSeconds를
     * 덧붙여 저장 가능한 단일 map으로 반환한다.
     *
     * <p>
     * 설명: 반환 map은 새 객체라 호출자가 수정해도 원본 failure metadata는 변하지 않는다.
     * 사용자 메시지는 별도 {@code error_message}에 저장되므로 여기서 중복하지 않는다.
     *
     * @return DB JSON 컬럼에 저장할 provider 실패 메타데이터
     */
    public Map<String, Object> toPersistentMetadata() {
        Map<String, Object> persistentMetadata = new LinkedHashMap<>(metadata);
        persistentMetadata.put("providerName", providerName);
        persistentMetadata.put("modelName", modelName);
        persistentMetadata.put("httpStatus", httpStatus);
        persistentMetadata.put("providerStatus", providerStatus);
        persistentMetadata.put("errorCode", errorCode == null ? null : errorCode.name());
        persistentMetadata.put("retryAfterSeconds", retryAfterSeconds);
        return persistentMetadata;
    }
}
