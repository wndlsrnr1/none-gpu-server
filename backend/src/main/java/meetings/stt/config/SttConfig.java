package meetings.stt.config;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * STT 외부 호출에 필요한 platform bean을 구성한다.
 *
 * <p>
 * 호출자/맥락: STT client와 기존 외부 API adapter가 type 기반으로 {@code RestTemplate}을 주입받을 때
 * 이 bean을 기본값으로 사용한다.
 *
 * <p>
 * 책임/계약: STT 변환처럼 오래 걸리는 요청에 맞춰 긴 read timeout을 제공한다.
 * Gemini 호출은 {@code googleGeminiRestTemplate} qualifier가 붙은 별도 bean을 사용한다.
 *
 * <p>
 * 설명: {@code @Primary}는 기존 STT 의존성 호환을 위한 선택이다.
 * 새 AI provider client는 qualifier를 사용해 timeout 정책을 명확히 분리한다.
 */
@Configuration
public class SttConfig {

    /**
     * STT 변환 호출용 {@code RestTemplate} bean을 생성한다.
     *
     * <p>
     * 호출자/맥락: batch/async STT client가 외부 STT API를 호출할 때 사용한다.
     *
     * <p>
     * 설정:
     * <ul>
     * <li>Connection timeout: 30초</li>
     * <li>Read timeout: 4시간</li>
     * </ul>
     *
     * <p>
     * 설명: 이 bean은 STT 장시간 처리에 맞춘 기본 {@code RestTemplate}이다.
     * Gemini quota 오류 처리와는 별도의 HTTP client 경계다.
     *
     * @param builder Spring Boot {@code RestTemplateBuilder}
     * @return STT 호출용 기본 {@code RestTemplate}
     */
    @Bean
    @Primary
    public RestTemplate sttRestTemplate(RestTemplateBuilder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) Duration.ofSeconds(30).toMillis());
        factory.setReadTimeout((int) Duration.ofHours(4).toMillis());
        return builder.requestFactory(() -> factory).build();
    }
}
