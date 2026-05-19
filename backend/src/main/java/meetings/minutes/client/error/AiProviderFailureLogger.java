package meetings.minutes.client.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import meetings.minutes.entity.MinutesAsyncJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 개발자 전용 AI provider 실패 이벤트를 별도 JSON line 로그로 기록한다.
 *
 * <p>
 * 호출자/맥락: {@code MinutesAsyncPipelineServiceImpl}이 provider 구조화 실패를 DB에 저장한 직후 호출한다.
 * 로그백의 {@code AI_PROVIDER_ERROR} logger를 통해 기본 경로
 * {@code logs/ai-provider-errors.log} rolling file에 기록된다. Docker 배포에서는
 * {@code AI_PROVIDER_ERROR_LOG_PATH} 환경 변수로 컨테이너 내부 로그 경로를 지정한다.
 *
 * <p>
 * 책임/계약: jobId, sessionId, aiJobId, provider, model, 오류 코드, HTTP/provider 상태,
 * retry-after, metadata를 남긴다. 회의록 텍스트, prompt 본문, API key, provider 전체 원문은 남기지 않는다.
 *
 * <p>
 * 설명: 일반 애플리케이션 로그와 분리해 운영자가 provider 장애만 빠르게 볼 수 있게 한다.
 * JSON 직렬화 실패도 업무 흐름을 깨지 않고 축약 로그로 남긴다.
 */
@Component
@RequiredArgsConstructor
public class AiProviderFailureLogger {

    private static final Logger AI_PROVIDER_ERROR_LOGGER = LoggerFactory.getLogger("AI_PROVIDER_ERROR");

    private final ObjectMapper objectMapper;

    /**
     * provider 실패 이벤트를 개발자 전용 로그에 한 줄 JSON으로 남긴다.
     *
     * <p>
     * 호출자/맥락: async job이 {@code FAILED}로 확정되고 provider failure가 존재할 때 호출된다.
     *
     * <p>
     * 부작용: {@code AI_PROVIDER_ERROR} logger에 error level 로그를 기록한다.
     * DB 상태는 변경하지 않으며, 직렬화 실패도 호출자에게 전파하지 않는다.
     *
     * <p>
     * 설명: {@code errorMessage} 사용자 문구와 달리 이 로그는 운영 진단용이다.
     * 로그 수집 대상에 포함되더라도 민감 본문이 들어가지 않도록 failure metadata만 사용한다.
     *
     * @param jobId 내부 비동기 작업 ID
     * @param job 실패가 확정된 비동기 작업 엔티티
     * @param failure 구조화된 provider 실패 정보
     */
    public void logFailure(Long jobId, MinutesAsyncJob job, AiProviderFailure failure) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("timestamp", LocalDateTime.now().toString());
        event.put("jobId", jobId);
        event.put("sessionId", job.getSessionId());
        event.put("aiJobId", job.getAiJobId());
        event.put("provider", failure.getProviderName());
        event.put("model", failure.getModelName());
        event.put("errorCode", failure.getErrorCode() == null ? null : failure.getErrorCode().name());
        event.put("httpStatus", failure.getHttpStatus());
        event.put("providerStatus", failure.getProviderStatus());
        event.put("retryAfterSeconds", failure.getRetryAfterSeconds());
        event.put("developerMessage", failure.getDeveloperMessage());
        event.put("metadata", failure.getMetadata());

        try {
            AI_PROVIDER_ERROR_LOGGER.error(objectMapper.writeValueAsString(event));
        } catch (Exception e) {
            AI_PROVIDER_ERROR_LOGGER.error(
                    "Failed to serialize AI provider failure log. jobId={}, errorCode={}, developerMessage={}",
                    jobId,
                    failure.getErrorCode(),
                    failure.getDeveloperMessage());
        }
    }
}
