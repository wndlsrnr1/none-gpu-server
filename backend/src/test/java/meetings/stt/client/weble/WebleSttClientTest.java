package meetings.stt.client.weble;

import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.stt.client.weble.model.WebleModelInfo;
import meetings.stt.client.weble.model.WebleSttMetadata;
import meetings.stt.client.weble.model.WebleSttResponse;
import meetings.stt.client.weble.model.WebleSttSegment;
import meetings.stt.client.weble.model.WebleSttSpeaker;
import meetings.stt.client.weble.model.WebleSttTranscripts;
import meetings.stt.service.SttProviderService;
import meetings.stt.service.model.SttResultDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.containsString;

/**
 * Integration test class for WebleSttClient.
 * 
 * <p>
 * This test class contains tests for WebleSttClient.
 * It uses MockRestServiceServer to mock external API calls.
 */
@SpringBootTest
@ActiveProfiles("test")
public class WebleSttClientTest {

        @Autowired
        private WebleSttClient webleSttClient;

        @Autowired
        private SttProviderService sttProviderService;

        @Autowired
        @Qualifier("sttRestTemplate")
        private RestTemplate restTemplate;

        @Autowired
        private ObjectMapper objectMapper;

        private MockRestServiceServer mockServer;
        private Resource testAudioFile;

        @BeforeEach
        public void setUp() {
                mockServer = MockRestServiceServer.createServer(restTemplate);
                testAudioFile = new ClassPathResource("audio/test-audio.webm");
        }

        @Test
        void testConvertAudio_WithDefaultConfig_Success() throws Exception {
                // Given
                String language = "ko";
                String expectedUrl = "https://example.com/ai/api/v1/stt-only/sync/file?language=ko&enable_diarization=true&model_size=large-v3-turbo&whisper_backend=faster-whisper";

                // Prepare Mock Response (New Structure)
                WebleSttMetadata metadata = WebleSttMetadata.builder()
                                .duration(10.5)
                                .timestamp(1234567890.0)
                                .processingTime(5.5)
                                .success(true)
                                .message("Success")
                                .language("ko")
                                .languageConfidence(0.99)
                                .modelInfo(WebleModelInfo.builder().model("large-v3-turbo").build())
                                .build();

                WebleSttSegment segment = WebleSttSegment.builder()
                                .id(0)
                                .start(0.0)
                                .end(5.0)
                                .text("테스트입니다.")
                                .speaker("Speaker 1")
                                .build();

                WebleSttSpeaker speaker = WebleSttSpeaker.builder()
                                .speakerId("Speaker 1")
                                .totalTime(5.0)
                                .segmentCount(1)
                                .wordCount(2)
                                .build();

                WebleSttTranscripts transcripts = WebleSttTranscripts.builder()
                                .text("테스트입니다.")
                                .numSpeakers(1)
                                .segments(List.of(segment))
                                .speakers(List.of(speaker))
                                .build();

                WebleSttResponse mockResponse = WebleSttResponse.builder()
                                .metadata(metadata)
                                .transcripts(transcripts)
                                .build();

                String responseJson = objectMapper.writeValueAsString(mockResponse);

                // When & Then
                mockServer.expect(requestTo(containsString("stt-only/sync/file")))
                                .andExpect(method(HttpMethod.POST))
                                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

                SttResultDto result = webleSttClient.convertAudio(testAudioFile, language);

                // Verify
                assertThat(result).isNotNull();
                assertThat(result.getFullText()).isEqualTo("테스트입니다.");
                assertThat(result.getLanguage()).isEqualTo("ko");
                assertThat(result.getDuration()).isEqualTo(10.5);
                assertThat(result.getSegments()).hasSize(1);
                assertThat(result.getSegments().get(0).getText()).isEqualTo("테스트입니다.");
                assertThat(result.getSpeakers()).hasSize(1);
                assertThat(result.getSpeakers().get(0).getSpeakerId()).isEqualTo("Speaker 1");

                mockServer.verify();
        }
}
