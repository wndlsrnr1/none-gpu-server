package meetings.stt.externalgrant;

import meetings.accounts.service.MembershipQueryService;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.repository.SessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExternalSttGrantServiceTest {

    private static final String TOKEN_SECRET = "test-external-stt-token-secret-key-32-bytes";
    private static final String INTROSPECTION_SECRET = "test-introspection-secret";
    private static final String DEV_BYPASS_MARKER = "dev-stt-marker-example";
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-05-04T00:00:00Z"), ZoneOffset.UTC);

    private MembershipQueryService membershipQueryService;
    private SessionRepository sessionRepository;
    private ExternalSttGrantService service;

    @BeforeEach
    void setUp() {
        membershipQueryService = mock(MembershipQueryService.class);
        sessionRepository = mock(SessionRepository.class);

        ExternalSttGrantConfig config = new ExternalSttGrantConfig(
                TOKEN_SECRET,
                INTROSPECTION_SECRET,
                10L,
                15L,
                false,
                DEV_BYPASS_MARKER);
        ExternalSttGrantTokenCodec tokenCodec = new ExternalSttGrantTokenCodec(config, FIXED_CLOCK);
        service = new ExternalSttGrantServiceImpl(
                tokenCodec,
                membershipQueryService,
                sessionRepository,
                config,
                FIXED_CLOCK);
    }

    @Test
    void issueRealtimeGrant_allowsSameCompanyActiveMembership() {
        Long userId = 1L;
        Long sessionId = 100L;
        Long companyId = 10L;
        when(membershipQueryService.getCompanyIdFromUser(userId)).thenReturn(companyId);
        when(sessionRepository.existsById(sessionId)).thenReturn(true);
        when(sessionRepository.existsByIdAndCompany_Id(sessionId, companyId)).thenReturn(true);

        ExternalSttGrantIssueDto result = service.issueRealtimeGrant(userId, sessionId);

        assertThat(result.getExternalSttToken()).isNotBlank();
        assertThat(result.getExpiresAt()).isEqualTo(Instant.parse("2026-05-04T00:10:00Z"));
        assertThat(result.getRenewAfter()).isEqualTo(Instant.parse("2026-05-04T00:08:00Z"));

        ExternalSttGrantIntrospectionDto introspection = service.introspect(INTROSPECTION_SECRET, result.getExternalSttToken());
        assertThat(introspection.isActive()).isTrue();
        assertThat(introspection.getScope()).isEqualTo("stt:realtime");
        assertThat(introspection.getSessionId()).isEqualTo(sessionId);
        assertThat(introspection.getMinutesAsyncJobId()).isNull();
    }

    @Test
    void issueRealtimeGrant_rejectsMissingSessionBeforeCompanyCheck() {
        Long userId = 1L;
        Long sessionId = 999L;
        when(sessionRepository.existsById(sessionId)).thenReturn(false);

        ClientException exception = assertThrows(ClientException.class,
                () -> service.issueRealtimeGrant(userId, sessionId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void issueRealtimeGrant_rejectsDifferentCompanySession() {
        Long userId = 1L;
        Long sessionId = 100L;
        Long companyId = 10L;
        when(sessionRepository.existsById(sessionId)).thenReturn(true);
        when(membershipQueryService.getCompanyIdFromUser(userId)).thenReturn(companyId);
        when(sessionRepository.existsByIdAndCompany_Id(sessionId, companyId)).thenReturn(false);

        ClientException exception = assertThrows(ClientException.class,
                () -> service.issueRealtimeGrant(userId, sessionId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void issueRealtimeGrant_rejectsMissingActiveMembership() {
        Long userId = 1L;
        Long sessionId = 100L;
        when(sessionRepository.existsById(sessionId)).thenReturn(true);
        when(membershipQueryService.getCompanyIdFromUser(userId))
                .thenThrow(new ClientException(ErrorCode.UNAUTHORIZED,
                        "User does not have an active membership. userId=%s".formatted(userId)));

        ClientException exception = assertThrows(ClientException.class,
                () -> service.issueRealtimeGrant(userId, sessionId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
    }

    @Test
    void introspect_returnsInactiveForWrongIntegrationSecret() {
        ExternalSttGrantIssueDto grant = service.issueAsyncGrant(300L, 100L);

        ClientException exception = assertThrows(ClientException.class,
                () -> service.introspect("wrong-secret", grant.getExternalSttToken()));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
    }

    @Test
    void issueAsyncGrant_usesAsyncScopeWithoutSessionState() {
        ExternalSttGrantIssueDto grant = service.issueAsyncGrant(300L, 100L);

        ExternalSttGrantIntrospectionDto introspection = service.introspect(
                INTROSPECTION_SECRET,
                grant.getExternalSttToken());

        assertThat(introspection.isActive()).isTrue();
        assertThat(introspection.getScope()).isEqualTo("stt:async");
        assertThat(introspection.getSessionId()).isEqualTo(100L);
        assertThat(introspection.getMinutesAsyncJobId()).isEqualTo(300L);
    }

    @Test
    void issueRealtimeGrant_returnsDevBypassMarkerWhenEnabledAfterSessionAccess() {
        Long userId = 1L;
        Long sessionId = 100L;
        Long companyId = 10L;
        when(membershipQueryService.getCompanyIdFromUser(userId)).thenReturn(companyId);
        when(sessionRepository.existsById(sessionId)).thenReturn(true);
        when(sessionRepository.existsByIdAndCompany_Id(sessionId, companyId)).thenReturn(true);
        ExternalSttGrantService enabledService = createDevBypassService();

        ExternalSttGrantIssueDto grant = enabledService.issueRealtimeGrant(userId, sessionId);

        assertThat(grant.getExternalSttToken()).isEqualTo(DEV_BYPASS_MARKER);
        assertThat(grant.getExpiresAt()).isEqualTo(Instant.parse("2026-05-04T00:10:00Z"));
        assertThat(grant.getRenewAfter()).isEqualTo(Instant.parse("2026-05-04T00:08:00Z"));
    }

    @Test
    void issueAsyncGrant_returnsAsyncDevBypassMarkerWhenEnabled() {
        ExternalSttGrantService enabledService = createDevBypassService();

        ExternalSttGrantIssueDto grant = enabledService.issueAsyncGrant(300L, 100L);

        assertThat(grant.getExternalSttToken()).isEqualTo(DEV_BYPASS_MARKER + "-async");
        assertThat(grant.getExpiresAt()).isEqualTo(Instant.parse("2026-05-04T00:15:00Z"));
        assertThat(grant.getRenewAfter()).isEqualTo(Instant.parse("2026-05-04T00:12:00Z"));
    }

    @Test
    void introspect_returnsInactiveForDevBypassMarkerWhenDisabled() {
        ExternalSttGrantIntrospectionDto introspection = service.introspect(
                INTROSPECTION_SECRET,
                DEV_BYPASS_MARKER);

        assertThat(introspection.isActive()).isFalse();
    }

    @Test
    void introspect_allowsRealtimeDevBypassMarkerWhenEnabled() {
        ExternalSttGrantService enabledService = createDevBypassService();

        ExternalSttGrantIntrospectionDto introspection = enabledService.introspect(
                INTROSPECTION_SECRET,
                DEV_BYPASS_MARKER);

        assertThat(introspection.isActive()).isTrue();
        assertThat(introspection.getScope()).isEqualTo("stt:realtime");
        assertThat(introspection.getSessionId()).isEqualTo(1L);
        assertThat(introspection.getMinutesAsyncJobId()).isNull();
        assertThat(introspection.getExpiresAt()).isEqualTo(Instant.parse("2026-05-04T00:10:00Z"));
    }

    @Test
    void introspect_allowsAsyncDevBypassMarkerWhenEnabledAndTokenNamesAsync() {
        ExternalSttGrantService enabledService = createDevBypassService();

        ExternalSttGrantIntrospectionDto introspection = enabledService.introspect(
                INTROSPECTION_SECRET,
                DEV_BYPASS_MARKER + "-async");

        assertThat(introspection.isActive()).isTrue();
        assertThat(introspection.getScope()).isEqualTo("stt:async");
        assertThat(introspection.getSessionId()).isEqualTo(1L);
        assertThat(introspection.getMinutesAsyncJobId()).isEqualTo(1L);
        assertThat(introspection.getExpiresAt()).isEqualTo(Instant.parse("2026-05-04T00:15:00Z"));
    }

    @Test
    void introspect_doesNotBypassWhenTokenOnlyContainsDevBypassMarker() {
        ExternalSttGrantService enabledService = createDevBypassService();

        ExternalSttGrantIntrospectionDto introspection = enabledService.introspect(
                INTROSPECTION_SECRET,
                "abc-" + DEV_BYPASS_MARKER + "-xyz");

        assertThat(introspection.isActive()).isFalse();
    }

    @Test
    void introspect_rejectsDevBypassMarkerWhenIntegrationSecretIsWrong() {
        ExternalSttGrantService enabledService = createDevBypassService();

        ClientException exception = assertThrows(ClientException.class,
                () -> enabledService.introspect("wrong-secret", DEV_BYPASS_MARKER));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
    }

    private ExternalSttGrantService createDevBypassService() {
        ExternalSttGrantConfig config = new ExternalSttGrantConfig(
                TOKEN_SECRET,
                INTROSPECTION_SECRET,
                10L,
                15L,
                true,
                DEV_BYPASS_MARKER);
        ExternalSttGrantTokenCodec tokenCodec = new ExternalSttGrantTokenCodec(config, FIXED_CLOCK);
        return new ExternalSttGrantServiceImpl(
                tokenCodec,
                membershipQueryService,
                sessionRepository,
                config,
                FIXED_CLOCK);
    }
}
