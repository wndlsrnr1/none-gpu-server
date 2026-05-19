package meetings.minutes.client.config;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * HTTP client infrastructure for OpenAI-compatible local LLM providers.
 *
 * <p>
 * Caller/context: {@code OllamaOpenAiCompatibleClient} uses this bean when calling the local
 * Ollama Chat Completions endpoint. It is intentionally separate from the Google Gemini
 * RestTemplate because local long-context generation needs a longer read timeout.
 */
@Configuration
public class OpenAiCompatibleClientConfig {

    /**
     * Creates the RestTemplate used by OpenAI-compatible minutes clients.
     *
     * @param builder Spring Boot RestTemplate builder
     * @return RestTemplate with long read timeout for local LLM generation
     */
    @Bean
    public RestTemplate openAiCompatibleRestTemplate(RestTemplateBuilder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) Duration.ofSeconds(15).toMillis());
        factory.setReadTimeout((int) Duration.ofMinutes(15).toMillis());
        return builder.requestFactory(() -> factory).build();
    }
}
