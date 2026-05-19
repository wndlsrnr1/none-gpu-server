package meetings.stt.client.weble;

import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.common.exception.ServerException;
import meetings.stt.client.weble.model.WebleSttAsyncSubmitResponse;
import meetings.stt.service.SttProviderService;
import meetings.stt.service.model.SttAsyncPollResultDto;
import meetings.stt.service.model.SttAsyncStatus;
import meetings.stt.service.model.SttAsyncSubmitRequestDto;
import meetings.stt.service.model.SttAsyncSubmitResultDto;
import meetings.stt.service.model.SttProviderDto;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
@ActiveProfiles("test")
class WebleSttAsyncClientTest {

    @Autowired
    private WebleSttAsyncClient webleSttAsyncClient;

    @Autowired
    @Qualifier("sttRestTemplate")
    private RestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private SttProviderService sttProviderService;

    private MockRestServiceServer mockServer;
    private Resource testAudioFile;

    @BeforeEach
    void setUp() {
        this.mockServer = MockRestServiceServer.createServer(restTemplate);
        this.testAudioFile = new ClassPathResource("audio/test-audio.webm");
    }

    @Test
    @DisplayName("submitAsyncJob builds expected endpoint and query parameters")
    void submitAsyncJob_buildsExpectedRequest() throws Exception {
        SttProviderDto provider = SttProviderDto.builder()
                .url("https://example.com/ai/api/v1/stt-only/sync/file")
                .secretKey(null)
                .build();
        when(sttProviderService.getActiveProvider("weble-async")).thenReturn(provider);

        WebleSttAsyncSubmitResponse submitResponse = WebleSttAsyncSubmitResponse.builder()
                .jobId("job-123")
                .status("pending")
                .message("accepted")
                .timestamp(1738929600.0)
                .build();

        String responseJson = objectMapper.writeValueAsString(submitResponse);

        mockServer.expect(requestTo(Matchers.allOf(
                        Matchers.containsString("/api/v1/stt/async/file"),
                        Matchers.containsString("language=ko"),
                        Matchers.containsString("enable_diarization=true"),
                        Matchers.containsString("enable_summary=false"),
                        Matchers.containsString("model_size=large-v2"),
                        Matchers.containsString("whisper_backend=faster-whisper"))))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        SttAsyncSubmitResultDto result = webleSttAsyncClient.submitAsyncJob(
                testAudioFile,
                SttAsyncSubmitRequestDto.defaultKo());

        assertThat(result.getJobId()).isEqualTo("job-123");
        assertThat(result.getStatus()).isEqualTo(SttAsyncStatus.PENDING);
        assertThat(result.getMessage()).isEqualTo("accepted");

        mockServer.verify();
    }

    @Test
    @DisplayName("submitAsyncJob sends backend async grant as bearer authorization")
    void submitAsyncJob_sendsBackendAsyncGrantBearerToken() throws Exception {
        SttProviderDto provider = SttProviderDto.builder()
                .url("https://example.com/ai/api/v1/stt-only/sync/file")
                .secretKey("legacy-provider-secret")
                .build();
        when(sttProviderService.getActiveProvider("weble-async")).thenReturn(provider);

        WebleSttAsyncSubmitResponse submitResponse = WebleSttAsyncSubmitResponse.builder()
                .jobId("job-secure-submit")
                .status("pending")
                .message("accepted")
                .timestamp(1738929600.0)
                .build();
        String responseJson = objectMapper.writeValueAsString(submitResponse);

        mockServer.expect(requestTo(Matchers.containsString("/api/v1/stt/async/file")))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer backend-async-grant"))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        SttAsyncSubmitResultDto result = webleSttAsyncClient.submitAsyncJob(
                testAudioFile,
                SttAsyncSubmitRequestDto.defaultKo(),
                "backend-async-grant");

        assertThat(result.getJobId()).isEqualTo("job-secure-submit");
        mockServer.verify();
    }

    @Test
    @DisplayName("pollAsyncJob throws mapped exception on malformed response")
    void pollAsyncJob_handlesMalformedResponse() {
        SttProviderDto provider = SttProviderDto.builder()
                .url("https://example.com/ai/api/v1/stt-only/sync/file")
                .secretKey(null)
                .build();
        when(sttProviderService.getActiveProvider("weble-async")).thenReturn(provider);

        mockServer.expect(requestTo(Matchers.containsString("/api/v1/stt/async/job-123")))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"status\":\"processing\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> webleSttAsyncClient.pollAsyncJob("job-123"))
                .isInstanceOf(ServerException.class)
                .hasMessageContaining("STT async poll failed");

        mockServer.verify();
    }

    @Test
    @DisplayName("pollAsyncJob maps completed response with result payload")
    void pollAsyncJob_mapsCompletedResponse() throws Exception {
        SttProviderDto provider = SttProviderDto.builder()
                .url("https://example.com/ai/api/v1/stt-only/sync/file")
                .secretKey(null)
                .build();
        when(sttProviderService.getActiveProvider("weble-async")).thenReturn(provider);

        String responseJson = """
                {
                  "job_id": "job-123",
                  "status": "completed",
                  "message": "done",
                  "created_at": 1738929600,
                  "completed_at": 1738929660,
                  "result": {
                    "duration": 12.5,
                    "success": true,
                    "message": "ok",
                    "language": "ko",
                    "text": "테스트입니다.",
                    "segments": [
                      {
                        "id": 0,
                        "start": 0.0,
                        "end": 1.0,
                        "text": "테스트입니다.",
                        "speaker": "Speaker 1"
                      }
                    ],
                    "speakers": [
                      {
                        "speakerId": "Speaker 1",
                        "totalTime": 1.0,
                        "segmentCount": 1,
                        "wordCount": 1
                      }
                    ]
                  }
                }
                """;

        mockServer.expect(requestTo(Matchers.containsString("/api/v1/stt/async/job-123")))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        SttAsyncPollResultDto result = webleSttAsyncClient.pollAsyncJob("job-123");

        assertThat(result.getJobId()).isEqualTo("job-123");
        assertThat(result.getStatus()).isEqualTo(SttAsyncStatus.COMPLETED);
        assertThat(result.getResult()).isNotNull();
        assertThat(result.getResult().getFullText()).isEqualTo("테스트입니다.");

        mockServer.verify();
    }

    @Test
    @DisplayName("pollAsyncJob sends backend async grant as bearer authorization")
    void pollAsyncJob_sendsBackendAsyncGrantBearerToken() {
        SttProviderDto provider = SttProviderDto.builder()
                .url("https://example.com/ai/api/v1/stt-only/sync/file")
                .secretKey("legacy-provider-secret")
                .build();
        when(sttProviderService.getActiveProvider("weble-async")).thenReturn(provider);

        String responseJson = """
                {
                  "job_id": "job-secure-poll",
                  "status": "processing",
                  "message": "working",
                  "progress": 25.0
                }
                """;

        mockServer.expect(requestTo(Matchers.containsString("/api/v1/stt/async/job-secure-poll")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer backend-poll-grant"))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        SttAsyncPollResultDto result = webleSttAsyncClient.pollAsyncJob(
                "job-secure-poll",
                "backend-poll-grant");

        assertThat(result.getJobId()).isEqualTo("job-secure-poll");
        assertThat(result.getStatus()).isEqualTo(SttAsyncStatus.PROCESSING);
        mockServer.verify();
    }
}
