package meetings.stt.externalgrant.controller;

import io.jsonwebtoken.Claims;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.stt.externalgrant.ExternalSttGrantIntrospectionDto;
import meetings.stt.externalgrant.ExternalSttGrantIssueDto;
import meetings.stt.externalgrant.ExternalSttGrantService;
import meetings.stt.externalgrant.controller.model.ExternalSttGrantIntrospectionRequest;
import meetings.stt.externalgrant.controller.model.ExternalSttGrantIntrospectionResponse;
import meetings.stt.externalgrant.controller.model.ExternalSttGrantIssueRequest;
import meetings.stt.externalgrant.controller.model.ExternalSttGrantIssueResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.lang.reflect.Field;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExternalSttGrantControllerTest {

    private ExternalSttGrantService externalSttGrantService;
    private ExternalSttGrantController controller;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        externalSttGrantService = mock(ExternalSttGrantService.class);
        controller = new ExternalSttGrantController(externalSttGrantService);
        authentication = mock(Authentication.class);
    }

    @Test
    void issueRealtimeGrant_delegatesUserIdAndRequestToService() {
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(1L);
        when(authentication.getDetails()).thenReturn(claims);

        ExternalSttGrantIssueDto serviceResult = ExternalSttGrantIssueDto.builder()
                .externalSttToken("grant-token")
                .expiresAt(Instant.parse("2026-05-04T00:10:00Z"))
                .renewAfter(Instant.parse("2026-05-04T00:08:00Z"))
                .build();
        when(externalSttGrantService.issueRealtimeGrant(1L, 100L)).thenReturn(serviceResult);

        ResponseEntity<RestResponse<ExternalSttGrantIssueResponse>> response = controller.issueRealtimeGrant(
                ExternalSttGrantIssueRequest.builder().sessionId(100L).build(),
                authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody()).isNotNull();
        assertThat(response.getBody().getBody().getExternalSttToken()).isEqualTo("grant-token");
        assertThat(response.getBody().getBody().getExpiresAt()).isEqualTo(Instant.parse("2026-05-04T00:10:00Z"));
        assertThat(response.getBody().getBody().getRenewAfter()).isEqualTo(Instant.parse("2026-05-04T00:08:00Z"));
        verify(externalSttGrantService).issueRealtimeGrant(1L, 100L);
    }

    @Test
    void introspect_delegatesSecretAndTokenToService() {
        ExternalSttGrantIntrospectionDto serviceResult = ExternalSttGrantIntrospectionDto.active(
                "stt:realtime",
                100L,
                null,
                Instant.parse("2026-05-04T00:10:00Z"));
        when(externalSttGrantService.introspect("integration-secret", "grant-token")).thenReturn(serviceResult);

        ResponseEntity<RestResponse<ExternalSttGrantIntrospectionResponse>> response = controller.introspect(
                "integration-secret",
                ExternalSttGrantIntrospectionRequest.builder().token("grant-token").build());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        ExternalSttGrantIntrospectionResponse body = response.getBody().getBody();
        assertThat(body).isNotNull();
        assertThat(body.isActive()).isTrue();
        assertThat(body.getScope()).isEqualTo("stt:realtime");
        assertThat(body.getSessionId()).isEqualTo(100L);
        assertThat(body.getMinutesAsyncJobId()).isNull();
    }

    @Test
    void introspectionResponse_doesNotExposeUserOrCompany() {
        assertThat(ExternalSttGrantIntrospectionResponse.class.getDeclaredFields())
                .extracting(Field::getName)
                .doesNotContain("userId", "companyId");
    }

    @Test
    void introspect_propagatesUnauthorizedForInvalidIntegrationSecret() {
        when(externalSttGrantService.introspect("wrong-secret", "grant-token"))
                .thenThrow(new ClientException(ErrorCode.UNAUTHORIZED, "Invalid external STT secret."));

        ClientException exception = assertThrows(ClientException.class,
                () -> controller.introspect(
                        "wrong-secret",
                        ExternalSttGrantIntrospectionRequest.builder().token("grant-token").build()));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
    }

    @Test
    void introspect_delegatesMissingIntegrationSecretAsNull() {
        when(externalSttGrantService.introspect(null, "grant-token"))
                .thenThrow(new ClientException(ErrorCode.UNAUTHORIZED, "Invalid external STT secret."));

        ClientException exception = assertThrows(ClientException.class,
                () -> controller.introspect(
                        null,
                        ExternalSttGrantIntrospectionRequest.builder().token("grant-token").build()));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
    }
}
