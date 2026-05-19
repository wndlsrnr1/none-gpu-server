package meetings.admin.user.controller;

import jakarta.validation.Valid;
import meetings.common.controller.RestResponse;
import meetings.common.controller.PageResponse;
import meetings.admin.user.service.AdminUserService;
import meetings.admin.user.controller.model.AdminUserCreateRequest;
import meetings.admin.user.controller.model.UserListResponse;
import meetings.accounts.controller.model.UserDetailResponse;
import meetings.accounts.entity.UserType;
import meetings.accounts.utils.JwtAuthenticationUtils;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 관리자용 사용자 관리 컨트롤러
 *
 * <p>
 * 맥락: 관리자 페이지(백오피스)에서 시스템의 사용자 계정을 생성, 조회, 정지 및 재활성화하기 위해 호출됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>관리자에 의한 사용자 직접 생성 (이메일 인증 생략)</li>
 *   <li>필터링(검색어, 타입, 활성 상태, 기간 등)이 포함된 사용자 목록 페이징 조회</li>
 *   <li>특정 사용자의 상세 프로필(약관 동의 내역 포함) 정보 제공</li>
 *   <li>사용자 계정의 서비스 이용 정지(suspend) 및 복구(reactivate)</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: 관리자 요청(HTTP) -> Controller -> AdminUserService -> DB 반영 및 결과 반환
 *
 * <p>
 * 부작용: 계정 정지 시 해당 사용자의 로그인 및 서비스 이용이 즉시 차단됨
 */
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@Tag(name = "admin/account", description = "Admin account management API")
public class AdminUserController {

        private final AdminUserService adminUserService;

        /**
         * Creates a new user account by admin.
         * 
         * <p>
         * This method creates a user account directly without email verification.
         * 
         * @param request Request containing email, username, and password
         * @return Success response with created user info (201 Created)
         */
        @PostMapping
        @Operation(summary = "사용자 생성 (관리자) / Create user (admin)", description = "관리자가 사용자 계정을 직접 생성합니다. 이메일 인증 과정을 생략합니다. / Admin creates a user account directly, skipping email verification.")
        @ApiResponses({
                        @ApiResponse(responseCode = "201", description = "생성 성공 / Creation successful"),
                        @ApiResponse(responseCode = "400", description = "입력값 유효성 오류 / Validation error"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "관리자 권한 없음 / Not admin user"),
                        @ApiResponse(responseCode = "409", description = "이메일 중복 / Email already exists")
        })
        @PreAuthorize("hasRole('ADMIN')")
        public ResponseEntity<RestResponse<UserDetailResponse>> createUser(
                        @Valid @RequestBody AdminUserCreateRequest request) {

                meetings.accounts.service.model.UserDetailDto userDto = adminUserService.createUser(request.toDto());
                UserDetailResponse response = UserDetailResponse.of(userDto);

                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(RestResponse.success(response));
        }

        /**
         * Retrieves a paginated list of users with filters for admin purposes.
         * 
         * <p>
         * This method handles GET requests to retrieve a paginated list of users with
         * support for filtering, searching, and sorting.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * GET /api/v1/admin/users?keyword=test&type=USER&isActive=true&page=0&size=20&sort=createdAt&direction=desc
         * }</pre>
         * 
         * <p>
         * Success response: 200 OK
         * 
         * <pre>{@code
         * {
         *   "errorCode": null,
         *   "errorMessage": null,
         *   "body": {
         *     "count": 100,
         *     "next": "http://example.com/api/v1/admin/users?page=2&size=20&keyword=test",
         *     "previous": null,
         *     "results": [
         *       {
         *         "id": 1,
         *         "email": "user@example.com",
         *         "username": "홍길동",
         *         "type": "USER",
         *         "isActive": true,
         *         "createdAt": "2024-01-15T10:30:00",
         *         "updatedAt": "2024-01-20T14:45:00"
         *       }
         *     ]
         *   }
         * }
         * }</pre>
         * 
         * <p>
         * Query parameters:
         * <ul>
         * <li>keyword: Search in email or username (optional)</li>
         * <li>type: Filter by user type - ADMIN or USER (optional)</li>
         * <li>isActive: Filter by active status - true or false (optional)</li>
         * <li>createdAtFrom: Filter by creation date from (ISO 8601 format,
         * optional)</li>
         * <li>createdAtTo: Filter by creation date to (ISO 8601 format, optional)</li>
         * <li>updatedAtFrom: Filter by update date from (ISO 8601 format,
         * optional)</li>
         * <li>updatedAtTo: Filter by update date to (ISO 8601 format, optional)</li>
         * <li>page: Page number (0-based, default: 0, optional)</li>
         * <li>size: Page size (default: 20, max: 100, optional)</li>
         * <li>sort: Sort field - email, username, createdAt, updatedAt (optional)</li>
         * <li>direction: Sort direction - asc or desc (default: asc, optional)</li>
         * </ul>
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>401 Unauthorized: Not authenticated</li>
         * <li>403 Forbidden: Not admin user</li>
         * </ul>
         * 
         * @param keyword       Search keyword for email or username (optional)
         * @param type          User type filter (optional)
         * @param isActive      Active status filter (optional)
         * @param createdAtFrom Creation date range start (optional)
         * @param createdAtTo   Creation date range end (optional)
         * @param updatedAtFrom Update date range start (optional)
         * @param updatedAtTo   Update date range end (optional)
         * @param pageable      Pageable object for pagination and sorting
         *                      (automatically bound)
         * @return Success response with paginated user list (200 OK)
         */
        @GetMapping
        @PreAuthorize("hasRole('ADMIN')")
        @Operation(summary = "사용자 목록 조회 (관리자) / Get user list (admin)", description = "필터링, 검색, 정렬을 지원하는 페이지네이션된 사용자 목록을 조회합니다. 관리자 전용 엔드포인트입니다. / Retrieves a paginated list of users with support for filtering, searching, and sorting. Admin-only endpoint.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "관리자 권한 없음 / Not admin user")
        })
        public ResponseEntity<RestResponse<PageResponse<UserListResponse>>> listUsers(
                        @Parameter(description = "검색 키워드 (이메일 또는 사용자 이름) / Search keyword for email or username", example = "test") @RequestParam(required = false) String keyword,
                        @Parameter(description = "사용자 타입 필터 (ADMIN 또는 USER) / User type filter (ADMIN or USER)", example = "USER") @RequestParam(required = false) UserType type,
                        @Parameter(description = "활성화 상태 필터 (true 또는 false) / Active status filter (true or false)", example = "true") @RequestParam(required = false) Boolean isActive,
                        @Parameter(description = "생성일 시작 범위 (ISO 8601 형식) / Creation date range start (ISO 8601 format)", example = "2024-01-01T00:00:00") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime createdAtFrom,
                        @Parameter(description = "생성일 종료 범위 (ISO 8601 형식) / Creation date range end (ISO 8601 format)", example = "2024-12-31T23:59:59") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime createdAtTo,
                        @Parameter(description = "수정일 시작 범위 (ISO 8601 형식) / Update date range start (ISO 8601 format)", example = "2024-01-01T00:00:00") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime updatedAtFrom,
                        @Parameter(description = "수정일 종료 범위 (ISO 8601 형식) / Update date range end (ISO 8601 format)", example = "2024-12-31T23:59:59") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime updatedAtTo,
                        @Parameter(description = "페이지네이션 및 정렬 파라미터 (page, size, sort, direction) / Pagination and sorting parameters") Pageable pageable) {

                // Call service to get paginated user list
                Page<meetings.accounts.service.model.UserDetailDto> userPage = adminUserService.listUsers(
                                keyword, type, isActive,
                                createdAtFrom, createdAtTo,
                                updatedAtFrom, updatedAtTo,
                                pageable);

                // Convert UserDetailDto to UserListResponse
                List<UserListResponse> results = userPage.getContent().stream()
                                .map(UserListResponse::of)
                                .collect(Collectors.toList());

                // Convert to PageResponse (Django-style)
                PageResponse<UserListResponse> pageResponse = PageResponse.of(userPage, results);

                return ResponseEntity.ok(RestResponse.success(pageResponse));
        }

        /**
         * Retrieves detailed information of a user for admin purposes.
         * 
         * <p>
         * This method handles GET requests to retrieve detailed user profile
         * information.
         * Unlike regular user profile retrieval, this endpoint allows admins to view
         * inactive users as well.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * GET / api / v1 / admin / users / 1
         * }</pre>
         * 
         * <p>
         * Success response: 200 OK
         * 
         * <pre>{@code
         * {
         *   "errorCode": null,
         *   "errorMessage": null,
         *   "body": {
         *     "id": 1,
         *     "email": "user@example.com",
         *     "username": "홍길동",
         *     "type": "USER",
         *     "isActive": true,
         *     "createdAt": "2024-01-15T10:30:00",
         *     "updatedAt": "2024-01-20T14:45:00",
         *     "termsOfService": true,
         *     "privacyPolicy": true,
         *     "over14": true,
         *     "marketingOptIn": false
         *   }
         * }
         * }</pre>
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>401 Unauthorized: Not authenticated</li>
         * <li>403 Forbidden: Not admin user</li>
         * <li>404 Not Found: User not found</li>
         * </ul>
         * 
         * <p>
         * Difference from regular user profile retrieval:
         * <ul>
         * <li>Regular users cannot view inactive accounts (throws exception)</li>
         * <li>Admins can view both active and inactive accounts</li>
         * </ul>
         * 
         * @param userId ID of the user to retrieve (must not be null)
         * @return Success response with user detailed profile information (200 OK)
         */
        @GetMapping("/{userId}")
        @PreAuthorize("hasRole('ADMIN')")
        @Operation(summary = "사용자 상세 정보 조회 (관리자) / Get user detail (admin)", description = "관리자용 사용자 상세 프로필 정보를 조회합니다. 일반 사용자 프로필 조회와 달리 비활성화된 계정도 조회할 수 있습니다. / Retrieves detailed user profile information for admin purposes. Unlike regular user profile retrieval, this endpoint allows admins to view inactive users as well.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "관리자 권한 없음 / Not admin user"),
                        @ApiResponse(responseCode = "404", description = "사용자를 찾을 수 없음 / User not found")
        })
        public ResponseEntity<RestResponse<UserDetailResponse>> getUserDetail(
                        @Parameter(description = "조회할 사용자 ID / ID of the user to retrieve", example = "1", required = true) @PathVariable Long userId) {

                // Call service to get user detail
                meetings.accounts.service.model.UserDetailDto userDetailDto = adminUserService.getUserDetail(userId);

                // Convert to response DTO
                UserDetailResponse response = UserDetailResponse.of(userDetailDto);

                return ResponseEntity.ok(RestResponse.success(response));
        }

        /**
         * Suspends a user account.
         * 
         * <p>
         * This method handles POST requests to suspend a user account by setting
         * isActive to false.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * POST / api / v1 / admin / users / 1 / suspend
         * }</pre>
         * 
         * <p>
         * Success response: 204 No Content
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>404 Not Found: User not found</li>
         * </ul>
         * 
         * @param userId ID of the user to suspend (must not be null)
         * @return Success response (204 No Content)
         */
        @PostMapping("/{userId}/suspend")
        @PreAuthorize("hasRole('ADMIN')")
        @Operation(summary = "사용자 계정 정지 / Suspend user account", description = "사용자 계정을 정지합니다. isActive를 false로 설정합니다. / Suspends a user account by setting isActive to false.")
        @ApiResponses({
                        @ApiResponse(responseCode = "204", description = "정지 성공 / Suspension successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "관리자 권한 없음 / Not admin user"),
                        @ApiResponse(responseCode = "404", description = "사용자를 찾을 수 없음 / User not found")
        })
        public ResponseEntity<RestResponse<Void>> suspendAccount(
                        @Parameter(description = "정지할 사용자 ID / ID of the user to suspend", example = "1", required = true) @PathVariable Long userId) {

                adminUserService.suspendAccount(userId);

                return ResponseEntity.status(HttpStatus.NO_CONTENT)
                                .body(RestResponse.success());
        }

        /**
         * Reactivates a user account.
         * 
         * <p>
         * This method handles POST requests to reactivate a user account by setting
         * isActive to true.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * POST / api / v1 / admin / users / 1 / reactivate
         * }</pre>
         * 
         * <p>
         * Success response: 204 No Content
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>404 Not Found: User not found</li>
         * </ul>
         * 
         * @param userId ID of the user to reactivate (must not be null)
         * @return Success response (204 No Content)
         */
        @PostMapping("/{userId}/reactivate")
        @PreAuthorize("hasRole('ADMIN')")
        @Operation(summary = "사용자 계정 재활성화 / Reactivate user account", description = "정지된 사용자 계정을 재활성화합니다. isActive를 true로 설정합니다. / Reactivates a user account by setting isActive to true.")
        @ApiResponses({
                        @ApiResponse(responseCode = "204", description = "재활성화 성공 / Reactivation successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "관리자 권한 없음 / Not admin user"),
                        @ApiResponse(responseCode = "404", description = "사용자를 찾을 수 없음 / User not found")
        })
        public ResponseEntity<RestResponse<Void>> reactivateAccount(
                        @Parameter(description = "재활성화할 사용자 ID / ID of the user to reactivate", example = "1", required = true) @PathVariable Long userId) {

                adminUserService.reactivateAccount(userId);

                return ResponseEntity.status(HttpStatus.NO_CONTENT)
                                .body(RestResponse.success());
        }

        /**
         * Grants administrator role to a user account.
         *
         * @param userId         ID of the user to promote
         * @param authentication Current administrator authentication
         * @return Success response (204 No Content)
         */
        @PostMapping("/{userId}/admin-role/grant")
        @PreAuthorize("hasRole('ADMIN')")
        @Operation(summary = "관리자 권한 부여 / Grant administrator role", description = "활성 관리자가 다른 사용자에게 시스템 관리자 권한을 부여합니다. / Active administrator grants system administrator role to another user.")
        @ApiResponses({
                        @ApiResponse(responseCode = "204", description = "권한 부여 성공 / Grant successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "관리자 권한 없음 또는 본인 변경 시도 / Forbidden"),
                        @ApiResponse(responseCode = "404", description = "사용자를 찾을 수 없음 / User not found")
        })
        public ResponseEntity<RestResponse<Void>> grantAdminRole(
                        @Parameter(description = "관리자 권한을 부여할 사용자 ID / ID of the user to promote", example = "1", required = true) @PathVariable Long userId,
                        Authentication authentication) {

                Long actorUserId = JwtAuthenticationUtils.getUserId(authentication);
                adminUserService.grantAdminRole(actorUserId, userId);

                return ResponseEntity.status(HttpStatus.NO_CONTENT)
                                .body(RestResponse.success());
        }

        /**
         * Revokes administrator role from a user account.
         *
         * @param userId         ID of the administrator to demote
         * @param authentication Current administrator authentication
         * @return Success response (204 No Content)
         */
        @PostMapping("/{userId}/admin-role/revoke")
        @PreAuthorize("hasRole('ADMIN')")
        @Operation(summary = "관리자 권한 취소 / Revoke administrator role", description = "활성 관리자가 다른 관리자의 시스템 관리자 권한을 취소합니다. 본인과 마지막 활성 관리자는 취소할 수 없습니다. / Active administrator revokes system administrator role from another administrator. Self and last active administrator revocation are blocked.")
        @ApiResponses({
                        @ApiResponse(responseCode = "204", description = "권한 취소 성공 / Revoke successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "관리자 권한 없음, 본인 변경 시도 또는 마지막 관리자 보호 / Forbidden"),
                        @ApiResponse(responseCode = "404", description = "사용자를 찾을 수 없음 / User not found")
        })
        public ResponseEntity<RestResponse<Void>> revokeAdminRole(
                        @Parameter(description = "관리자 권한을 취소할 사용자 ID / ID of the administrator to demote", example = "1", required = true) @PathVariable Long userId,
                        Authentication authentication) {

                Long actorUserId = JwtAuthenticationUtils.getUserId(authentication);
                adminUserService.revokeAdminRole(actorUserId, userId);

                return ResponseEntity.status(HttpStatus.NO_CONTENT)
                                .body(RestResponse.success());
        }
}
