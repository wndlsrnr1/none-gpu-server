package meetings.stt.externalgrant;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class ExternalSttGrantTokenCodecTest {

    private static final String TOKEN_SECRET = "test-external-stt-token-secret-key-32-bytes";
    private static final String INTROSPECTION_SECRET = "test-introspection-secret";

    @Test
    void decode_returnsActiveClaimsForRealtimeToken() {
        Clock clock = Clock.fixed(Instant.parse("2026-05-04T00:00:00Z"), ZoneOffset.UTC);
        ExternalSttGrantTokenCodec codec = new ExternalSttGrantTokenCodec(config(), clock);

        ExternalSttGrantIssueDto grant = codec.issueRealtimeGrant(100L, Instant.parse("2026-05-04T00:10:00Z"));

        ExternalSttGrantIntrospectionDto result = codec.introspect(grant.getExternalSttToken());

        assertThat(result.isActive()).isTrue();
        assertThat(result.getScope()).isEqualTo("stt:realtime");
        assertThat(result.getSessionId()).isEqualTo(100L);
        assertThat(result.getMinutesAsyncJobId()).isNull();
        assertThat(result.getExpiresAt()).isEqualTo(Instant.parse("2026-05-04T00:10:00Z"));
    }

    @Test
    void decode_returnsInactiveForExpiredToken() {
        Clock issueClock = Clock.fixed(Instant.parse("2026-05-04T00:00:00Z"), ZoneOffset.UTC);
        ExternalSttGrantTokenCodec issuer = new ExternalSttGrantTokenCodec(config(), issueClock);
        ExternalSttGrantIssueDto grant = issuer.issueRealtimeGrant(100L, Instant.parse("2026-05-04T00:01:00Z"));

        Clock verificationClock = Clock.fixed(Instant.parse("2026-05-04T00:02:00Z"), ZoneOffset.UTC);
        ExternalSttGrantTokenCodec verifier = new ExternalSttGrantTokenCodec(config(), verificationClock);

        ExternalSttGrantIntrospectionDto result = verifier.introspect(grant.getExternalSttToken());

        assertThat(result.isActive()).isFalse();
    }

    @Test
    void decode_returnsInactiveForDifferentSecret() {
        Clock clock = Clock.fixed(Instant.parse("2026-05-04T00:00:00Z"), ZoneOffset.UTC);
        ExternalSttGrantTokenCodec issuer = new ExternalSttGrantTokenCodec(config(), clock);
        ExternalSttGrantIssueDto grant = issuer.issueAsyncGrant(
                300L,
                100L,
                Instant.parse("2026-05-04T00:15:00Z"));

        ExternalSttGrantConfig wrongConfig = new ExternalSttGrantConfig(
                "different-external-stt-token-secret-key-32-bytes",
                INTROSPECTION_SECRET,
                10L,
                15L);
        ExternalSttGrantTokenCodec verifier = new ExternalSttGrantTokenCodec(wrongConfig, clock);

        ExternalSttGrantIntrospectionDto result = verifier.introspect(grant.getExternalSttToken());

        assertThat(result.isActive()).isFalse();
    }

    @Test
    void decode_returnsInactiveForWrongAudience() {
        Clock clock = Clock.fixed(Instant.parse("2026-05-04T00:00:00Z"), ZoneOffset.UTC);
        ExternalSttGrantTokenCodec verifier = new ExternalSttGrantTokenCodec(config(), clock);
        String token = tokenWith("stt:realtime", "async-stt");

        ExternalSttGrantIntrospectionDto result = verifier.introspect(token);

        assertThat(result.isActive()).isFalse();
    }

    @Test
    void decode_returnsInactiveForWrongScope() {
        Clock clock = Clock.fixed(Instant.parse("2026-05-04T00:00:00Z"), ZoneOffset.UTC);
        ExternalSttGrantTokenCodec verifier = new ExternalSttGrantTokenCodec(config(), clock);
        String token = tokenWith("stt:callback", "realtime-stt");

        ExternalSttGrantIntrospectionDto result = verifier.introspect(token);

        assertThat(result.isActive()).isFalse();
    }

    private ExternalSttGrantConfig config() {
        return new ExternalSttGrantConfig(TOKEN_SECRET, INTROSPECTION_SECRET, 10L, 15L);
    }

    private String tokenWith(String scope, String audience) {
        Instant issuedAt = Instant.parse("2026-05-04T00:00:00Z");
        Instant expiresAt = Instant.parse("2026-05-04T00:10:00Z");
        return Jwts.builder()
                .setId("test-jti")
                .setAudience(audience)
                .claim("token_use", "external_stt")
                .claim("scope", scope)
                .claim("sessionId", 100L)
                .setIssuedAt(Date.from(issuedAt))
                .setExpiration(Date.from(expiresAt))
                .signWith(Keys.hmacShaKeyFor(TOKEN_SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
    }
}
