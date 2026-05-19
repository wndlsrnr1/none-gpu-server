package meetings.minutes.client.config;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * Google Gemini 전용 HTTP client 인프라를 구성한다.
 *
 * <p>
 * 호출자/맥락: {@code GoogleVertexClient}가 {@code googleGeminiRestTemplate} qualifier로 주입받아
 * Gemini {@code generateContent} API 호출에 사용한다.
 *
 * <p>
 * 책임/계약: STT용 장시간 {@code RestTemplate}과 분리된 timeout을 제공한다.
 * 이 bean은 Gemini 텍스트 생성 호출만 담당하며 API key나 prompt를 저장하지 않는다.
 *
 * <p>
 * 설명: STT 변환은 오래 걸릴 수 있지만 Gemini 호출은 별도 제한 시간이 필요하다.
 * qualifier를 사용해 다른 {@code RestTemplate} 주입과 혼동하지 않도록 한다.
 */
@Configuration
public class GoogleGeminiClientConfig {

    /**
     * Gemini REST 호출 전용 {@code RestTemplate} bean을 생성한다.
     *
     * <p>
     * 호출자/맥락: Spring DI가 {@code GoogleVertexClient} 생성자에 이 bean을 연결한다.
     *
     * <p>
     * 부작용: Spring application context에 {@code googleGeminiRestTemplate} bean을 등록한다.
     * 네트워크 호출은 이 메서드가 아니라 주입받은 client가 수행한다.
     *
     * <p>
     * 설명: 연결 timeout은 짧게, 응답 timeout은 Gemini 생성 시간을 고려해 3분으로 둔다.
     * 테스트에서는 이 bean 대신 mock/server가 붙은 {@code RestTemplate}을 주입할 수 있다.
     *
     * @param builder Spring Boot {@code RestTemplateBuilder}
     * @return Gemini 호출 전용 {@code RestTemplate}
     */
    @Bean
    public RestTemplate googleGeminiRestTemplate(RestTemplateBuilder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) Duration.ofSeconds(15).toMillis());
        factory.setReadTimeout((int) Duration.ofMinutes(3).toMillis());
        return builder.requestFactory(() -> factory).build();
    }
}
