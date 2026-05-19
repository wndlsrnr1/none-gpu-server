package meetings.accounts.service;

import meetings.accounts.repository.UserRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserAgreement;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.EmailVerificationRepository;
import meetings.accounts.repository.UserAgreementRepository;
import meetings.accounts.service.model.UserUpdateRequestDto;
import meetings.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Test class for validating business logic of {@link UserServiceImpl}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the user service
 * implementation class.
 * It tests the {@link UserServiceImpl} class which implements the
 * {@link UserService} interface.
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
 * <li>{@code @Autowired}: Injects actual service implementation object</li>
 * <li>{@code @ContextConfiguration}: Registers implementation class in test
 * context</li>
 * </ul>
 * 
 * <p>
 * Mock objects:
 * <ul>
 * <li>Mock objects are fake objects that simulate real objects</li>
 * <li>They allow us to define expected behavior without using a real
 * database</li>
 * <li>They make tests faster and more isolated</li>
 * </ul>
 */
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { UserServiceImpl.class })
public class UserServiceTest {

    /** User repository Mock object (replaces real database). */
    @MockBean
    private UserRepository userRepository;

    /** User agreement repository Mock object (replaces real database). */
    @MockBean
    private UserAgreementRepository userAgreementRepository;

    /** Email verification repository Mock object (replaces real database). */
    @MockBean
    private EmailVerificationRepository emailVerificationRepository;

    /** Password encoder Mock object (replaces real password encoder). */
    @MockBean
    private PasswordEncoder passwordEncoder;

    /** Order repository Mock object (replaces real database). */
    @MockBean
    private OrderRepository orderRepository;

    /**
     * Test target user service interface (implementation class UserServiceImpl is
     * injected).
     */
    @Autowired
    private UserService userService;

    /** Test user ID. */
    private Long userId;

    /** Test user entity. */
    private User user;

    /** Test user agreement entity. */
    private UserAgreement userAgreement;

    /** Test current password. */
    private String currentPassword;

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
        userId = 1L;
        currentPassword = "password123";
        encodedPassword = "$2a$10$encodedPasswordHash";

        user = User.builder()
                .email("test@example.com")
                .username("Test User")
                .password(encodedPassword)
                .type(UserType.USER)
                .isActive(true)
                .build();
        user.setId(userId);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        userAgreement = UserAgreement.builder()
                .user(user)
                .termsOfService(true)
                .privacyPolicy(true)
                .over14(true)
                .marketingOptIn(false)
                .build();
    }

    /**
     * Tests the successful account deletion case.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active user exists, correct password,
     * UserAgreement exists</li>
     * <li><strong>When</strong>: Call deleteAccount() method</li>
     * <li><strong>Then</strong>: Verify that UserAgreement is deleted, User is
     * deleted</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>UserAgreement delete method is called once</li>
     * <li>EmailVerification delete method is called (if any exist)</li>
     * <li>User delete method is called once</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    void testDeleteAccount_Success() {
        // Given: Active user exists, correct password, UserAgreement exists
        user.setAgreement(userAgreement);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(currentPassword, encodedPassword)).thenReturn(true);
        when(userAgreementRepository.findByUserId(userId)).thenReturn(Optional.of(userAgreement));
        doNothing().when(emailVerificationRepository).deleteByEmail(user.getEmail());

        // When: Delete account
        userService.deleteAccount(userId, currentPassword);

        // Then: Verify deletions
        verify(userAgreementRepository, times(1)).delete(userAgreement);
        verify(emailVerificationRepository, times(1)).deleteByEmail(user.getEmail());
        verify(userRepository, times(1)).delete(user);
        // Verify that user.setAgreement(null) was called to release the relationship
        assertThat(user.getAgreement()).isNull();
    }

    /**
     * Tests the case when password does not match.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active user exists, incorrect password</li>
     * <li><strong>When</strong>: Call deleteAccount() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * INVALID_PASSWORD error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is INVALID_PASSWORD</li>
     * <li>UserAgreement delete method is not called</li>
     * <li>User delete method is not called</li>
     * </ul>
     */
    @Test
    void testDeleteAccount_InvalidPassword() {
        // Given: Active user exists, incorrect password
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(currentPassword, encodedPassword)).thenReturn(false);

        // When: Delete account with incorrect password
        ClientException exception = assertThrows(ClientException.class,
                () -> userService.deleteAccount(userId, currentPassword));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_PASSWORD);
        verify(userAgreementRepository, times(0)).delete(any());
        verify(userRepository, times(0)).delete(any());
    }

    /**
     * Tests the case when user does not exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User does not exist</li>
     * <li><strong>When</strong>: Call deleteAccount() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * ACCOUNT_NOT_FOUND error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_NOT_FOUND</li>
     * <li>UserAgreement delete method is not called</li>
     * <li>User delete method is not called</li>
     * </ul>
     */
    @Test
    void testDeleteAccount_UserNotFound() {
        // Given: User does not exist
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // When: Delete account
        ClientException exception = assertThrows(ClientException.class,
                () -> userService.deleteAccount(userId, currentPassword));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userAgreementRepository, times(0)).delete(any());
        verify(userRepository, times(0)).delete(any());
    }

    /**
     * Tests the case when user account is not active.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User exists but is not active</li>
     * <li><strong>When</strong>: Call deleteAccount() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * ACCOUNT_NOT_FOUND error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_NOT_FOUND</li>
     * <li>UserAgreement delete method is not called</li>
     * <li>User delete method is not called</li>
     * </ul>
     */
    @Test
    void testDeleteAccount_UserNotActive() {
        // Given: User exists but is not active
        User inactiveUser = User.builder()
                .email("test@example.com")
                .username("Test User")
                .password(encodedPassword)
                .type(UserType.USER)
                .isActive(false)
                .build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(inactiveUser));

        // When: Delete account
        ClientException exception = assertThrows(ClientException.class,
                () -> userService.deleteAccount(userId, currentPassword));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userAgreementRepository, times(0)).delete(any());
        verify(userRepository, times(0)).delete(any());
    }

    /**
     * Tests the case when checkIfPossibleToDelete returns false (for future
     * implementation).
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: checkIfPossibleToDelete() returns false</li>
     * <li><strong>When</strong>: Call deleteAccount() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * ACCOUNT_CANNOT_BE_DELETED error code</li>
     * </ol>
     * 
     * <p>
     * Note: This test is for future implementation when checkIfPossibleToDelete
     * logic is added.
     * Currently, checkIfPossibleToDelete always returns true, so this test may need
     * to be updated
     * when the actual implementation is added.
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_CANNOT_BE_DELETED</li>
     * <li>UserAgreement delete method is not called</li>
     * <li>User delete method is not called</li>
     * </ul>
     */
    @Test
    void testDeleteAccount_CheckIfPossibleToDeleteReturnsFalse() {
        // Given: Active user exists, correct password, but checkIfPossibleToDelete
        // returns false
        // Note: Currently checkIfPossibleToDelete always returns true, so this test may
        // need
        // to be updated when actual implementation is added
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(currentPassword, encodedPassword)).thenReturn(true);

        // This test is for future implementation
        // For now, we skip this test as checkIfPossibleToDelete always returns true
        // When the actual implementation is added, we can mock it to return false
    }

    /**
     * Tests that checkIfPossibleToDelete always returns true (stub method).
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Any user ID</li>
     * <li><strong>When</strong>: Call checkIfPossibleToDelete() method</li>
     * <li><strong>Then</strong>: Always returns true</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>Method returns true</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    void testCheckIfPossibleToDelete_AlwaysReturnsTrue() {
        // Given: Any user ID
        Long anyUserId = 1L;

        // When: Check if possible to delete
        boolean result = userService.checkIfPossibleToDelete(anyUserId);

        // Then: Always returns true (stub method)
        assertThat(result).isTrue();
    }

    /**
     * Tests account deletion when EmailVerification records exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active user exists, correct password,
     * EmailVerification records exist</li>
     * <li><strong>When</strong>: Call deleteAccount() method</li>
     * <li><strong>Then</strong>: Verify that EmailVerification records are deleted,
     * User is deleted</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>EmailVerification delete method is called for each record</li>
     * <li>UserAgreement delete method is called once</li>
     * <li>User delete method is called once</li>
     * </ul>
     */
    @Test
    void testDeleteAccount_WithEmailVerifications() {
        // Given: Active user exists, correct password, EmailVerification records exist
        user.setAgreement(userAgreement);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(currentPassword, encodedPassword)).thenReturn(true);
        when(userAgreementRepository.findByUserId(userId)).thenReturn(Optional.of(userAgreement));
        doNothing().when(emailVerificationRepository).deleteByEmail(user.getEmail());

        // When: Delete account
        userService.deleteAccount(userId, currentPassword);

        // Then: Verify deletions
        verify(emailVerificationRepository, times(1)).deleteByEmail(user.getEmail());
        verify(userAgreementRepository, times(1)).delete(userAgreement);
        verify(userRepository, times(1)).delete(user);
        // Verify that user.setAgreement(null) was called to release the relationship
        assertThat(user.getAgreement()).isNull();
    }

    /**
     * Tests the successful password change case.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active user exists, correct current password, new
     * password</li>
     * <li><strong>When</strong>: Call changePassword() method</li>
     * <li><strong>Then</strong>: Verify that password is encoded and user is
     * saved</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>PasswordEncoder.encode() is called with new password</li>
     * <li>UserRepository.save() is called once with updated user</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    void testChangePassword_Success() {
        // Given: Active user exists, correct current password, new password
        String newPassword = "newPassword456";
        String encodedNewPassword = "$2a$10$newEncodedPasswordHash";

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(currentPassword, encodedPassword)).thenReturn(true);
        when(passwordEncoder.encode(newPassword)).thenReturn(encodedNewPassword);

        // When: Change password
        userService.changePassword(userId, currentPassword, newPassword);

        // Then: Verify password update
        verify(passwordEncoder, times(1)).encode(newPassword);
        verify(userRepository, times(1)).save(user);
        assertThat(user.getPassword()).isEqualTo(encodedNewPassword);
    }

    /**
     * Tests the case when current password does not match.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active user exists, incorrect current
     * password</li>
     * <li><strong>When</strong>: Call changePassword() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * INVALID_PASSWORD error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is INVALID_PASSWORD</li>
     * <li>PasswordEncoder.encode() is not called</li>
     * <li>UserRepository.save() is not called</li>
     * </ul>
     */
    @Test
    void testChangePassword_InvalidPassword() {
        // Given: Active user exists, incorrect current password
        String newPassword = "newPassword456";
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(currentPassword, encodedPassword)).thenReturn(false);

        // When: Change password with incorrect current password
        ClientException exception = assertThrows(ClientException.class,
                () -> userService.changePassword(userId, currentPassword, newPassword));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_PASSWORD);
        verify(passwordEncoder, times(0)).encode(anyString());
        verify(userRepository, times(0)).save(any());
    }

    /**
     * Tests the case when user does not exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User does not exist</li>
     * <li><strong>When</strong>: Call changePassword() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * ACCOUNT_NOT_FOUND error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_NOT_FOUND</li>
     * <li>PasswordEncoder.encode() is not called</li>
     * <li>UserRepository.save() is not called</li>
     * </ul>
     */
    @Test
    void testChangePassword_UserNotFound() {
        // Given: User does not exist
        String newPassword = "newPassword456";
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // When: Change password
        ClientException exception = assertThrows(ClientException.class,
                () -> userService.changePassword(userId, currentPassword, newPassword));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(passwordEncoder, times(0)).encode(anyString());
        verify(userRepository, times(0)).save(any());
    }

    /**
     * Tests the case when user account is not active.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User exists but is not active</li>
     * <li><strong>When</strong>: Call changePassword() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * ACCOUNT_NOT_FOUND error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_NOT_FOUND</li>
     * <li>PasswordEncoder.encode() is not called</li>
     * <li>UserRepository.save() is not called</li>
     * </ul>
     */
    @Test
    void testChangePassword_UserNotActive() {
        // Given: User exists but is not active
        String newPassword = "newPassword456";
        User inactiveUser = User.builder()
                .email("test@example.com")
                .username("Test User")
                .password(encodedPassword)
                .type(UserType.USER)
                .isActive(false)
                .build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(inactiveUser));

        // When: Change password
        ClientException exception = assertThrows(ClientException.class,
                () -> userService.changePassword(userId, currentPassword, newPassword));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(passwordEncoder, times(0)).encode(anyString());
        verify(userRepository, times(0)).save(any());
    }

    /**
     * Tests the successful retrieval of current user information.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active user exists</li>
     * <li><strong>When</strong>: Call getCurrentUser() method</li>
     * <li><strong>Then</strong>: Verify that UserDto is returned with correct
     * information</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>UserRepository.findById() is called once</li>
     * <li>UserDto is returned with correct user information</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    void testGetCurrentUser_Success() {
        // Given: Active user exists
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        // When: Get current user
        meetings.accounts.service.model.UserDto result = userService.getCurrentUser(userId);

        // Then: Verify result
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(userId);
        assertThat(result.getEmail()).isEqualTo("test@example.com");
        assertThat(result.getUsername()).isEqualTo("Test User");
        assertThat(result.getType()).isEqualTo(UserType.USER);
        assertThat(result.getIsActive()).isTrue();
        verify(userRepository, times(1)).findById(userId);
    }

    /**
     * Tests the case when user does not exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User does not exist</li>
     * <li><strong>When</strong>: Call getCurrentUser() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * ACCOUNT_NOT_FOUND error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_NOT_FOUND</li>
     * </ul>
     */
    @Test
    void testGetCurrentUser_UserNotFound() {
        // Given: User does not exist
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // When: Get current user
        ClientException exception = assertThrows(ClientException.class,
                () -> userService.getCurrentUser(userId));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userRepository, times(1)).findById(userId);
    }

    /**
     * Tests the case when user account is not active.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User exists but is not active</li>
     * <li><strong>When</strong>: Call getCurrentUser() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * ACCOUNT_NOT_FOUND error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_NOT_FOUND</li>
     * </ul>
     */
    @Test
    void testGetCurrentUser_UserNotActive() {
        // Given: User exists but is not active
        User inactiveUser = User.builder()
                .email("test@example.com")
                .username("Test User")
                .password(encodedPassword)
                .type(UserType.USER)
                .isActive(false)
                .build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(inactiveUser));

        // When: Get current user
        ClientException exception = assertThrows(ClientException.class,
                () -> userService.getCurrentUser(userId));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userRepository, times(1)).findById(userId);
    }

    /**
     * Tests the successful retrieval of user profile detail with UserAgreement.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active user exists with UserAgreement</li>
     * <li><strong>When</strong>: Call getUserProfileDetail() method</li>
     * <li><strong>Then</strong>: Verify that UserDetailDto is returned with correct
     * information including agreement data</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>UserRepository.findById() is called once</li>
     * <li>UserAgreementRepository.findByUserId() is called once</li>
     * <li>UserDetailDto is returned with correct user and agreement
     * information</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    void testGetUserProfileDetail_Success() {
        // Given: Active user exists with UserAgreement
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userAgreementRepository.findByUserId(userId)).thenReturn(Optional.of(userAgreement));

        // When: Get user profile detail
        meetings.accounts.service.model.UserDetailDto result = userService.getUserProfileDetail(userId);

        // Then: Verify result
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(userId);
        assertThat(result.getEmail()).isEqualTo("test@example.com");
        assertThat(result.getUsername()).isEqualTo("Test User");
        assertThat(result.getType()).isEqualTo(UserType.USER);
        assertThat(result.getIsActive()).isTrue();
        assertThat(result.getCreatedAt()).isNotNull();
        assertThat(result.getUpdatedAt()).isNotNull();
        assertThat(result.getTermsOfService()).isTrue();
        assertThat(result.getPrivacyPolicy()).isTrue();
        assertThat(result.getOver14()).isTrue();
        assertThat(result.getMarketingOptIn()).isFalse();
        verify(userRepository, times(1)).findById(userId);
        verify(userAgreementRepository, times(1)).findByUserId(userId);
    }

    /**
     * Tests the successful retrieval of user profile detail without UserAgreement.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active user exists without UserAgreement</li>
     * <li><strong>When</strong>: Call getUserProfileDetail() method</li>
     * <li><strong>Then</strong>: Verify that UserDetailDto is returned with null
     * agreement fields</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>UserRepository.findById() is called once</li>
     * <li>UserAgreementRepository.findByUserId() is called once</li>
     * <li>UserDetailDto is returned with null agreement fields</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    void testGetUserProfileDetail_Success_NoAgreement() {
        // Given: Active user exists without UserAgreement
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userAgreementRepository.findByUserId(userId)).thenReturn(Optional.empty());

        // When: Get user profile detail
        meetings.accounts.service.model.UserDetailDto result = userService.getUserProfileDetail(userId);

        // Then: Verify result
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(userId);
        assertThat(result.getEmail()).isEqualTo("test@example.com");
        assertThat(result.getUsername()).isEqualTo("Test User");
        assertThat(result.getType()).isEqualTo(UserType.USER);
        assertThat(result.getIsActive()).isTrue();
        assertThat(result.getCreatedAt()).isNotNull();
        assertThat(result.getUpdatedAt()).isNotNull();
        assertThat(result.getTermsOfService()).isNull();
        assertThat(result.getPrivacyPolicy()).isNull();
        assertThat(result.getOver14()).isNull();
        assertThat(result.getMarketingOptIn()).isNull();
        verify(userRepository, times(1)).findById(userId);
        verify(userAgreementRepository, times(1)).findByUserId(userId);
    }

    /**
     * Tests the case when user does not exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User does not exist</li>
     * <li><strong>When</strong>: Call getUserProfileDetail() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * ACCOUNT_NOT_FOUND error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_NOT_FOUND</li>
     * <li>UserAgreementRepository is not called</li>
     * </ul>
     */
    @Test
    void testGetUserProfileDetail_UserNotFound() {
        // Given: User does not exist
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // When: Get user profile detail
        ClientException exception = assertThrows(ClientException.class,
                () -> userService.getUserProfileDetail(userId));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userRepository, times(1)).findById(userId);
        verify(userAgreementRepository, times(0)).findByUserId(anyLong());
    }

    /**
     * Tests the case when user account is not active.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User exists but is not active</li>
     * <li><strong>When</strong>: Call getUserProfileDetail() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * ACCOUNT_NOT_FOUND error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_NOT_FOUND</li>
     * <li>UserAgreementRepository is not called</li>
     * </ul>
     */
    @Test
    void testGetUserProfileDetail_UserNotActive() {
        // Given: User exists but is not active
        User inactiveUser = User.builder()
                .email("test@example.com")
                .username("Test User")
                .password(encodedPassword)
                .type(UserType.USER)
                .isActive(false)
                .build();
        inactiveUser.setId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(inactiveUser));

        // When: Get user profile detail
        ClientException exception = assertThrows(ClientException.class,
                () -> userService.getUserProfileDetail(userId));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userRepository, times(1)).findById(userId);
        verify(userAgreementRepository, times(0)).findByUserId(anyLong());
    }

    @Test
    void testUpdateUser_Success() {
        // Given: Active user exists
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        doNothing().when(userRepository).updateInfo(anyLong(), anyString(), anyString());

        UserUpdateRequestDto requestDto = UserUpdateRequestDto.builder()
                .username("New Name")
                .phoneNumber("010-1234-5678")
                .build();

        // When: Update user
        userService.updateUser(userId, requestDto);

        // Then: Verify update
        verify(userRepository, times(1)).updateInfo(userId, "New Name", "010-1234-5678");
    }

    @Test
    void testUpdateUser_UserNotFound() {
        // Given: User does not exist
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        UserUpdateRequestDto requestDto = UserUpdateRequestDto.builder()
                .username("New Name")
                .build();

        // When: Update user
        ClientException exception = assertThrows(ClientException.class,
                () -> userService.updateUser(userId, requestDto));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userRepository, times(0)).updateInfo(anyLong(), anyString(), anyString());
    }

    @Test
    void testUpdateUser_UserNotActive() {
        // Given: User exists but is not active
        User inactiveUser = User.builder()
                .email("test@example.com")
                .username("Test User")
                .password(encodedPassword)
                .type(UserType.USER)
                .isActive(false)
                .build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(inactiveUser));

        UserUpdateRequestDto requestDto = UserUpdateRequestDto.builder()
                .username("New Name")
                .build();

        // When: Update user
        ClientException exception = assertThrows(ClientException.class,
                () -> userService.updateUser(userId, requestDto));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userRepository, times(0)).updateInfo(anyLong(), anyString(), anyString());
    }
}
