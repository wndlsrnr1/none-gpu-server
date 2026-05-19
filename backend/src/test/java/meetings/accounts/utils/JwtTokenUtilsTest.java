package meetings.accounts.utils;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Test class for validating token extraction logic of {@link JwtTokenUtils}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the JWT token utility
 * class.
 * It tests token extraction from HTTP request headers.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without real HTTP requests</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates both success cases and edge cases</li>
 * </ul>
 * 
 * <p>
 * Test environment:
 * <ul>
 * <li>Mock HttpServletRequest objects to simulate different header
 * scenarios</li>
 * <li>Pure function testing without Spring context</li>
 * </ul>
 */
class JwtTokenUtilsTest {

    /**
     * Tests the successful access token extraction case.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: HTTP request with valid Bearer token in
     * Authorization header</li>
     * <li><strong>When</strong>: Call extractAccessToken() method</li>
     * <li><strong>Then</strong>: Verify that access token is extracted
     * correctly</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Returned token matches the token in header (without "Bearer "
     * prefix)</li>
     * <li>Returned token is not null</li>
     * </ul>
     */
    @Test
    void testExtractAccessToken_Success() {
        // Given: HTTP request with valid Bearer token
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer test-access-token-123");

        // When: Extract access token
        String token = JwtTokenUtils.extractAccessToken(request);

        // Then: Verify token extraction
        assertThat(token).isEqualTo("test-access-token-123");
    }

    /**
     * Tests the case when Authorization header is missing.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: HTTP request without Authorization header</li>
     * <li><strong>When</strong>: Call extractAccessToken() method</li>
     * <li><strong>Then</strong>: Verify that null is returned</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Returned value is null</li>
     * </ul>
     */
    @Test
    void testExtractAccessToken_MissingHeader() {
        // Given: HTTP request without Authorization header
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn(null);

        // When: Extract access token
        String token = JwtTokenUtils.extractAccessToken(request);

        // Then: Verify null is returned
        assertThat(token).isNull();
    }

    /**
     * Tests the case when Authorization header does not have Bearer prefix.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: HTTP request with Authorization header without
     * Bearer prefix</li>
     * <li><strong>When</strong>: Call extractAccessToken() method</li>
     * <li><strong>Then</strong>: Verify that null is returned</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Returned value is null</li>
     * </ul>
     */
    @Test
    void testExtractAccessToken_NoBearerPrefix() {
        // Given: HTTP request with Authorization header without Bearer prefix
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn("InvalidFormat token123");

        // When: Extract access token
        String token = JwtTokenUtils.extractAccessToken(request);

        // Then: Verify null is returned
        assertThat(token).isNull();
    }

    /**
     * Tests the case when Authorization header has only Bearer prefix without
     * token.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: HTTP request with Authorization header containing
     * only "Bearer "</li>
     * <li><strong>When</strong>: Call extractAccessToken() method</li>
     * <li><strong>Then</strong>: Verify that empty string is returned</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Returned value is empty string</li>
     * </ul>
     */
    @Test
    void testExtractAccessToken_EmptyToken() {
        // Given: HTTP request with Authorization header containing only Bearer prefix
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer ");

        // When: Extract access token
        String token = JwtTokenUtils.extractAccessToken(request);

        // Then: Verify empty string is returned
        assertThat(token).isEmpty();
    }

    /**
     * Tests the successful refresh token extraction case from X-Refresh-Token
     * header (preferred).
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: HTTP request with valid Refresh token in
     * X-Refresh-Token header</li>
     * <li><strong>When</strong>: Call extractRefreshToken() method</li>
     * <li><strong>Then</strong>: Verify that refresh token is extracted
     * correctly from X-Refresh-Token header</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Returned token matches the token in X-Refresh-Token header</li>
     * <li>Returned token is not null</li>
     * <li>X-Refresh-Token header takes priority over Authorization header</li>
     * </ul>
     */
    @Test
    void testExtractRefreshToken_FromXRefreshTokenHeader() {
        // Given: HTTP request with valid Refresh token in X-Refresh-Token header
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Refresh-Token")).thenReturn("test-refresh-token-456");
        when(request.getHeader("Authorization")).thenReturn(null);

        // When: Extract refresh token
        String token = JwtTokenUtils.extractRefreshToken(request);

        // Then: Verify token extraction from X-Refresh-Token header
        assertThat(token).isEqualTo("test-refresh-token-456");
    }

    /**
     * Tests the successful refresh token extraction case from Authorization header
     * (backward compatibility).
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: HTTP request with valid Refresh token in
     * Authorization header (no X-Refresh-Token header)</li>
     * <li><strong>When</strong>: Call extractRefreshToken() method</li>
     * <li><strong>Then</strong>: Verify that refresh token is extracted
     * correctly from Authorization header</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Returned token matches the token in header (without "Refresh "
     * prefix)</li>
     * <li>Returned token is not null</li>
     * <li>Authorization header is used when X-Refresh-Token is not present</li>
     * </ul>
     */
    @Test
    void testExtractRefreshToken_FromAuthorizationHeader() {
        // Given: HTTP request with valid Refresh token in Authorization header
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Refresh-Token")).thenReturn(null);
        when(request.getHeader("Authorization")).thenReturn("Refresh test-refresh-token-456");

        // When: Extract refresh token
        String token = JwtTokenUtils.extractRefreshToken(request);

        // Then: Verify token extraction from Authorization header
        assertThat(token).isEqualTo("test-refresh-token-456");
    }

    /**
     * Tests that X-Refresh-Token header takes priority over Authorization header.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: HTTP request with both X-Refresh-Token and
     * Authorization header</li>
     * <li><strong>When</strong>: Call extractRefreshToken() method</li>
     * <li><strong>Then</strong>: Verify that token from X-Refresh-Token header is
     * returned</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>X-Refresh-Token header value is returned (priority)</li>
     * <li>Authorization header value is ignored when X-Refresh-Token exists</li>
     * </ul>
     */
    @Test
    void testExtractRefreshToken_XRefreshTokenTakesPriority() {
        // Given: HTTP request with both X-Refresh-Token and Authorization header
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Refresh-Token")).thenReturn("token-from-x-header");
        when(request.getHeader("Authorization")).thenReturn("Refresh token-from-auth-header");

        // When: Extract refresh token
        String token = JwtTokenUtils.extractRefreshToken(request);

        // Then: Verify X-Refresh-Token header takes priority
        assertThat(token).isEqualTo("token-from-x-header");
    }

    /**
     * Tests the case when X-Refresh-Token header contains only whitespace.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: HTTP request with blank X-Refresh-Token
     * header</li>
     * <li><strong>When</strong>: Call extractRefreshToken() method</li>
     * <li><strong>Then</strong>: Verify that Authorization header is checked as
     * fallback</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Blank X-Refresh-Token header is treated as missing</li>
     * <li>Authorization header is checked as fallback</li>
     * </ul>
     */
    @Test
    void testExtractRefreshToken_BlankXRefreshTokenFallsBackToAuthorization() {
        // Given: HTTP request with blank X-Refresh-Token header
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Refresh-Token")).thenReturn("   ");
        when(request.getHeader("Authorization")).thenReturn("Refresh token-from-auth-header");

        // When: Extract refresh token
        String token = JwtTokenUtils.extractRefreshToken(request);

        // Then: Verify fallback to Authorization header
        assertThat(token).isEqualTo("token-from-auth-header");
    }

    /**
     * Tests the case when Authorization header is missing for refresh token.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: HTTP request without Authorization header</li>
     * <li><strong>When</strong>: Call extractRefreshToken() method</li>
     * <li><strong>Then</strong>: Verify that null is returned</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Returned value is null</li>
     * </ul>
     */
    @Test
    void testExtractRefreshToken_MissingHeader() {
        // Given: HTTP request without Authorization header
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn(null);

        // When: Extract refresh token
        String token = JwtTokenUtils.extractRefreshToken(request);

        // Then: Verify null is returned
        assertThat(token).isNull();
    }

    /**
     * Tests the case when Authorization header does not have Refresh prefix.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: HTTP request with Authorization header without
     * Refresh prefix</li>
     * <li><strong>When</strong>: Call extractRefreshToken() method</li>
     * <li><strong>Then</strong>: Verify that null is returned</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Returned value is null</li>
     * </ul>
     */
    @Test
    void testExtractRefreshToken_NoRefreshPrefix() {
        // Given: HTTP request with Authorization header without Refresh prefix
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer token123");

        // When: Extract refresh token
        String token = JwtTokenUtils.extractRefreshToken(request);

        // Then: Verify null is returned
        assertThat(token).isNull();
    }

    /**
     * Tests the case when Authorization header has only Refresh prefix without
     * token.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: HTTP request with Authorization header containing
     * only "Refresh "</li>
     * <li><strong>When</strong>: Call extractRefreshToken() method</li>
     * <li><strong>Then</strong>: Verify that empty string is returned</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Returned value is empty string</li>
     * </ul>
     */
    @Test
    void testExtractRefreshToken_EmptyToken() {
        // Given: HTTP request with Authorization header containing only Refresh prefix
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn("Refresh ");

        // When: Extract refresh token
        String token = JwtTokenUtils.extractRefreshToken(request);

        // Then: Verify empty string is returned
        assertThat(token).isEmpty();
    }
}
