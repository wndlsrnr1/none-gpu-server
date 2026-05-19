package meetings.admin.user.controller;

import io.jsonwebtoken.Claims;
import meetings.admin.user.service.AdminUserService;
import meetings.admin.user.controller.model.UserListResponse;
import meetings.accounts.controller.model.UserDetailResponse;
import meetings.accounts.entity.UserType;
import meetings.accounts.service.model.UserDetailDto;
import meetings.common.controller.RestResponse;
import meetings.common.controller.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Test class for AdminUserController.
 * 
 * <p>
 * This test class contains unit tests for the admin user controller endpoints.
 * It tests the controller's behavior by directly calling controller methods
 * with mocked dependencies.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mockito to mock AdminUserService</li>
 * <li>Directly tests controller's user detail retrieval method</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates HTTP response status</li>
 * <li>Validates AdminUserService interactions</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class AdminUserControllerTest {

        @Mock
        private AdminUserService adminUserService;

        @InjectMocks
        private AdminUserController adminUserController;

        private Long userId;

        private Authentication authentication;

        @BeforeEach
        void setUp() {
                userId = 1L;
                authentication = mock(Authentication.class);
                Claims claims = mock(Claims.class);
                lenient().when(authentication.getDetails()).thenReturn(claims);
                lenient().when(claims.get("user_id", Long.class)).thenReturn(10L);
        }

        /**
         * Tests that administrator user creation is protected by the administrator role.
         */
        @Test
        void testCreateUserRequiresAdministratorRole() throws NoSuchMethodException {
                // Given: The administrator create endpoint method
                Method createUserMethod = AdminUserController.class.getMethod(
                                "createUser",
                                meetings.admin.user.controller.model.AdminUserCreateRequest.class);

                // When: Reading its method security annotation
                PreAuthorize preAuthorize = createUserMethod.getAnnotation(PreAuthorize.class);

                // Then: The endpoint requires ROLE_ADMIN
                assertThat(preAuthorize).isNotNull();
                assertThat(preAuthorize.value()).isEqualTo("hasRole('ADMIN')");
        }

        /**
         * Tests successful retrieval of user detail.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Valid user ID and user exists with
         * UserAgreement</li>
         * <li><strong>When</strong>: Get user detail endpoint is called</li>
         * <li><strong>Then</strong>: Service is called with correct parameters,
         * returns
         * 200 OK with user detailed information</li>
         * </ol>
         */
        @Test
        void testGetUserDetail_Success() {
                // Given: Valid user ID and user exists with UserAgreement
                UserDetailDto userDetailDto = UserDetailDto.builder()
                                .id(userId)
                                .email("test@example.com")
                                .username("Test User")
                                .type(UserType.USER)
                                .isActive(true)
                                .termsOfService(true)
                                .privacyPolicy(true)
                                .over14(true)
                                .marketingOptIn(false)
                                .build();

                when(adminUserService.getUserDetail(anyLong())).thenReturn(userDetailDto);

                // When: Get user detail
                ResponseEntity<RestResponse<UserDetailResponse>> response = adminUserController.getUserDetail(userId);

                // Then: Verify response and service call
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getId()).isEqualTo(userId);
                assertThat(response.getBody().getBody().getEmail()).isEqualTo("test@example.com");
                assertThat(response.getBody().getBody().getUsername()).isEqualTo("Test User");
                assertThat(response.getBody().getBody().getType()).isEqualTo(UserType.USER);
                assertThat(response.getBody().getBody().getIsActive()).isTrue();
                assertThat(response.getBody().getBody().getTermsOfService()).isTrue();
                assertThat(response.getBody().getBody().getPrivacyPolicy()).isTrue();
                assertThat(response.getBody().getBody().getOver14()).isTrue();
                assertThat(response.getBody().getBody().getMarketingOptIn()).isFalse();
                verify(adminUserService, times(1)).getUserDetail(userId);
        }

        /**
         * Tests successful retrieval of user list.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Users exist and no filters are provided</li>
         * <li><strong>When</strong>: List users endpoint is called</li>
         * <li><strong>Then</strong>: Service is called with correct parameters, returns
         * 200 OK with paginated user list</li>
         * </ol>
         */
        @Test
        void testListUsers_Success() {
                // Given: Users exist and no filters
                Pageable pageable = PageRequest.of(0, 20);
                UserDetailDto userDetailDto = UserDetailDto.builder()
                                .id(userId)
                                .email("test@example.com")
                                .username("Test User")
                                .type(UserType.USER)
                                .isActive(true)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();

                Page<UserDetailDto> userPage = new PageImpl<>(List.of(userDetailDto), pageable, 1);

                // Setup request context for URL generation
                MockHttpServletRequest request = new MockHttpServletRequest();
                request.setRequestURI("/api/v1/admin/users");
                request.setMethod("GET");
                RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

                when(adminUserService.listUsers(
                                null, null, null, null, null, null, null, pageable))
                                .thenReturn(userPage);

                // When: List users
                ResponseEntity<RestResponse<PageResponse<UserListResponse>>> response = adminUserController.listUsers(
                                null, null, null, null, null, null, null, pageable);

                // Then: Verify response
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getCount()).isEqualTo(1);
                assertThat(response.getBody().getBody().getResults()).hasSize(1);
                assertThat(response.getBody().getBody().getResults().get(0).getId()).isEqualTo(userId);
                assertThat(response.getBody().getBody().getResults().get(0).getEmail()).isEqualTo("test@example.com");
                verify(adminUserService, times(1)).listUsers(
                                null, null, null, null, null, null, null, pageable);
        }

        /**
         * Tests successful retrieval of user list with filters.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Users exist and filters are provided</li>
         * <li><strong>When</strong>: List users endpoint is called with filters</li>
         * <li><strong>Then</strong>: Service is called with correct filter
         * parameters</li>
         * </ol>
         */
        @Test
        void testListUsers_WithFilters() {
                // Given: Users exist and filters are provided
                String keyword = "test";
                UserType type = UserType.USER;
                Boolean isActive = true;
                Pageable pageable = PageRequest.of(0, 20);
                UserDetailDto userDetailDto = UserDetailDto.builder()
                                .id(userId)
                                .email("test@example.com")
                                .username("Test User")
                                .type(UserType.USER)
                                .isActive(true)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();

                Page<UserDetailDto> userPage = new PageImpl<>(List.of(userDetailDto), pageable, 1);

                // Setup request context for URL generation
                MockHttpServletRequest request = new MockHttpServletRequest();
                request.setRequestURI("/api/v1/admin/users");
                request.setMethod("GET");
                RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

                when(adminUserService.listUsers(
                                keyword, type, isActive, null, null, null, null, pageable))
                                .thenReturn(userPage);

                // When: List users with filters
                ResponseEntity<RestResponse<PageResponse<UserListResponse>>> response = adminUserController.listUsers(
                                keyword, type, isActive, null, null, null, null, pageable);

                // Then: Verify response
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                verify(adminUserService, times(1)).listUsers(
                                keyword, type, isActive, null, null, null, null, pageable);
        }

        /**
         * Tests pagination with next and previous URLs.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Multiple pages of users exist</li>
         * <li><strong>When</strong>: List users endpoint is called for a middle
         * page</li>
         * <li><strong>Then</strong>: Verify that next and previous URLs are generated
         * correctly</li>
         * </ol>
         */
        @Test
        void testListUsers_Pagination() {
                // Given: Multiple pages exist (page 1 of 3)
                Pageable pageable = PageRequest.of(1, 20);
                UserDetailDto userDetailDto = UserDetailDto.builder()
                                .id(userId)
                                .email("test@example.com")
                                .username("Test User")
                                .type(UserType.USER)
                                .isActive(true)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();

                Page<UserDetailDto> userPage = new PageImpl<>(List.of(userDetailDto), pageable, 50);

                // Setup request context for URL generation
                MockHttpServletRequest request = new MockHttpServletRequest();
                request.setRequestURI("/api/v1/admin/users");
                request.setMethod("GET");
                request.setParameter("page", "1");
                request.setParameter("size", "20");
                RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

                when(adminUserService.listUsers(
                                null, null, null, null, null, null, null, pageable))
                                .thenReturn(userPage);

                // When: List users (page 1)
                ResponseEntity<RestResponse<PageResponse<UserListResponse>>> response = adminUserController.listUsers(
                                null, null, null, null, null, null, null, pageable);

                // Then: Verify pagination
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getCount()).isEqualTo(50);
                assertThat(response.getBody().getBody().getNext()).isNotNull(); // Next page exists
                assertThat(response.getBody().getBody().getPrevious()).isNotNull(); // Previous page exists
                verify(adminUserService, times(1)).listUsers(
                                null, null, null, null, null, null, null, pageable);
        }

        /**
         * Tests successful administrator role grant endpoint delegation.
         */
        @Test
        void testGrantAdminRole_Success() {
                // When: Grant administrator role
                ResponseEntity<RestResponse<Void>> response = adminUserController.grantAdminRole(userId, authentication);

                // Then: Service receives actor and target user IDs
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
                verify(adminUserService, times(1)).grantAdminRole(10L, userId);
        }

        /**
         * Tests successful administrator role revoke endpoint delegation.
         */
        @Test
        void testRevokeAdminRole_Success() {
                // When: Revoke administrator role
                ResponseEntity<RestResponse<Void>> response = adminUserController.revokeAdminRole(userId, authentication);

                // Then: Service receives actor and target user IDs
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
                verify(adminUserService, times(1)).revokeAdminRole(10L, userId);
        }
}
