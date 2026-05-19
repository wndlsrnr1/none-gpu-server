package meetings.e2e.minutes;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipRole;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.repository.CompanyRepository;
import meetings.accounts.repository.DepartmentRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.service.TokenService;
// import meetings.e2e.config.E2eSttMockConfig;
import meetings.minutes.client.MinutesClient;
import meetings.minutes.client.model.AiMinutesResponse;
import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.client.model.MinutesGenerationResponse;
import meetings.e2e.support.BoundedPolling;
import meetings.minutes.entity.VendorConfig;
import meetings.minutes.repository.VendorConfigRepository;
import meetings.stt.client.SttAsyncClient;
import meetings.stt.service.model.SttAsyncPollResultDto;
import meetings.stt.service.model.SttAsyncStatus;
import meetings.stt.service.model.SttAsyncSubmitResultDto;
import meetings.stt.service.model.SttResultDto;
import meetings.stt.service.model.SttSegmentDto;
import meetings.template.entity.MinutesTemplate;
import meetings.template.repository.MinutesTemplateRepository;
import meetings.wallet.entity.UserWallet;
import meetings.wallet.repository.UserWalletRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.MockReset;
import org.springframework.boot.test.web.client.TestRestTemplate;
// import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "APP_MODE=scheduler",
        "minutes.async.polling.interval-ms=3000"
    }
)
@ActiveProfiles("test")
// @Import({E2eSttMockConfig.class})
class MinutesAsyncUploadStatusRealHttpE2eTest {

    private static final String UPLOAD_PATH = "/api/v1/minutes/async/upload";
    private static final String STATUS_PATH = "/api/v1/minutes/async/status/";

    @org.springframework.boot.test.web.server.LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate testRestTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private MembershipRepository membershipRepository;

    @Autowired
    private UserWalletRepository userWalletRepository;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private MinutesTemplateRepository minutesTemplateRepository;

    @Autowired
    private VendorConfigRepository vendorConfigRepository;

    @MockBean(reset = MockReset.NONE)
    private SttAsyncClient sttAsyncClient;

    @MockBean(name = "googleClient", reset = MockReset.NONE)
    private MinutesClient minutesClient;

    @MockBean(reset = MockReset.NONE)
    private JavaMailSender javaMailSender;

    private Long setupMinutesTemplate(Company company) {
        MinutesTemplate template = MinutesTemplate.builder()
                .name("Standard Meeting Minutes")
                .description("Standard template for meeting minutes")
                .prompt("당신은 회의록 작성 전문가입니다. 다음 대화를 회의록 형식으로 정리해주세요.")
                .company(company)
                .department(null)
                .logPosition(meetings.template.entity.LogoPosition.TOP_LEFT)
                .emailRecipients(new java.util.ArrayList<>())
                .logoFile(null)
                .useMeetingOverview(true)
                .useAuthor(true)
                .useParticipants(true)
                .useTitle(true)
                .useSummary(true)
                .useDecisions(true)
                .useFutureSchedule(true)
                .useMeetingDate(true)
                .fieldsSchemaJson(null)
                .build();
        MinutesTemplate saved = minutesTemplateRepository.save(template);
        return saved.getId();
    }

    private void setupVendorConfig(String suffix) {
        vendorConfigRepository.save(VendorConfig.builder()
                .vendorName("Google")
                .configAlias("google-e2e-" + suffix)
                .baseUrl("https://example.com")
                .apiKey("test-api-key")
                .modelName("gemini-test")
                .isActive(true)
                .build());
    }

    private void stubExternalClients(String suffix) {
        when(sttAsyncClient.submitAsyncJob(any(), any(), anyString())).thenReturn(
                SttAsyncSubmitResultDto.builder()
                        .jobId("stt-e2e-" + suffix)
                        .status(SttAsyncStatus.PROCESSING)
                        .build());
        when(sttAsyncClient.pollAsyncJob(anyString(), anyString())).thenReturn(
                SttAsyncPollResultDto.builder()
                        .jobId("stt-e2e-" + suffix)
                        .status(SttAsyncStatus.COMPLETED)
                        .result(SttResultDto.builder()
                                .fullText("회의 참석자들이 제품 일정과 후속 작업을 논의했습니다.")
                                .language("ko")
                                .duration(60.0)
                                .segments(java.util.List.of(
                                        SttSegmentDto.builder()
                                                .id(1)
                                                .start(0.0)
                                                .end(5.0)
                                                .speaker("Speaker 1")
                                                .text("제품 일정과 후속 작업을 논의했습니다.")
                                                .build()))
                                .build())
                        .build());
        when(minutesClient.generate(any(MinutesGenerationRequest.class))).thenReturn(
                MinutesGenerationResponse.builder()
                        .parsed(true)
                        .rawContent(null)
                        .parsedResponse(AiMinutesResponse.builder()
                                .title("제품 일정 회의")
                                .summary("제품 일정과 후속 작업을 정리했습니다.")
                                .participants(java.util.List.of("Speaker 1"))
                                .decisions(java.util.List.of("다음 일정에 맞춰 후속 작업을 진행합니다."))
                                .build())
                        .build());
        when(javaMailSender.createMimeMessage()).thenAnswer(invocation ->
                new jakarta.mail.internet.MimeMessage((jakarta.mail.Session) null));
    }

    @Test
    @DisplayName("upload endpoint accepts multipart without sessionId and returns async job envelope")
    void uploadWithoutSessionIdReturnsAcceptedAndJobId() throws Exception {
        TestPrincipal principal = createPrincipal();

        ResponseEntity<String> uploadResponse = uploadAsync(principal, true);

        assertThat(uploadResponse.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        JsonNode uploadEnvelope = parseJson(uploadResponse);
        assertThat(uploadEnvelope.path("errorCode").isNull()).isTrue();
        assertThat(uploadEnvelope.path("body").path("jobId").asLong()).isPositive();
        assertThat(uploadEnvelope.path("body").path("sessionId").asLong()).isPositive();
    }

    @Test
    @DisplayName("poll until terminal state with sample audio and verify SUCCEEDED response")
    void pollUntilTerminalStateWithSampleAudio() throws Exception {
        TestPrincipal principal = createPrincipal();

        ResponseEntity<String> uploadResponse = uploadAsyncWithSampleFile(principal);
        assertThat(uploadResponse.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        JsonNode uploadBody = parseJson(uploadResponse).path("body");
        Long jobId = uploadBody.path("jobId").asLong();
        Long sessionId = uploadBody.path("sessionId").asLong();
        assertThat(jobId).isPositive();
        assertThat(sessionId).isPositive();

        System.out.println("[E2E] Job created: jobId=" + jobId + ", sessionId=" + sessionId);

        JsonNode terminalStatusBody = BoundedPolling.poll(
                "minutes async status reaches terminal state. jobId=" + jobId,
                Duration.ofMinutes(3),
                Duration.ofSeconds(3),
                () -> fetchStatusBody(principal.accessToken(), jobId),
                this::isTerminalState
        );

        String terminalStatus = terminalStatusBody.path("status").asText();
        System.out.println("[E2E] Terminal status reached: " + terminalStatus);
        System.out.println("[E2E] Full terminal response: " + terminalStatusBody.toString());

        // MUST SUCCEED - with mock STT and AI clients, there's no reason to fail
        assertThat(terminalStatus)
                .withFailMessage("Job should have SUCCEEDED but got: " + terminalStatus + 
                        ". Error: " + terminalStatusBody.path("errorMessage").asText())
                .isEqualTo("SUCCEEDED");
        
        assertThat(terminalStatusBody.path("jobId").asLong()).isEqualTo(jobId);
        assertThat(terminalStatusBody.path("sessionId").asLong()).isEqualTo(sessionId);

        String stage = terminalStatusBody.path("stage").asText();
        assertThat(stage).isEqualTo("COMPLETED");
        assertThat(terminalStatusBody.path("progressStep").asInt()).isEqualTo(5);
        assertThat(terminalStatusBody.path("sttStatus").asText()).isEqualTo("SUCCEEDED");
        assertThat(terminalStatusBody.path("minutesStatus").asText()).isEqualTo("SUCCEEDED");
        assertThat(terminalStatusBody.path("minutesId").asLong()).isPositive();
        assertThat(terminalStatusBody.path("result").isObject()).isTrue();
        assertThat(terminalStatusBody.path("failedStage").isNull()).isTrue();
        assertThat(terminalStatusBody.path("errorMessage").isNull()).isTrue();
        
        JsonNode result = terminalStatusBody.path("result");
        System.out.println("[E2E] SUCCEEDED - minutesId: " + terminalStatusBody.path("minutesId").asLong());
        System.out.println("[E2E] SUCCEEDED - result.title: " + result.path("title").asText());
        
        String content = result.path("fullContent").asText();
        System.out.println("[E2E] SUCCEEDED - result.content preview: " + content.substring(0, Math.min(100, content.length())));
        
        // Verify the result has actual data
        assertThat(result.path("title").asText()).isNotBlank();
        assertThat(content).isNotBlank();
    }

    @Test
    @DisplayName("upload endpoint returns 400 when audio part is missing")
    void uploadWithoutAudioReturnsBadRequest() throws Exception {
        TestPrincipal principal = createPrincipal();

        ResponseEntity<String> uploadResponse = uploadAsync(principal, false);

        assertThat(uploadResponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode uploadEnvelope = parseJson(uploadResponse);
        assertThat(uploadEnvelope.path("errorCode").asText()).isEqualTo("BAD_REQUEST");
    }

    @Test
    @DisplayName("status endpoint returns 404 for unknown async job id")
    void statusWithUnknownJobIdReturnsNotFound() throws Exception {
        TestPrincipal principal = createPrincipal();

        ResponseEntity<String> statusResponse = getStatus(principal.accessToken(), 9_999_999_999L);

        assertThat(statusResponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode statusEnvelope = parseJson(statusResponse);
        assertThat(statusEnvelope.path("errorCode").asText()).isEqualTo("NOT_FOUND");
    }

    private JsonNode fetchStatusBody(String accessToken, Long jobId) {
        ResponseEntity<String> statusResponse = getStatus(accessToken, jobId);
        assertThat(statusResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        return parseJson(statusResponse).path("body");
    }

    private boolean isTerminalState(JsonNode statusBody) {
        String status = statusBody.path("status").asText();
        return "FAILED".equals(status) || "SUCCEEDED".equals(status);
    }

    private ResponseEntity<String> uploadAsync(TestPrincipal principal, boolean includeAudio) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.setBearerAuth(principal.accessToken());

        MultiValueMap<String, Object> formData = new LinkedMultiValueMap<>();
        if (includeAudio) {
            formData.add("audio", testAudioPart());
        }
        formData.add("templateId", principal.templateId().toString());
        formData.add("meetingDateTime", LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(formData, headers);
        return testRestTemplate.exchange(buildUrl(UPLOAD_PATH), HttpMethod.POST, requestEntity, String.class);
    }

    private ResponseEntity<String> getStatus(String accessToken, Long jobId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        HttpEntity<Void> requestEntity = new HttpEntity<>(headers);
        return testRestTemplate.exchange(buildUrl(STATUS_PATH + jobId), HttpMethod.GET, requestEntity, String.class);
    }

    private JsonNode parseJson(ResponseEntity<String> response) {
        assertThat(response.getBody()).isNotBlank();
        try {
            return objectMapper.readTree(response.getBody());
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to parse response body as JSON.", exception);
        }
    }

    private ByteArrayResource testAudioPart() {
        ClassPathResource audioResource = new ClassPathResource("audio/test-audio.webm");
        try (InputStream inputStream = audioResource.getInputStream()) {
            byte[] content = inputStream.readAllBytes();
            return new ByteArrayResource(content) {
                @Override
                public String getFilename() {
                    return "test-audio.webm";
                }
            };
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read test audio resource.", exception);
        }
    }

    private ResponseEntity<String> uploadAsyncWithSampleFile(TestPrincipal principal) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        headers.setBearerAuth(principal.accessToken());

        MultiValueMap<String, Object> formData = new LinkedMultiValueMap<>();
        formData.add("audio", testAudioPart());
        formData.add("templateId", principal.templateId().toString());
        formData.add("meetingDateTime", LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(formData, headers);
        return testRestTemplate.exchange(buildUrl(UPLOAD_PATH), HttpMethod.POST, requestEntity, String.class);
    }

    private TestPrincipal createPrincipal() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        User user = userRepository.save(User.builder()
                .email("minutes-e2e-" + suffix + "@example.com")
                .username("Minutes E2E " + suffix)
                .password("encoded-password")
                .build());

        Company company = companyRepository.save(Company.builder()
                .name("Minutes E2E Company " + suffix)
                .build());

        Department department = departmentRepository.save(Department.builder()
                .company(company)
                .name("Minutes E2E Dept " + suffix)
                .isActive(true)
                .build());

        membershipRepository.save(Membership.builder()
                .user(user)
                .company(company)
                .department(department)
                .role(MembershipRole.DEPT_USER)
                .status(MembershipStatus.ACTIVE)
                .build());

        userWalletRepository.save(UserWallet.builder()
                .company(company)
                .creditBalance(600L)
                .storageBytes(0L)
                .storageExpiresAt(null)
                .build());

        setupVendorConfig(suffix);
        stubExternalClients(suffix);
        Long templateId = setupMinutesTemplate(company);

        Map<String, String> issuedTokens = tokenService.issueTokensForUser(user);
        String accessToken = issuedTokens.get("access");
        assertThat(accessToken).isNotBlank();

        return new TestPrincipal(accessToken, templateId);
    }

    private record TestPrincipal(String accessToken, Long templateId) {
    }

    private String buildUrl(String path) {
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        return "http://localhost:" + port + normalizedPath;
    }
}
