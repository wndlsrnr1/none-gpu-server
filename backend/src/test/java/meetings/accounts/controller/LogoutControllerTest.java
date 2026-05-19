package meetings.accounts.controller;

import jakarta.servlet.http.HttpServletRequest;
import meetings.accounts.service.LogoutService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Test class for LogoutController.
 * 
 * <p>
 * This test class contains unit tests for the logout endpoint.
 * It tests the controller's behavior by directly calling controller methods
 * with mocked dependencies.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mockito to mock HttpServletRequest and LogoutService</li>
 * <li>Directly tests controller's logout method</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates HTTP response status</li>
 * <li>Validates LogoutService interactions</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class LogoutControllerTest {

    @Mock
    private LogoutService logoutService;

    @Mock
    private HttpServletRequest httpRequest;

    @InjectMocks
    private LogoutController logoutController;

    private String validRefreshToken;

    @BeforeEach
    void setUp() {
        validRefreshToken = "valid-refresh-token-123";
    }

    /**
     * Tests successful logout with refresh token.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid refresh token in Authorization header</li>
     * <li><strong>When</strong>: Logout endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with refresh token, returns 200 OK</li>
     * </ol>
     */
    @Test
    void testLogout_WithRefreshToken_Success() {
        // Given
        givenRefreshTokenHeaders(null, "Refresh " + validRefreshToken);

        // When
        ResponseEntity<Void> response = logoutController.logout(httpRequest);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(logoutService, times(1)).logout(validRefreshToken);
    }

    /**
     * Tests logout without refresh token.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: No refresh token in Authorization header</li>
     * <li><strong>When</strong>: Logout endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with null, returns 200 OK</li>
     * </ol>
     */
    @Test
    void testLogout_WithoutRefreshToken_Success() {
        // Given
        givenRefreshTokenHeaders(null, null);

        // When
        ResponseEntity<Void> response = logoutController.logout(httpRequest);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(logoutService, times(1)).logout(null);
    }

    /**
     * Tests logout with access token only (no refresh token).
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Only access token (Bearer) in Authorization header</li>
     * <li><strong>When</strong>: Logout endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with null, returns 200 OK</li>
     * </ol>
     */
    @Test
    void testLogout_WithAccessTokenOnly_Success() {
        // Given
        givenRefreshTokenHeaders(null, "Bearer access-token-123");

        // When
        ResponseEntity<Void> response = logoutController.logout(httpRequest);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(logoutService, times(1)).logout(null);
    }

    /**
     * Tests logout with empty refresh token.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Empty refresh token in Authorization header</li>
     * <li><strong>When</strong>: Logout endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with empty string, returns 200 OK</li>
     * </ol>
     */
    @Test
    void testLogout_WithEmptyRefreshToken_Success() {
        // Given
        givenRefreshTokenHeaders(null, "Refresh ");

        // When
        ResponseEntity<Void> response = logoutController.logout(httpRequest);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(logoutService, times(1)).logout("");
    }

    private void givenRefreshTokenHeaders(String refreshTokenHeader, String authorizationHeader) {
        when(httpRequest.getHeader("X-Refresh-Token")).thenReturn(refreshTokenHeader);
        when(httpRequest.getHeader("Authorization")).thenReturn(authorizationHeader);
    }
}
