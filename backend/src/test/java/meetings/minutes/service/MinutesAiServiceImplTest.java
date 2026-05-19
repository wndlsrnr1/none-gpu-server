package meetings.minutes.service;

import meetings.minutes.client.MinutesClient;
import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.client.model.MinutesGenerationResponse;
import meetings.minutes.entity.VendorConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests vendor-name based minutes client selection.
 */
class MinutesAiServiceImplTest {

    @Test
    @DisplayName("Should select ollamaClient bean when active vendor name is ollama")
    void generateSelectsOllamaClient() {
        MinutesClient ollamaClient = mock(MinutesClient.class);
        MinutesAiServiceImpl service = new MinutesAiServiceImpl(Map.of("ollamaClient", ollamaClient));

        VendorConfig config = VendorConfig.builder()
                .vendorName("ollama")
                .configAlias("local-gemma4-26b")
                .baseUrl("http://local-llm-26b:11434/v1")
                .apiKey("ollama")
                .modelName("gemma4-26b-a4b-q4km-ctx32768-out8192")
                .isActive(true)
                .build();
        MinutesGenerationRequest request = MinutesGenerationRequest.builder()
                .baseUrl(config.getBaseUrl())
                .apiKey(config.getApiKey())
                .modelName(config.getModelName())
                .systemPrompt("system")
                .userPrompt("user")
                .build();
        MinutesGenerationResponse expected = MinutesGenerationResponse.builder()
                .rawContent("{\"title\":\"ok\"}")
                .parsed(true)
                .build();

        when(ollamaClient.generate(request)).thenReturn(expected);

        MinutesGenerationResponse actual = service.generate(config, request);

        assertThat(actual).isSameAs(expected);
        verify(ollamaClient).generate(request);
    }
}
