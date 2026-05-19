package meetings.accounts.service;

import io.jsonwebtoken.Claims;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.TokenBlacklistRepository;
import meetings.accounts.repository.UserRepository;
import meetings.config.JwtConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Test class for validating token issuance and refresh behavior of {@link TokenServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
class TokenServiceImplTest {

    @Mock
    private TokenBlacklistRepository tokenBlacklistRepository;

    @Mock
    private UserRepository userRepository;

    private TokenServiceImpl tokenService;

    private User currentUser;

    @BeforeEach
    void setUp() {
        JwtConfig jwtConfig = new JwtConfig();
        ReflectionTestUtils.setField(jwtConfig, "secret", "test-secret-key-for-jwt-refresh-role-check");
        ReflectionTestUtils.setField(jwtConfig, "accessTokenLifetimeMinutes", 60L);
        ReflectionTestUtils.setField(jwtConfig, "refreshTokenLifetimeDays", 7L);
        ReflectionTestUtils.setField(jwtConfig, "rotateRefreshTokens", true);
        ReflectionTestUtils.setField(jwtConfig, "blacklistAfterRotation", true);

        tokenService = new TokenServiceImpl(jwtConfig, tokenBlacklistRepository, userRepository);

        currentUser = User.builder()
                .email("user@example.com")
                .username("Regular User")
                .password("encodedPassword")
                .type(UserType.USER)
                .isActive(true)
                .build();
        currentUser.setId(1L);
    }

    /**
     * Tests that refresh-token based access issuance uses the current database role.
     */
    @Test
    void testIssueAccessFromRefresh_UsesCurrentUserType() {
        // Given: Existing refresh token was issued when the user was an admin
        User previousAdmin = User.builder()
                .email("user@example.com")
                .username("Previous Admin")
                .password("encodedPassword")
                .type(UserType.ADMIN)
                .isActive(true)
                .build();
        previousAdmin.setId(1L);
        Map<String, String> previousTokens = tokenService.issueTokensForUser(previousAdmin);
        String refreshToken = previousTokens.get("refresh");

        when(tokenBlacklistRepository.isBlacklisted(refreshToken)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(currentUser));

        // When: A new access token is issued from the old refresh token
        Map<String, String> refreshedTokens = tokenService.issueAccessFromRefresh(refreshToken);

        // Then: The new access token uses the current regular user role
        Claims refreshedClaims = tokenService.validateToken(refreshedTokens.get("access"));
        assertThat(refreshedClaims.get("type", String.class)).isEqualTo(UserType.USER.name());
        assertThat(refreshedClaims.getSubject()).isEqualTo("user@example.com");
    }
}
