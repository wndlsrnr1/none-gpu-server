package meetings.accounts.controller;

import meetings.accounts.controller.model.PasswordResetConfirmRequest;
import meetings.accounts.controller.model.PasswordResetRequest;
import meetings.accounts.service.PasswordResetService;
import meetings.common.controller.RestResponse;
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
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * Test class for PasswordResetController.
 * 
 * <p>
 * This test class contains unit tests for the password reset controller endpoints.
 * It tests the controller's behavior by directly calling controller methods
 * with mocked dependencies.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mockito to mock PasswordResetService</li>
 * <li>Directly tests controller's password reset methods</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates HTTP response status</li>
 * <li>Validates PasswordResetService interactions</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class PasswordResetControllerTest {

    @Mock
    private PasswordResetService passwordResetService;

    @InjectMocks
    private PasswordResetController passwordResetController;

    private String email;
    private String token;
    private String newPassword;
    private PasswordResetRequest passwordResetRequest;
    private PasswordResetConfirmRequest passwordResetConfirmRequest;

    /**
     * Prepares common data used by all test methods.
     * 
     * <p>
     * This method is automatically called before each test method.
     * Initializes basic data needed for tests.
     */
    @BeforeEach
    void setUp() {
        email = "test@example.com";
        token = "testToken123456789";
        newPassword = "newPassword123";
        passwordResetRequest = new PasswordResetRequest(email);
        passwordResetConfirmRequest = new PasswordResetConfirmRequest(token, newPassword);
    }

    /**
     * Tests successful password reset request.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid email request</li>
     * <li><strong>When</strong>: Password reset request endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with correct email, returns 204 No Content</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Response status is 204 No Content</li>
     * <li>PasswordResetService.requestPasswordReset is called once with correct email</li>
     * </ul>
     */
    @Test
    void testRequestPasswordReset_Success() {
        // Given: Valid email request
        doNothing().when(passwordResetService).requestPasswordReset(anyString());

        // When: Request password reset
        ResponseEntity<RestResponse<Void>> response = passwordResetController
                .requestPasswordReset(passwordResetRequest);

        // Then: Verify response and service call
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNotNull();
        verify(passwordResetService, times(1)).requestPasswordReset(email);
    }

    /**
     * Tests successful password reset confirmation.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid token and new password</li>
     * <li><strong>When</strong>: Password reset confirm endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with correct parameters, returns 204 No Content</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Response status is 204 No Content</li>
     * <li>PasswordResetService.confirmPasswordReset is called once with correct token and password</li>
     * </ul>
     */
    @Test
    void testConfirmPasswordReset_Success() {
        // Given: Valid token and new password
        doNothing().when(passwordResetService).confirmPasswordReset(anyString(), anyString());

        // When: Confirm password reset
        ResponseEntity<RestResponse<Void>> response = passwordResetController
                .confirmPasswordReset(passwordResetConfirmRequest);

        // Then: Verify response and service call
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNotNull();
        verify(passwordResetService, times(1)).confirmPasswordReset(token, newPassword);
    }
}
