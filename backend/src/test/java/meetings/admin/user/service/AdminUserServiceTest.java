package meetings.admin.user.service;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.accounts.service.CompanyContextProvisioningService;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserAgreement;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.repository.UserAgreementRepository;
import meetings.admin.user.service.model.AdminUserCreateRequestDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * Test class for validating business logic of {@link AdminUserServiceImpl}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the admin user service
 * implementation class. It tests the {@link AdminUserServiceImpl} class which
 * implements the {@link AdminUserService} interface.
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
@ContextConfiguration(classes = { AdminUserServiceImpl.class })
public class AdminUserServiceTest {

    /** User repository Mock object (replaces real database). */
    @MockBean
    private UserRepository userRepository;

    /** User agreement repository Mock object (replaces real database). */
    @MockBean
    private UserAgreementRepository userAgreementRepository;

    /** Password encoder Mock object (replaces BCrypt encoder). */
    @MockBean
    private PasswordEncoder passwordEncoder;

    /** Company context provisioning service Mock object. */
    @MockBean
    private CompanyContextProvisioningService companyContextProvisioningService;

    /**
     * Test target admin user service interface (implementation class
     * AdminUserServiceImpl is injected).
     */
    @Autowired
    private AdminUserService adminUserService;

    /** Test user ID. */
    private Long userId;

    /** Test active user entity. */
    private User activeUser;

    /** Test suspended user entity. */
    private User suspendedUser;

    /** Test active administrator entity. */
    private User activeAdmin;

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

        activeUser = User.builder()
                .email("test@example.com")
                .username("Test User")
                .password("encodedPassword")
                .type(UserType.USER)
                .isActive(true)
                .build();
        activeUser.setId(userId);
        activeUser.setCreatedAt(LocalDateTime.now());
        activeUser.setUpdatedAt(LocalDateTime.now());

        suspendedUser = User.builder()
                .email("suspended@example.com")
                .username("Suspended User")
                .password("encodedPassword")
                .type(UserType.USER)
                .isActive(false)
                .build();
        suspendedUser.setId(userId);
        suspendedUser.setCreatedAt(LocalDateTime.now());
        suspendedUser.setUpdatedAt(LocalDateTime.now());

        activeAdmin = User.builder()
                .email("admin@example.com")
                .username("Active Admin")
                .password("encodedPassword")
                .type(UserType.ADMIN)
                .isActive(true)
                .build();
        activeAdmin.setId(10L);
        activeAdmin.setCreatedAt(LocalDateTime.now());
        activeAdmin.setUpdatedAt(LocalDateTime.now());
    }

    /**
     * Tests that administrator account creation also creates a company context.
     */
    @Test
    void testCreateUser_EnsuresCompanyContextForAdministrator() {
        // Given: Unique administrator creation request
        AdminUserCreateRequestDto request = AdminUserCreateRequestDto.builder()
                .email("new-admin@example.com")
                .username("New Admin")
                .password("plain-password")
                .build();
        User savedAdmin = User.builder()
                .email(request.getEmail())
                .username(request.getUsername())
                .password("encoded-password")
                .type(UserType.ADMIN)
                .isActive(true)
                .build();
        savedAdmin.setId(20L);

        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(request.getPassword())).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenReturn(savedAdmin);
        when(companyContextProvisioningService.ensureCompanyContext(savedAdmin)).thenReturn(200L);

        // When: Create administrator account
        meetings.accounts.service.model.UserDetailDto result = adminUserService.createUser(request);

        // Then: Created administrator has an active company context
        assertThat(result.getId()).isEqualTo(savedAdmin.getId());
        assertThat(result.getType()).isEqualTo(UserType.ADMIN);
        verify(companyContextProvisioningService, times(1)).ensureCompanyContext(savedAdmin);
    }

    /**
     * Tests successful administrator role grant.
     */
    @Test
    void testGrantAdminRole_Success() {
        // Given: Active admin grants admin role to a regular user
        when(userRepository.findById(10L)).thenReturn(Optional.of(activeAdmin));
        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(userRepository.save(any(User.class))).thenReturn(activeUser);

        // When: Grant administrator role
        adminUserService.grantAdminRole(10L, userId);

        // Then: Target user becomes administrator
        assertThat(activeUser.getType()).isEqualTo(UserType.ADMIN);
        assertThat(activeUser.getIsActive()).isTrue();
        verify(userRepository, times(1)).save(activeUser);
        verify(companyContextProvisioningService, times(1)).ensureCompanyContext(activeUser);
    }

    /**
     * Tests administrator role grant idempotency still repairs company context for
     * legacy administrator accounts.
     */
    @Test
    void testGrantAdminRole_AlreadyAdminEnsuresCompanyContext() {
        // Given: Target account is already an administrator
        User targetAdmin = User.builder()
                .email("target-admin@example.com")
                .username("Target Admin")
                .password("encodedPassword")
                .type(UserType.ADMIN)
                .isActive(true)
                .build();
        targetAdmin.setId(userId);
        when(userRepository.findById(10L)).thenReturn(Optional.of(activeAdmin));
        when(userRepository.findById(userId)).thenReturn(Optional.of(targetAdmin));
        when(companyContextProvisioningService.ensureCompanyContext(targetAdmin)).thenReturn(100L);

        // When: Grant administrator role idempotently
        adminUserService.grantAdminRole(10L, userId);

        // Then: No role save is needed, but company context is still repaired
        verify(userRepository, never()).save(any(User.class));
        verify(companyContextProvisioningService, times(1)).ensureCompanyContext(targetAdmin);
    }

    /**
     * Tests self role change protection for administrator role grant.
     */
    @Test
    void testGrantAdminRole_SelfChangeForbidden() {
        // Given: Actor tries to grant administrator role to own account
        when(userRepository.findById(10L)).thenReturn(Optional.of(activeAdmin));

        // When: Grant administrator role to self
        ClientException exception = assertThrows(ClientException.class,
                () -> adminUserService.grantAdminRole(10L, 10L));

        // Then: Operation is forbidden
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
        verify(userRepository, never()).save(any(User.class));
    }

    /**
     * Tests successful administrator role revoke.
     */
    @Test
    void testRevokeAdminRole_Success() {
        // Given: Active admin revokes administrator role from another admin
        User targetAdmin = User.builder()
                .email("target-admin@example.com")
                .username("Target Admin")
                .password("encodedPassword")
                .type(UserType.ADMIN)
                .isActive(true)
                .build();
        targetAdmin.setId(userId);
        when(userRepository.findById(10L)).thenReturn(Optional.of(activeAdmin));
        when(userRepository.findById(userId)).thenReturn(Optional.of(targetAdmin));
        when(userRepository.countByTypeAndIsActive(UserType.ADMIN, true)).thenReturn(2L);
        when(userRepository.save(any(User.class))).thenReturn(targetAdmin);

        // When: Revoke administrator role
        adminUserService.revokeAdminRole(10L, userId);

        // Then: Target admin becomes regular user
        assertThat(targetAdmin.getType()).isEqualTo(UserType.USER);
        assertThat(targetAdmin.getIsActive()).isTrue();
        verify(userRepository, times(1)).save(targetAdmin);
    }

    /**
     * Tests last active administrator protection.
     */
    @Test
    void testRevokeAdminRole_LastActiveAdminForbidden() {
        // Given: Target is the last active administrator
        User targetAdmin = User.builder()
                .email("target-admin@example.com")
                .username("Target Admin")
                .password("encodedPassword")
                .type(UserType.ADMIN)
                .isActive(true)
                .build();
        targetAdmin.setId(userId);
        when(userRepository.findById(10L)).thenReturn(Optional.of(activeAdmin));
        when(userRepository.findById(userId)).thenReturn(Optional.of(targetAdmin));
        when(userRepository.countByTypeAndIsActive(UserType.ADMIN, true)).thenReturn(1L);

        // When: Revoke administrator role
        ClientException exception = assertThrows(ClientException.class,
                () -> adminUserService.revokeAdminRole(10L, userId));

        // Then: Operation is forbidden
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
        assertThat(targetAdmin.getType()).isEqualTo(UserType.ADMIN);
        verify(userRepository, never()).save(any(User.class));
    }

    /**
     * Tests the successful account suspension case.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active user exists</li>
     * <li><strong>When</strong>: Call suspendAccount() method</li>
     * <li><strong>Then</strong>: Verify that isActive is set to false and save is
     * called</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>User's isActive is set to false</li>
     * <li>Repository's save method is called once</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    void testSuspendAccount_Success() {
        // Given: Active user exists
        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(userRepository.save(any(User.class))).thenReturn(activeUser);

        // When: Suspend account
        adminUserService.suspendAccount(userId);

        // Then: Verify suspension
        assertThat(activeUser.getIsActive()).isFalse();
        verify(userRepository, times(1)).findById(userId);
        verify(userRepository, times(1)).save(activeUser);
    }

    /**
     * Tests the case when user does not exist during suspension.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User does not exist</li>
     * <li><strong>When</strong>: Call suspendAccount() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * ACCOUNT_NOT_FOUND error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_NOT_FOUND</li>
     * <li>Repository's save method is not called</li>
     * </ul>
     */
    @Test
    void testSuspendAccount_UserNotFound() {
        // Given: User does not exist
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // When: Suspend account
        ClientException exception = assertThrows(ClientException.class,
                () -> adminUserService.suspendAccount(userId));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userRepository, times(1)).findById(userId);
        verify(userRepository, times(0)).save(any(User.class));
    }

    /**
     * Tests the idempotent behavior when account is already suspended.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User exists but is already suspended</li>
     * <li><strong>When</strong>: Call suspendAccount() method</li>
     * <li><strong>Then</strong>: Operation succeeds idempotently without error</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>No exception is thrown</li>
     * <li>Repository's save method is not called (idempotent)</li>
     * <li>User's isActive remains false</li>
     * </ul>
     */
    @Test
    void testSuspendAccount_AlreadySuspended() {
        // Given: User exists but is already suspended
        when(userRepository.findById(userId)).thenReturn(Optional.of(suspendedUser));

        // When: Suspend account (already suspended)
        adminUserService.suspendAccount(userId);

        // Then: Verify idempotent behavior
        assertThat(suspendedUser.getIsActive()).isFalse();
        verify(userRepository, times(1)).findById(userId);
        verify(userRepository, times(0)).save(any(User.class));
    }

    /**
     * Tests the successful account reactivation case.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Suspended user exists</li>
     * <li><strong>When</strong>: Call reactivateAccount() method</li>
     * <li><strong>Then</strong>: Verify that isActive is set to true and save is
     * called</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>User's isActive is set to true</li>
     * <li>Repository's save method is called once</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    void testReactivateAccount_Success() {
        // Given: Suspended user exists
        when(userRepository.findById(userId)).thenReturn(Optional.of(suspendedUser));
        when(userRepository.save(any(User.class))).thenReturn(suspendedUser);

        // When: Reactivate account
        adminUserService.reactivateAccount(userId);

        // Then: Verify reactivation
        assertThat(suspendedUser.getIsActive()).isTrue();
        verify(userRepository, times(1)).findById(userId);
        verify(userRepository, times(1)).save(suspendedUser);
    }

    /**
     * Tests the case when user does not exist during reactivation.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User does not exist</li>
     * <li><strong>When</strong>: Call reactivateAccount() method</li>
     * <li><strong>Then</strong>: {@link ClientException} is thrown with
     * ACCOUNT_NOT_FOUND error code</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>{@link ClientException} is thrown</li>
     * <li>Error code is ACCOUNT_NOT_FOUND</li>
     * <li>Repository's save method is not called</li>
     * </ul>
     */
    @Test
    void testReactivateAccount_UserNotFound() {
        // Given: User does not exist
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // When: Reactivate account
        ClientException exception = assertThrows(ClientException.class,
                () -> adminUserService.reactivateAccount(userId));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userRepository, times(1)).findById(userId);
        verify(userRepository, times(0)).save(any(User.class));
    }

    /**
     * Tests the idempotent behavior when account is already active.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: User exists and is already active</li>
     * <li><strong>When</strong>: Call reactivateAccount() method</li>
     * <li><strong>Then</strong>: Operation succeeds idempotently without error</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>No exception is thrown</li>
     * <li>Repository's save method is not called (idempotent)</li>
     * <li>User's isActive remains true</li>
     * </ul>
     */
    @Test
    void testReactivateAccount_AlreadyActive() {
        // Given: User exists and is already active
        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));

        // When: Reactivate account (already active)
        adminUserService.reactivateAccount(userId);

        // Then: Verify idempotent behavior
        assertThat(activeUser.getIsActive()).isTrue();
        verify(userRepository, times(1)).findById(userId);
        verify(userRepository, times(0)).save(any(User.class));
    }

    /**
     * Tests the successful retrieval of user detail with UserAgreement.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active user exists with UserAgreement</li>
     * <li><strong>When</strong>: Call getUserDetail() method</li>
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
    void testGetUserDetail_Success() {
        // Given: Active user exists with UserAgreement
        UserAgreement userAgreement = UserAgreement.builder()
                .user(activeUser)
                .termsOfService(true)
                .privacyPolicy(true)
                .over14(true)
                .marketingOptIn(false)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(userAgreementRepository.findByUserId(userId)).thenReturn(Optional.of(userAgreement));

        // When: Get user detail
        meetings.accounts.service.model.UserDetailDto result = adminUserService.getUserDetail(userId);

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
     * Tests the successful retrieval of inactive user detail.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Inactive user exists</li>
     * <li><strong>When</strong>: Call getUserDetail() method</li>
     * <li><strong>Then</strong>: Verify that UserDetailDto is returned (admins can
     * view inactive users)</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>UserRepository.findById() is called once</li>
     * <li>UserDetailDto is returned with inactive user information</li>
     * <li>No exception is thrown (unlike regular user profile retrieval)</li>
     * </ul>
     */
    @Test
    void testGetUserDetail_Success_InactiveUser() {
        // Given: Inactive user exists
        when(userRepository.findById(userId)).thenReturn(Optional.of(suspendedUser));
        when(userAgreementRepository.findByUserId(userId)).thenReturn(Optional.empty());

        // When: Get user detail
        meetings.accounts.service.model.UserDetailDto result = adminUserService.getUserDetail(userId);

        // Then: Verify result (inactive user can be retrieved by admin)
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(userId);
        assertThat(result.getEmail()).isEqualTo("suspended@example.com");
        assertThat(result.getUsername()).isEqualTo("Suspended User");
        assertThat(result.getType()).isEqualTo(UserType.USER);
        assertThat(result.getIsActive()).isFalse();
        assertThat(result.getCreatedAt()).isNotNull();
        assertThat(result.getUpdatedAt()).isNotNull();
        verify(userRepository, times(1)).findById(userId);
        verify(userAgreementRepository, times(1)).findByUserId(userId);
    }

    /**
     * Tests the successful retrieval of user detail without UserAgreement.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Active user exists without UserAgreement</li>
     * <li><strong>When</strong>: Call getUserDetail() method</li>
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
    void testGetUserDetail_Success_NoAgreement() {
        // Given: Active user exists without UserAgreement
        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(userAgreementRepository.findByUserId(userId)).thenReturn(Optional.empty());

        // When: Get user detail
        meetings.accounts.service.model.UserDetailDto result = adminUserService.getUserDetail(userId);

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
     * <li><strong>When</strong>: Call getUserDetail() method</li>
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
    void testGetUserDetail_UserNotFound() {
        // Given: User does not exist
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // When: Get user detail
        ClientException exception = assertThrows(ClientException.class,
                () -> adminUserService.getUserDetail(userId));

        // Then: Verify exception
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(userRepository, times(1)).findById(userId);
        verify(userAgreementRepository, times(0)).findByUserId(anyLong());
    }

    /**
     * Tests the successful retrieval of user list without filters.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Users exist in the database</li>
     * <li><strong>When</strong>: Call listUsers() method without filters</li>
     * <li><strong>Then</strong>: Verify that Page of UserDetailDto is returned</li>
     * </ol>
     * 
     * <p>
     * Verification:
     * <ul>
     * <li>UserRepository.findAllWithFilters() is called with null filters</li>
     * <li>Page of UserDetailDto is returned</li>
     * <li>No exception is thrown</li>
     * </ul>
     */
    @Test
    void testListUsers_Success() {
        // Given: Users exist
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> userPage = new PageImpl<>(List.of(activeUser), pageable, 1);

        when(userRepository.findAllWithFilters(
                null, null, null, null, null, null, null, pageable))
                .thenReturn(userPage);

        // When: List users
        Page<meetings.accounts.service.model.UserDetailDto> result = adminUserService.listUsers(
                null, null, null, null, null, null, null, pageable);

        // Then: Verify result
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(userRepository, times(1)).findAllWithFilters(
                null, null, null, null, null, null, null, pageable);
    }

    /**
     * Tests the successful retrieval of user list with keyword filter.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Users exist and keyword is provided</li>
     * <li><strong>When</strong>: Call listUsers() method with keyword</li>
     * <li><strong>Then</strong>: Verify that filtered results are returned</li>
     * </ol>
     */
    @Test
    void testListUsers_WithKeyword() {
        // Given: Users exist and keyword is provided
        String keyword = "test";
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> userPage = new PageImpl<>(List.of(activeUser), pageable, 1);

        when(userRepository.findAllWithFilters(
                keyword, null, null, null, null, null, null, pageable))
                .thenReturn(userPage);

        // When: List users with keyword
        Page<meetings.accounts.service.model.UserDetailDto> result = adminUserService.listUsers(
                keyword, null, null, null, null, null, null, pageable);

        // Then: Verify result
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(userRepository, times(1)).findAllWithFilters(
                keyword, null, null, null, null, null, null, pageable);
    }

    /**
     * Tests the successful retrieval of user list with type filter.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Users exist and type filter is provided</li>
     * <li><strong>When</strong>: Call listUsers() method with type filter</li>
     * <li><strong>Then</strong>: Verify that filtered results are returned</li>
     * </ol>
     */
    @Test
    void testListUsers_WithTypeFilter() {
        // Given: Users exist and type filter is provided
        UserType type = UserType.USER;
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> userPage = new PageImpl<>(List.of(activeUser), pageable, 1);

        when(userRepository.findAllWithFilters(
                null, type, null, null, null, null, null, pageable))
                .thenReturn(userPage);

        // When: List users with type filter
        Page<meetings.accounts.service.model.UserDetailDto> result = adminUserService.listUsers(
                null, type, null, null, null, null, null, pageable);

        // Then: Verify result
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(userRepository, times(1)).findAllWithFilters(
                null, type, null, null, null, null, null, pageable);
    }

    /**
     * Tests the successful retrieval of user list with isActive filter.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Users exist and isActive filter is provided</li>
     * <li><strong>When</strong>: Call listUsers() method with isActive filter</li>
     * <li><strong>Then</strong>: Verify that filtered results are returned</li>
     * </ol>
     */
    @Test
    void testListUsers_WithIsActiveFilter() {
        // Given: Users exist and isActive filter is provided
        Boolean isActive = true;
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> userPage = new PageImpl<>(List.of(activeUser), pageable, 1);

        when(userRepository.findAllWithFilters(
                null, null, isActive, null, null, null, null, pageable))
                .thenReturn(userPage);

        // When: List users with isActive filter
        Page<meetings.accounts.service.model.UserDetailDto> result = adminUserService.listUsers(
                null, null, isActive, null, null, null, null, pageable);

        // Then: Verify result
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(userRepository, times(1)).findAllWithFilters(
                null, null, isActive, null, null, null, null, pageable);
    }

    /**
     * Tests the successful retrieval of user list with createdAt date range filter.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Users exist and createdAt range filter is
     * provided</li>
     * <li><strong>When</strong>: Call listUsers() method with createdAt range</li>
     * <li><strong>Then</strong>: Verify that filtered results are returned</li>
     * </ol>
     */
    @Test
    void testListUsers_WithCreatedAtRange() {
        // Given: Users exist and createdAt range filter is provided
        LocalDateTime createdAtFrom = LocalDateTime.now().minusDays(30);
        LocalDateTime createdAtTo = LocalDateTime.now();
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> userPage = new PageImpl<>(List.of(activeUser), pageable, 1);

        when(userRepository.findAllWithFilters(
                null, null, null, createdAtFrom, createdAtTo, null, null, pageable))
                .thenReturn(userPage);

        // When: List users with createdAt range
        Page<meetings.accounts.service.model.UserDetailDto> result = adminUserService.listUsers(
                null, null, null, createdAtFrom, createdAtTo, null, null, pageable);

        // Then: Verify result
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(userRepository, times(1)).findAllWithFilters(
                null, null, null, createdAtFrom, createdAtTo, null, null, pageable);
    }

    /**
     * Tests the successful retrieval of user list with updatedAt date range filter.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Users exist and updatedAt range filter is
     * provided</li>
     * <li><strong>When</strong>: Call listUsers() method with updatedAt range</li>
     * <li><strong>Then</strong>: Verify that filtered results are returned</li>
     * </ol>
     */
    @Test
    void testListUsers_WithUpdatedAtRange() {
        // Given: Users exist and updatedAt range filter is provided
        LocalDateTime updatedAtFrom = LocalDateTime.now().minusDays(7);
        LocalDateTime updatedAtTo = LocalDateTime.now();
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> userPage = new PageImpl<>(List.of(activeUser), pageable, 1);

        when(userRepository.findAllWithFilters(
                null, null, null, null, null, updatedAtFrom, updatedAtTo, pageable))
                .thenReturn(userPage);

        // When: List users with updatedAt range
        Page<meetings.accounts.service.model.UserDetailDto> result = adminUserService.listUsers(
                null, null, null, null, null, updatedAtFrom, updatedAtTo, pageable);

        // Then: Verify result
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(userRepository, times(1)).findAllWithFilters(
                null, null, null, null, null, updatedAtFrom, updatedAtTo, pageable);
    }

    /**
     * Tests the successful retrieval of user list with multiple filters combined.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Users exist and multiple filters are
     * provided</li>
     * <li><strong>When</strong>: Call listUsers() method with multiple filters</li>
     * <li><strong>Then</strong>: Verify that filtered results are returned</li>
     * </ol>
     */
    @Test
    void testListUsers_WithMultipleFilters() {
        // Given: Users exist and multiple filters are provided
        String keyword = "test";
        UserType type = UserType.USER;
        Boolean isActive = true;
        LocalDateTime createdAtFrom = LocalDateTime.now().minusDays(30);
        Pageable pageable = PageRequest.of(0, 20);
        Page<User> userPage = new PageImpl<>(List.of(activeUser), pageable, 1);

        when(userRepository.findAllWithFilters(
                keyword, type, isActive, createdAtFrom, null, null, null, pageable))
                .thenReturn(userPage);

        // When: List users with multiple filters
        Page<meetings.accounts.service.model.UserDetailDto> result = adminUserService.listUsers(
                keyword, type, isActive, createdAtFrom, null, null, null, pageable);

        // Then: Verify result
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(userRepository, times(1)).findAllWithFilters(
                keyword, type, isActive, createdAtFrom, null, null, null, pageable);
    }

    /**
     * Tests the successful retrieval of user list with sorting.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Users exist and sort order is provided</li>
     * <li><strong>When</strong>: Call listUsers() method with sorting</li>
     * <li><strong>Then</strong>: Verify that sorted results are returned</li>
     * </ol>
     */
    @Test
    void testListUsers_WithSort() {
        // Given: Users exist and sort order is provided
        Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<User> userPage = new PageImpl<>(List.of(activeUser), pageable, 1);

        when(userRepository.findAllWithFilters(
                null, null, null, null, null, null, null, pageable))
                .thenReturn(userPage);

        // When: List users with sorting
        Page<meetings.accounts.service.model.UserDetailDto> result = adminUserService.listUsers(
                null, null, null, null, null, null, null, pageable);

        // Then: Verify result
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(userRepository, times(1)).findAllWithFilters(
                null, null, null, null, null, null, null, pageable);
    }
}
