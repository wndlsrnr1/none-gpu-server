package meetings.e2e.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.UserRepository;
import meetings.e2e.support.RealHttpE2eTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AuthLifecycleRealHttpE2eTest extends RealHttpE2eTestBase {

    @Autowired
    private TestRestTemplate testRestTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("login real HTTP call issues access and refresh tokens")
    void loginIssuesAccessAndRefreshTokens() throws Exception {
        LoginFixture fixture = createActiveUser();
        ResponseEntity<String> response = login(fixture.email(), fixture.password());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotBlank();

        JsonNode body = objectMapper.readTree(response.getBody());
        assertThat(body.path("accessToken").asText()).isNotBlank();
        assertThat(body.path("refreshToken").asText()).isNotBlank();
        assertThat(body.path("accessToken").asText().split("\\.")).hasSize(3);
        assertThat(body.path("refreshToken").asText().split("\\.")).hasSize(3);
    }

    @Test
    @DisplayName("invalid access with valid refresh bridges authentication and returns X-New-Access-Token")
    void invalidAccessWithValidRefreshBridgesAuthentication() throws Exception {
        LoginFixture fixture = createActiveUser();
        Tokens tokens = loginAndExtractTokens(fixture.email(), fixture.password());

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, "Bearer invalid-access-token");
        headers.set("X-Refresh-Token", tokens.refreshToken());
        HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

        ResponseEntity<String> response = testRestTemplate.exchange(
                buildUrl("/api/v1/users/me"),
                HttpMethod.GET,
                requestEntity,
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getFirst("X-New-Access-Token")).isNotBlank();
        assertThat(response.getBody()).isNotBlank();

        JsonNode body = objectMapper.readTree(response.getBody());
        assertThat(body.path("errorCode").isNull()).isTrue();
        assertThat(body.path("body").path("email").asText()).isEqualTo(fixture.email());
    }

    @Test
    @DisplayName("logout blacklists refresh token and blocks refresh-based re-authentication")
    void logoutInvalidatesRefreshBasedReauthentication() throws Exception {
        LoginFixture fixture = createActiveUser();
        Tokens tokens = loginAndExtractTokens(fixture.email(), fixture.password());

        HttpHeaders logoutHeaders = new HttpHeaders();
        logoutHeaders.set("X-Refresh-Token", tokens.refreshToken());
        HttpEntity<Void> logoutRequest = new HttpEntity<>(logoutHeaders);

        ResponseEntity<Void> logoutResponse = testRestTemplate.exchange(
                buildUrl("/api/v1/auth/logout"),
                HttpMethod.POST,
                logoutRequest,
                Void.class
        );

        assertThat(logoutResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        HttpHeaders reAuthHeaders = new HttpHeaders();
        reAuthHeaders.set(HttpHeaders.AUTHORIZATION, "Bearer invalid-access-token");
        reAuthHeaders.set("X-Refresh-Token", tokens.refreshToken());
        HttpEntity<Void> reAuthRequest = new HttpEntity<>(reAuthHeaders);

        ResponseEntity<String> reAuthResponse = testRestTemplate.exchange(
                buildUrl("/api/v1/users/me"),
                HttpMethod.GET,
                reAuthRequest,
                String.class
        );

        assertThat(reAuthResponse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(reAuthResponse.getHeaders().getFirst("X-New-Access-Token")).isNull();
        assertThat(reAuthResponse.getBody()).contains("FORBIDDEN");
    }

    @Test
    @DisplayName("invalid credentials return 403 based on runtime contract")
    void invalidCredentialsReturnForbidden() {
        LoginFixture fixture = createActiveUser();
        ResponseEntity<String> response = login(fixture.email(), fixture.password() + "-wrong");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).contains("FORBIDDEN");
    }

    private LoginFixture createActiveUser() {
        String email = "auth-e2e-" + UUID.randomUUID() + "@example.com";
        String rawPassword = "AuthE2ePass!234";

        User user = User.builder()
                .email(email)
                .username("Auth E2E User")
                .password(passwordEncoder.encode(rawPassword))
                .type(UserType.USER)
                .isActive(true)
                .build();

        LocalDateTime now = LocalDateTime.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userRepository.save(user);

        return new LoginFixture(email, rawPassword);
    }

    private Tokens loginAndExtractTokens(String email, String password) throws Exception {
        ResponseEntity<String> response = login(email, password);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotBlank();

        JsonNode body = objectMapper.readTree(response.getBody());
        String accessToken = body.path("accessToken").asText();
        String refreshToken = body.path("refreshToken").asText();
        return new Tokens(accessToken, refreshToken);
    }

    private ResponseEntity<String> login(String email, String password) {
        Map<String, String> requestBody = Map.of(
                "email", email,
                "password", password
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        try {
            HttpEntity<String> requestEntity = new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers);
            return testRestTemplate.exchange(
                    buildUrl("/api/v1/auth/login"),
                    HttpMethod.POST,
                    requestEntity,
                    String.class
            );
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to call login endpoint in test.", exception);
        }
    }

    private record LoginFixture(String email, String password) {
    }

    private record Tokens(String accessToken, String refreshToken) {
    }
}
