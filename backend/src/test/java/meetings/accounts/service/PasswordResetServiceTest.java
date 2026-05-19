package meetings.accounts.service;

import meetings.accounts.entity.PasswordResetToken;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.PasswordResetTokenRepository;
import meetings.accounts.repository.UserRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test class for validating business logic of {@link PasswordResetServiceImpl}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the password reset service implementation class.
 * It tests the {@link PasswordResetServiceImpl} class which implements the {@link PasswordResetService} interface.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without a real database</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates both success cases and exception cases</li>
 * </ul>
 * 
 * <p>
 * Test environment:
 * <ul>
 * <li>{@code @ActiveProfiles("test")}: Uses test profile</li>
 * <li>{@code @MockBean}: Replaces repository with Mock object</li>
 * <li>{@code @Autowired}: Injects actual service implementation object (dependencies are replaced with Mocks)</li>
 * <li>{@code @ContextConfiguration}: Registers {@link PasswordResetServiceImpl} implementation class in test context</li>
 * </ul>
 * 
 * <p>
 * Mock objects:
 * <ul>
 * <li>Fake objects that replace real objects</li>
 * <li>Allow pre-defining desired behavior in tests</li>
 * <li>Enable fast testing without real databases or external systems</li>
 * </ul>
 */
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { PasswordResetServiceImpl.class })
@TestPropertySource(properties = { "app.frontend.url=http://localhost:9200" })
public class PasswordResetServiceTest {

    /** User repository Mock object (replaces real database). */
    @MockBean
    private UserRepository userRepository;

    /** Password reset token repository Mock object (replaces real database). */
    @MockBean
    private PasswordResetTokenRepository passwordResetTokenRepository;

    /** Email service Mock object (replaces real email service). */
    @MockBean
    private EmailService emailService;

    /** Password encoder Mock object (replaces real password encoder). */
    @MockBean
    private PasswordEncoder passwordEncoder;

    /** Test target password reset service interface (PasswordResetServiceImpl implementation is injected). */
    @Autowired
    private PasswordResetService passwordResetService;

    /** Test email address. */
    private String email;

    /** Test user entity. */
    private User user;

    /** Test password reset token. */
    private PasswordResetToken resetToken;

    /** Test token string. */
    private String token;

    /** Test new password. */
    private String newPassword;

    /** Test encoded password. */
    private String encodedPassword;

    /**
     * Prepares common data used by all test methods.
     * 
     * <p>
     * This method is automatically called before each test method.
     * Initializes basic data needed for tests.
     */
    @BeforeEach
    public void setUp() {
        email = "test@example.com";
        token = "testToken123456789";
        newPassword = "newPassword123";
        encodedPassword = "$2a$10$encodedPasswordHash";

        user = User.builder()
                .email(email)
                .username("Test User")
                .password("oldPassword")
                .type(UserType.USER)
                .isActive(true)
                .build();

        resetToken = PasswordResetToken.builder()
                .email(email)
                .token(token)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .build();
    }

    /**
     * Tests the successful password reset request case when user exists.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User exists in the system</li>
     * <li><strong>When</strong>: requestPasswordReset() method is called</li>
     * <li><strong>Then</strong>: Token is generated and saved, email is sent</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>UserRepository.findByEmail is called once</li>
     * <li>PasswordResetTokenRepository.save is called once</li>
     * <li>EmailService.sendPasswordResetEmail is called once</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    void testRequestPasswordReset_Success_UserExists() {
        // Given: User exists
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(passwordResetTokenRepository.save(any(PasswordResetToken.class))).thenReturn(resetToken);
        doNothing().when(emailService).sendPasswordResetEmail(anyString(), anyString());

        // When: Request password reset
        assertDoesNotThrow(() -> passwordResetService.requestPasswordReset(email));

        // Then: Verify interactions
        verify(userRepository, times(1)).findByEmail(email);
        verify(passwordResetTokenRepository, times(1)).save(any(PasswordResetToken.class));
        verify(emailService, times(1)).sendPasswordResetEmail(eq(email), anyString());
    }

    /**
     * Tests the successful password reset request case when user does not exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User does not exist in the system</li>
     * <li><strong>When</strong>: requestPasswordReset() method is called</li>
     * <li><strong>Then</strong>: Method returns successfully without error (security: don't reveal user existence)</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>UserRepository.findByEmail is called once</li>
     * <li>PasswordResetTokenRepository.save is not called</li>
     * <li>EmailService.sendPasswordResetEmail is not called</li>
     * <li>No exception is thrown (security requirement)</li>
     * </ul>
     */
    @Test
    void testRequestPasswordReset_Success_UserNotExists() {
        // Given: User does not exist
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        // When: Request password reset
        assertDoesNotThrow(() -> passwordResetService.requestPasswordReset(email));

        // Then: Verify no token creation or email sending (security: don't reveal user existence)
        verify(userRepository, times(1)).findByEmail(email);
        verify(passwordResetTokenRepository, never()).save(any(PasswordResetToken.class));
        verify(emailService, never()).sendPasswordResetEmail(anyString(), anyString());
    }

    /**
     * Tests the successful password reset confirmation case.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid token exists, user exists and is active</li>
     * <li><strong>When</strong>: confirmPasswordReset() method is called</li>
     * <li><strong>Then</strong>: User password is updated, token is marked as used</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>PasswordResetTokenRepository.findByTokenAndIsUsedFalseAndExpiresAtAfter is called once</li>
     * <li>UserRepository.findByEmail is called once</li>
     * <li>PasswordEncoder.encode is called once</li>
     * <li>UserRepository.save is called once (to update password)</li>
     * <li>PasswordResetTokenRepository.save is called once (to mark token as used)</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    void testConfirmPasswordReset_Success() {
        // Given: Valid token, active user
        when(passwordResetTokenRepository.findByTokenAndIsUsedFalseAndExpiresAtAfter(eq(token), any(LocalDateTime.class)))
                .thenReturn(Optional.of(resetToken));
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode(newPassword)).thenReturn(encodedPassword);
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(passwordResetTokenRepository.save(any(PasswordResetToken.class))).thenAnswer(invocation -> {
            PasswordResetToken savedToken = invocation.getArgument(0);
            return savedToken;
        });

        // When: Confirm password reset
        assertDoesNotThrow(() -> passwordResetService.confirmPasswordReset(token, newPassword));

        // Then: Verify password update and token marking
        verify(passwordResetTokenRepository, times(1))
                .findByTokenAndIsUsedFalseAndExpiresAtAfter(eq(token), any(LocalDateTime.class));
        verify(userRepository, times(1)).findByEmail(email);
        verify(passwordEncoder, times(1)).encode(newPassword);
        verify(userRepository, times(1)).save(any(User.class));
        verify(passwordResetTokenRepository, times(1)).save(any(PasswordResetToken.class));
        assertThat(resetToken.getIsUsed()).isTrue();
    }

    /**
     * Tests the exception case when token is invalid.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Invalid token (not found in repository)</li>
     * <li><strong>When</strong>: confirmPasswordReset() method is called</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with BAD_REQUEST error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is BAD_REQUEST</li>
     * <li>UserRepository.findByEmail is not called</li>
     * <li>UserRepository.save is not called</li>
     * </ul>
     */
    @Test
    void testConfirmPasswordReset_InvalidToken() {
        // Given: Invalid token
        when(passwordResetTokenRepository.findByTokenAndIsUsedFalseAndExpiresAtAfter(eq(token), any(LocalDateTime.class)))
                .thenReturn(Optional.empty());

        // When/Then: Confirm password reset should throw exception
        ClientException exception = assertThrows(ClientException.class,
                () -> passwordResetService.confirmPasswordReset(token, newPassword));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        verify(userRepository, never()).findByEmail(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    /**
     * Tests the exception case when token is expired.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Expired token (expiresAt is before current time)</li>
     * <li><strong>When</strong>: confirmPasswordReset() method is called</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with BAD_REQUEST error code</li>
     * </ol>
     * 
     * <p>
     * Note: The repository query already filters expired tokens, so if token is expired,
     * it will not be found, resulting in the same behavior as invalid token.
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is BAD_REQUEST</li>
     * </ul>
     */
    @Test
    void testConfirmPasswordReset_ExpiredToken() {
        // Given: Expired token (repository query filters expired tokens)
        when(passwordResetTokenRepository.findByTokenAndIsUsedFalseAndExpiresAtAfter(eq(token), any(LocalDateTime.class)))
                .thenReturn(Optional.empty());

        // When/Then: Confirm password reset should throw exception
        ClientException exception = assertThrows(ClientException.class,
                () -> passwordResetService.confirmPasswordReset(token, newPassword));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        verify(userRepository, never()).findByEmail(anyString());
    }

    /**
     * Tests the exception case when token is already used.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Already used token (isUsed = true)</li>
     * <li><strong>When</strong>: confirmPasswordReset() method is called</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with BAD_REQUEST error code</li>
     * </ol>
     * 
     * <p>
     * Note: The repository query already filters used tokens (isUsed = false), so if token is used,
     * it will not be found, resulting in the same behavior as invalid token.
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is BAD_REQUEST</li>
     * </ul>
     */
    @Test
    void testConfirmPasswordReset_AlreadyUsedToken() {
        // Given: Already used token (repository query filters used tokens)
        when(passwordResetTokenRepository.findByTokenAndIsUsedFalseAndExpiresAtAfter(eq(token), any(LocalDateTime.class)))
                .thenReturn(Optional.empty());

        // When/Then: Confirm password reset should throw exception
        ClientException exception = assertThrows(ClientException.class,
                () -> passwordResetService.confirmPasswordReset(token, newPassword));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        verify(userRepository, never()).findByEmail(anyString());
    }

    /**
     * Tests the exception case when user is not found.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid token exists, but user does not exist</li>
     * <li><strong>When</strong>: confirmPasswordReset() method is called</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with ACCOUNT_NOT_FOUND error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_NOT_FOUND</li>
     * <li>UserRepository.save is not called</li>
     * </ul>
     */
    @Test
    void testConfirmPasswordReset_UserNotFound() {
        // Given: Valid token, but user does not exist
        when(passwordResetTokenRepository.findByTokenAndIsUsedFalseAndExpiresAtAfter(eq(token), any(LocalDateTime.class)))
                .thenReturn(Optional.of(resetToken));
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        // When/Then: Confirm password reset should throw exception
        ClientException exception = assertThrows(ClientException.class,
                () -> passwordResetService.confirmPasswordReset(token, newPassword));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userRepository, never()).save(any(User.class));
    }

    /**
     * Tests the exception case when user account is not active.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid token exists, user exists but is not active</li>
     * <li><strong>When</strong>: confirmPasswordReset() method is called</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with ACCOUNT_NOT_FOUND error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_NOT_FOUND</li>
     * <li>UserRepository.save is not called</li>
     * </ul>
     */
    @Test
    void testConfirmPasswordReset_InactiveUser() {
        // Given: Valid token, but user is not active
        User inactiveUser = User.builder()
                .email(email)
                .username("Test User")
                .password("oldPassword")
                .type(UserType.USER)
                .isActive(false)
                .build();

        when(passwordResetTokenRepository.findByTokenAndIsUsedFalseAndExpiresAtAfter(eq(token), any(LocalDateTime.class)))
                .thenReturn(Optional.of(resetToken));
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(inactiveUser));

        // When/Then: Confirm password reset should throw exception
        ClientException exception = assertThrows(ClientException.class,
                () -> passwordResetService.confirmPasswordReset(token, newPassword));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userRepository, never()).save(any(User.class));
    }
}
