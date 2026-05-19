package meetings.accounts.controller;

import io.jsonwebtoken.Claims;
import meetings.accounts.controller.model.PasswordChangeRequest;
import meetings.accounts.controller.model.UserResponse;
import meetings.accounts.controller.model.UserDetailResponse;
import meetings.accounts.controller.model.UserUpdateRequest;
import meetings.accounts.service.model.UserUpdateRequestDto;
import meetings.accounts.entity.UserType;
import meetings.accounts.service.UserService;
import meetings.accounts.service.model.UserDto;
import meetings.accounts.service.model.UserDetailDto;
import meetings.common.controller.RestResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Test class for UserController.
 * 
 * <p>
 * This test class contains unit tests for the user controller endpoints.
 * It tests the controller's behavior by directly calling controller methods
 * with mocked dependencies.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mockito to mock UserService and Authentication</li>
 * <li>Directly tests controller's password change method</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates HTTP response status</li>
 * <li>Validates UserService interactions</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private UserController userController;

    private Long userId;
    private PasswordChangeRequest passwordChangeRequest;

    @BeforeEach
    void setUp() {
        userId = 1L;
        passwordChangeRequest = new PasswordChangeRequest("currentPassword123", "newPassword456");
    }

    /**
     * Tests successful retrieval of current user information.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication and user exists</li>
     * <li><strong>When</strong>: Get current user endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with correct parameters, returns
     * 200 OK with user information</li>
     * </ol>
     */
    @Test
    void testGetCurrentUser_Success() {
        // Given: Valid authentication with Claims in details and user exists
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        UserDto userDto = UserDto.builder()
                .id(userId)
                .email("test@example.com")
                .username("Test User")
                .type(UserType.USER)
                .roles(List.of(UserType.USER))
                .isActive(true)
                .build();

        when(authentication.getDetails()).thenReturn(claims);
        when(userService.getCurrentUser(anyLong())).thenReturn(userDto);

        // When: Get current user
        ResponseEntity<RestResponse<UserResponse>> response = userController.getCurrentUser(authentication);

        // Then: Verify response and service call
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody()).isNotNull();
        assertThat(response.getBody().getBody().getId()).isEqualTo(userId);
        assertThat(response.getBody().getBody().getEmail()).isEqualTo("test@example.com");
        assertThat(response.getBody().getBody().getUsername()).isEqualTo("Test User");
        assertThat(response.getBody().getBody().getType()).isEqualTo(UserType.USER);
        assertThat(response.getBody().getBody().getRoles()).containsExactly(UserType.USER);
        assertThat(response.getBody().getBody().getIsActive()).isTrue();
        verify(userService, times(1)).getCurrentUser(userId);
    }

    /**
     * Tests successful password change.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication and password change
     * request</li>
     * <li><strong>When</strong>: Password change endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with correct parameters, returns
     * 204 No Content</li>
     * </ol>
     */
    @Test
    void testChangePassword_Success() {
        // Given: Valid authentication with Claims in details and password change request
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        when(authentication.getDetails()).thenReturn(claims);
        doNothing().when(userService).changePassword(anyLong(), anyString(), anyString());

        // When: Change password
        ResponseEntity<RestResponse<Void>> response = userController.changePassword(
                passwordChangeRequest, authentication);

        // Then: Verify response and service call
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(userService, times(1)).changePassword(
                userId,
                passwordChangeRequest.getCurrentPassword(),
                passwordChangeRequest.getNewPassword());
    }

    /**
     * Tests successful retrieval of user profile detail.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication and user exists with
     * UserAgreement</li>
     * <li><strong>When</strong>: Get user profile detail endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with correct parameters, returns
     * 200 OK with user detailed information</li>
     * </ol>
     */
    @Test
    void testGetUserProfileDetail_Success() {
        // Given: Valid authentication with Claims in details and user exists with UserAgreement
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        UserDetailDto userDetailDto = UserDetailDto.builder()
                .id(userId)
                .email("test@example.com")
                .username("Test User")
                .phoneNumber("010-1234-5678")
                .type(UserType.ADMIN)
                .roles(List.of(UserType.USER, UserType.ADMIN))
                .isActive(true)
                .termsOfService(true)
                .privacyPolicy(true)
                .over14(true)
                .marketingOptIn(false)
                .build();

        when(authentication.getDetails()).thenReturn(claims);
        when(userService.getUserProfileDetail(anyLong())).thenReturn(userDetailDto);

        // When: Get user profile detail
        ResponseEntity<RestResponse<UserDetailResponse>> response = userController.getUserProfileDetail(authentication);

        // Then: Verify response and service call
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody()).isNotNull();
        assertThat(response.getBody().getBody().getId()).isEqualTo(userId);
        assertThat(response.getBody().getBody().getEmail()).isEqualTo("test@example.com");
        assertThat(response.getBody().getBody().getUsername()).isEqualTo("Test User");
        assertThat(response.getBody().getBody().getPhoneNumber()).isEqualTo("010-1234-5678");
        assertThat(response.getBody().getBody().getType()).isEqualTo(UserType.ADMIN);
        assertThat(response.getBody().getBody().getRoles()).containsExactly(UserType.USER, UserType.ADMIN);
        assertThat(response.getBody().getBody().getIsActive()).isTrue();
        assertThat(response.getBody().getBody().getTermsOfService()).isTrue();
        assertThat(response.getBody().getBody().getPrivacyPolicy()).isTrue();
        assertThat(response.getBody().getBody().getOver14()).isTrue();
        assertThat(response.getBody().getBody().getMarketingOptIn()).isFalse();
        verify(userService, times(1)).getUserProfileDetail(userId);
    }

    @Test
    void testUpdateUser_Success() {
        // Given: Valid authentication with Claims in details and user update request
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        UserUpdateRequest request = UserUpdateRequest.builder()
                .username("New Name")
                .phoneNumber("010-1234-5678")
                .build();

        when(authentication.getDetails()).thenReturn(claims);
        doNothing().when(userService).updateUser(anyLong(), any(UserUpdateRequestDto.class));

        // When: Update user
        ResponseEntity<RestResponse<Void>> response = userController.updateUser(request, authentication);

        // Then: Verify response and service call
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(userService, times(1)).updateUser(eq(userId), any(UserUpdateRequestDto.class));
    }
}
