package meetings.accounts.filter;

import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import meetings.accounts.service.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Test class for validating JWT authentication filter logic.
 * 
 * <p>
 * This test class contains unit tests for the JWT authentication filter.
 * It tests the filter's behavior by directly calling the filter's
 * doFilterInternal
 * method with mocked dependencies.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mockito to mock HttpServletRequest, HttpServletResponse,
 * FilterChain, and TokenService</li>
 * <li>Directly tests filter's doFilterInternal method</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates SecurityContext to verify authentication is properly set</li>
 * <li>Validates TokenService interactions to verify filter behavior</li>
 * </ul>
 * 
 * <p>
 * Test environment:
 * <ul>
 * <li>{@code @ExtendWith(MockitoExtension.class)}: Enables Mockito support</li>
 * <li>{@code @Mock}: Creates mock objects for dependencies</li>
 * <li>{@code @InjectMocks}: Injects mocks into filter</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    private static final String NEW_ACCESS_TOKEN_HEADER = "X-New-Access-Token";

    @Mock
    private TokenService tokenService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private jakarta.servlet.FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private String validAccessToken;
    private String validRefreshToken;
    private String expiredAccessToken;

    /**
     * Prepares common data used by all test methods.
     * 
     * <p>
     * This method is automatically called before each test method.
     * Initializes tokens and clears SecurityContext for each test.
     */
    @BeforeEach
    void setUp() {
        // Clear SecurityContext before each test
        SecurityContextHolder.clearContext();

        validAccessToken = "valid-access-token-123";
        validRefreshToken = "valid-refresh-token-456";
        expiredAccessToken = "expired-access-token-789";
    }

    /**
     * Tests the successful authentication case with valid access token.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid access token in Authorization header, token
     * is not blacklisted</li>
     * <li><strong>When</strong>: Filter processes request</li>
     * <li><strong>Then</strong>: Verify that SecurityContext contains
     * Authentication with correct user</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>SecurityContext contains Authentication object</li>
     * <li>Authentication principal username matches token claims subject</li>
     * <li>TokenService.validateToken is called</li>
     * <li>TokenService.isTokenBlacklisted is called</li>
     * </ul>
     */
    @Test
    void testAuthentication_ValidAccessToken() throws Exception {
        // Given: Valid access token that is not blacklisted
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn("user@example.com");

        when(request.getHeader("Authorization")).thenReturn("Bearer " + validAccessToken);
        when(tokenService.validateToken(validAccessToken)).thenReturn(claims);
        when(tokenService.isTokenBlacklisted(validAccessToken)).thenReturn(false);
        doNothing().when(filterChain).doFilter(request, response);

        // When: Filter processes request
        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        // Then: Verify SecurityContext contains authentication
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getName()).isEqualTo("user@example.com");

        // Verify token service interactions
        verify(tokenService, times(1)).validateToken(validAccessToken);
        verify(tokenService, times(1)).isTokenBlacklisted(validAccessToken);
        verify(filterChain, times(1)).doFilter(request, response);
    }

    /**
     * Tests the case when access token is blacklisted.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid access token that is blacklisted</li>
     * <li><strong>When</strong>: Filter processes request</li>
     * <li><strong>Then</strong>: Verify that SecurityContext does NOT contain
     * authentication</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>TokenService.validateToken is called</li>
     * <li>TokenService.isTokenBlacklisted returns true</li>
     * <li>SecurityContext remains unauthenticated (no Authentication set)</li>
     * </ul>
     */
    @Test
    void testAuthentication_BlacklistedToken() throws Exception {
        // Given: Valid token that is blacklisted
        // Note: Claims object is needed for validateToken return, but getSubject()
        // is never called because token is blacklisted (Authentication is not created)
        Claims claims = mock(Claims.class);

        when(request.getHeader("Authorization")).thenReturn("Bearer " + validAccessToken);
        when(tokenService.validateToken(validAccessToken)).thenReturn(claims);
        when(tokenService.isTokenBlacklisted(validAccessToken)).thenReturn(true);
        doNothing().when(filterChain).doFilter(request, response);

        // When: Filter processes request
        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        // Then: Verify SecurityContext is NOT authenticated
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNull();

        // Verify token service interactions
        verify(tokenService, times(1)).validateToken(validAccessToken);
        verify(tokenService, times(1)).isTokenBlacklisted(validAccessToken);
        verify(filterChain, times(1)).doFilter(request, response);
    }

    /**
     * Tests the automatic token refresh flow when access token is expired and
     * refresh token is available in X-Refresh-Token header (preferred method).
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Expired access token (Bearer) that throws
     * exception, valid refresh token in X-Refresh-Token header</li>
     * <li><strong>When</strong>: Filter processes request</li>
     * <li><strong>Then</strong>: Verify that new access token is issued, set in
     * response header, and user is authenticated</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>TokenService.validateToken throws exception for expired Bearer token</li>
     * <li>Filter extracts Refresh token from X-Refresh-Token header</li>
     * <li>TokenService.issueAccessFromRefresh is called</li>
     * <li>X-New-Access-Token header is set in response</li>
     * <li>SecurityContext contains Authentication with new token</li>
     * </ul>
     */
    @Test
    void testAuthentication_TokenRefresh_WithXRefreshTokenHeader() throws Exception {
        // Given: Expired access token that throws exception
        // Filter will try to extract Refresh token from X-Refresh-Token header after
        // Bearer token fails
        String newAccessToken = "new-access-token-999";
        Map<String, String> tokens = new HashMap<>();
        tokens.put("access", newAccessToken);

        Claims newClaims = mock(Claims.class);
        when(newClaims.getSubject()).thenReturn("user@example.com");

        // Authorization header contains Bearer token, X-Refresh-Token header contains
        // refresh token
        when(request.getHeader("Authorization")).thenReturn("Bearer " + expiredAccessToken);
        when(request.getHeader("X-Refresh-Token")).thenReturn(validRefreshToken);

        when(tokenService.validateToken(expiredAccessToken))
                .thenThrow(new IllegalArgumentException("Token expired"));
        when(tokenService.issueAccessFromRefresh(validRefreshToken)).thenReturn(tokens);
        when(tokenService.validateToken(newAccessToken)).thenReturn(newClaims);
        doNothing().when(filterChain).doFilter(request, response);

        // When: Filter processes request with expired Bearer token
        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        // Then: Verify refresh flow was executed
        verify(tokenService, times(1)).validateToken(expiredAccessToken);
        verify(tokenService, times(1)).issueAccessFromRefresh(validRefreshToken);
        verify(tokenService, times(1)).validateToken(newAccessToken);
        verify(response).setHeader(NEW_ACCESS_TOKEN_HEADER, newAccessToken);

        // Verify SecurityContext contains authentication with new token
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getName()).isEqualTo("user@example.com");

        verify(filterChain, times(1)).doFilter(request, response);
    }

    /**
     * Tests the automatic token refresh flow when access token is expired and
     * refresh token is available in Authorization header (backward compatibility).
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Expired access token (Bearer) that throws
     * exception, valid refresh token in Authorization header with Refresh
     * prefix</li>
     * <li><strong>When</strong>: Filter processes request</li>
     * <li><strong>Then</strong>: Verify that new access token is issued, set in
     * response header, and user is authenticated</li>
     * </ol>
     * 
     * <p>
     * Note: This test verifies backward compatibility with the old
     * Authorization: Refresh format when X-Refresh-Token header is not present.
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>TokenService.validateToken throws exception for expired Bearer token</li>
     * <li>Filter extracts Refresh token from Authorization header</li>
     * <li>TokenService.issueAccessFromRefresh is called</li>
     * <li>X-New-Access-Token header is set in response</li>
     * <li>SecurityContext contains Authentication with new token</li>
     * </ul>
     */
    @Test
    void testAuthentication_TokenRefresh_WithAuthorizationHeader() throws Exception {
        // Given: Expired access token that throws exception
        // Filter will try to extract Refresh token from Authorization header after
        // Bearer token fails
        String newAccessToken = "new-access-token-999";
        Map<String, String> tokens = new HashMap<>();
        tokens.put("access", newAccessToken);

        Claims newClaims = mock(Claims.class);
        when(newClaims.getSubject()).thenReturn("user@example.com");

        // Authorization header contains Bearer token first, then Refresh token when
        // checked again
        // X-Refresh-Token header is not present (falls back to Authorization header)
        when(request.getHeader("Authorization"))
                .thenReturn("Bearer " + expiredAccessToken) // First call: extractAccessToken
                .thenReturn("Refresh " + validRefreshToken); // Second call: extractRefreshToken
        when(request.getHeader("X-Refresh-Token")).thenReturn(null);

        when(tokenService.validateToken(expiredAccessToken))
                .thenThrow(new IllegalArgumentException("Token expired"));
        when(tokenService.issueAccessFromRefresh(validRefreshToken)).thenReturn(tokens);
        when(tokenService.validateToken(newAccessToken)).thenReturn(newClaims);
        doNothing().when(filterChain).doFilter(request, response);

        // When: Filter processes request with expired Bearer token
        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        // Then: Verify refresh flow was executed
        verify(tokenService, times(1)).validateToken(expiredAccessToken);
        verify(tokenService, times(1)).issueAccessFromRefresh(validRefreshToken);
        verify(tokenService, times(1)).validateToken(newAccessToken);
        verify(response).setHeader(NEW_ACCESS_TOKEN_HEADER, newAccessToken);

        // Verify SecurityContext contains authentication with new token
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getName()).isEqualTo("user@example.com");

        verify(filterChain, times(1)).doFilter(request, response);
    }

    /**
     * Tests the case when no token is provided in request.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: HTTP request without Authorization header</li>
     * <li><strong>When</strong>: Filter processes request</li>
     * <li><strong>Then</strong>: Verify that request continues without
     * authentication</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>TokenService methods are not called</li>
     * <li>SecurityContext remains unauthenticated</li>
     * <li>Request is processed normally (filterChain called)</li>
     * </ul>
     */
    @Test
    void testAuthentication_NoToken() throws Exception {
        // Given: Request without Authorization header
        when(request.getHeader("Authorization")).thenReturn(null);
        doNothing().when(filterChain).doFilter(request, response);

        // When: Filter processes request
        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        // Then: Verify SecurityContext is NOT authenticated
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNull();

        // Verify token service is not called
        verify(tokenService, never()).validateToken(anyString());
        verify(tokenService, never()).isTokenBlacklisted(anyString());
        verify(filterChain, times(1)).doFilter(request, response);
    }

    /**
     * Tests that filter chain continues even when token validation fails.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Invalid access token that throws exception, no
     * refresh token</li>
     * <li><strong>When</strong>: Filter processes request</li>
     * <li><strong>Then</strong>: Verify that SecurityContext is cleared and request
     * continues</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>TokenService.validateToken throws exception</li>
     * <li>SecurityContext is cleared (no Authentication)</li>
     * <li>Request is still processed (filterChain called)</li>
     * </ul>
     */
    @Test
    void testAuthentication_InvalidToken() throws Exception {
        // Given: Invalid access token
        String invalidToken = "invalid-token";
        when(request.getHeader("Authorization"))
                .thenReturn("Bearer " + invalidToken) // First call: extractAccessToken
                .thenReturn(null); // Second call: extractRefreshToken (no refresh token)
        when(tokenService.validateToken(invalidToken))
                .thenThrow(new IllegalArgumentException("Invalid token"));
        doNothing().when(filterChain).doFilter(request, response);

        // When: Filter processes request
        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        // Then: Verify SecurityContext is cleared (no authentication)
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNull();

        // Verify token service was called and exception was handled gracefully
        verify(tokenService, times(1)).validateToken(invalidToken);
        // No refresh token in header, so refresh should not be attempted
        verify(tokenService, never()).issueAccessFromRefresh(anyString());
        verify(filterChain, times(1)).doFilter(request, response);
    }
}
