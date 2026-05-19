package meetings.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * JWT 토큰 설정 정보를 관리하는 클래스 / Configuration class for JWT token settings.
 * 
 * <p>
 * 맥락: JWT 토큰의 비밀키, 수명, 갱신 정책 등 관련 설정 값을 관리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>프로퍼티 파일로부터 JWT 관련 설정 로드</li>
 *   <li>토큰 수명(Duration) 계산 및 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Properties File -> JwtConfig -> JwtTokenProvider
 *
 * <p>
 * 부작용: 설정된 비밀키와 수명에 따라 발행되는 토큰의 유효성이 결정됨
 * 
 * <p>
 * This class manages JWT token-related configuration values such as token
 * lifetimes,
 * signing key, and token rotation policies. Configuration values are loaded
 * from
 * application properties files.
 * 
 * <p>
 * Main settings:
 * <ul>
 * <li>Access token lifetime: 60 minutes (default)</li>
 * <li>Refresh token lifetime: 7 days (default)</li>
 * <li>Token rotation: Enabled by default</li>
 * <li>Blacklist after rotation: Enabled by default</li>
 * </ul>
 */
@Configuration
@Getter
public class JwtConfig {

    /**
     * Secret key used for signing JWT tokens.
     * Should be set via environment variable or application properties.
     */
    @Value("${jwt.secret:your-secret-key-change-this-in-production}")
    private String secret;

    /**
     * Access token lifetime in minutes.
     * Default: 10 minutes
     */
    @Value("${jwt.access-token-lifetime-minutes:60}")
    private Long accessTokenLifetimeMinutes;

    /**
     * Refresh token lifetime in days.
     * Default: 7 days
     */
    @Value("${jwt.refresh-token-lifetime-days:7}")
    private Long refreshTokenLifetimeDays;

    /**
     * Whether to rotate refresh tokens when refreshing access tokens.
     * Default: true
     */
    @Value("${jwt.rotate-refresh-tokens:true}")
    private Boolean rotateRefreshTokens;

    /**
     * Whether to blacklist refresh tokens after rotation.
     * Default: true
     */
    @Value("${jwt.blacklist-after-rotation:true}")
    private Boolean blacklistAfterRotation;

    /**
     * Gets the access token lifetime as a Duration.
     * 
     * @return Access token lifetime as Duration
     */
    public Duration getAccessTokenLifetime() {
        return Duration.ofMinutes(accessTokenLifetimeMinutes);
    }

    /**
     * Gets the refresh token lifetime as a Duration.
     * 
     * @return Refresh token lifetime as Duration
     */
    public Duration getRefreshTokenLifetime() {
        return Duration.ofDays(refreshTokenLifetimeDays);
    }
}
