package meetings.accounts.controller;

import meetings.common.controller.RestResponse;
import meetings.accounts.controller.model.AccountDeleteRequest;
import meetings.accounts.controller.model.PasswordChangeRequest;
import meetings.accounts.controller.model.UserResponse;
import meetings.accounts.controller.model.UserDetailResponse;
import meetings.accounts.controller.model.UserUpdateRequest;
import meetings.accounts.service.UserService;
import meetings.accounts.utils.JwtAuthenticationUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 사용자 계정 관리를 위한 REST API 컨트롤러.
 *
 * <p>
 * 맥락: 로그인한 사용자가 본인의 프로필 조회, 정보 수정, 비밀번호 변경, 계정 삭제 등 계정 관련 작업을 수행할 때 사용된다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>사용자 기본 및 상세 프로필 정보 반환</li>
 *   <li>사용자 정보(이름, 전화번호 등) 수정 요청 처리</li>
 *   <li>비밀번호 변경 및 계정 삭제 요청 처리</li>
 *   <li>인증 객체에서 사용자 ID를 추출하여 서비스 계층으로 전달</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Client -> Controller (Authentication 추출) -> UserService -> Repository -> DB 조회/수정 -> Response DTO 반환
 *
 * <p>
 * 부작용: 회원 탈퇴 시 계정이 영구 삭제되거나 비활성화되며, 정보 수정 시 DB의 회원 정보가 갱신된다.
 *
 * REST API controller for user account management endpoints.
 * 
 * <p>
 * This controller provides HTTP APIs for user account operations such as
 * account deletion.
 * 
 * <p>
 * Controller responsibilities:
 * <ul>
 * <li>Receiving HTTP requests and extracting parameters</li>
 * <li>Delegating business logic processing to the service layer</li>
 * <li>Converting service results to HTTP response format</li>
 * </ul>
 * 
 * <p>
 * This controller does not contain business logic and only handles HTTP
 * request/response processing.
 * All business logic is processed through the {@link UserService} interface.
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "account", description = "Account management API")
public class UserController {

    private final UserService userService;

    /**
     * 현재 인증된 사용자의 기본 정보를 조회한다.
     *
     * <p>
     * 맥락: 클라이언트 애플리케이션에서 로그인 상태를 유지하거나 상단 바 등에 사용자의 이름을 표시하기 위해 호출한다.
     *
     * <p>
     * 데이터 흐름: Authentication -> UserId 추출 -> UserService 조회 -> UserResponse 반환
     *
     * Retrieves basic information of the current authenticated user.
     * 
     * <p>
     * This method handles GET requests to retrieve the authenticated user's basic
     * information.
     * Used to check login status and display basic user profile.
     * 
     * <p>
     * HTTP request example:
     * 
     * <pre>{@code
     * GET / api / v1 / users / me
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
     *     "isActive": true
     *   }
     * }
     * }</pre>
     * 
     * <p>
     * Error responses:
     * <ul>
     * <li>401 Unauthorized: Not authenticated</li>
     * <li>404 Not Found: Account not found or not active</li>
     * </ul>
     * 
     * @param authentication Authentication object containing user information (must
     *                       not be null)
     * @return Success response with user basic information (200 OK)
     */
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "현재 사용자 정보 조회 / Get current user information",
            description = "인증된 사용자의 기본 정보를 조회합니다. 로그인 상태 확인 및 기본 프로필 표시에 사용됩니다. / Retrieves basic information of the authenticated user. Used to check login status and display basic user profile."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
            @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
            @ApiResponse(responseCode = "404", description = "계정을 찾을 수 없거나 비활성화됨 / Account not found or not active")
    })
    public ResponseEntity<RestResponse<UserResponse>> getCurrentUser(
            Authentication authentication) {

        // Extract user ID from authentication
        Long userId = JwtAuthenticationUtils.getUserId(authentication);

        // Call service to get current user
        meetings.accounts.service.model.UserDto userDto = userService.getCurrentUser(userId);

        // Convert to response DTO
        UserResponse response = UserResponse.of(userDto);

        return ResponseEntity.ok(RestResponse.success(response));
    }

    /**
     * 현재 인증된 사용자의 상세 프로필 정보를 조회한다.
     *
     * <p>
     * 맥락: '마이페이지' 등에서 사용자의 상세 정보(가입일, 수정일, 약관 동의 현황 등)를 모두 보여줄 때 호출한다.
     *
     * <p>
     * 데이터 흐름: Authentication -> UserId 추출 -> UserService 조회 (User + UserAgreement) -> UserDetailResponse 반환
     *
     * Retrieves detailed profile information of the current authenticated user.
     * 
     * <p>
     * This method handles GET requests to retrieve the authenticated user's
     * detailed
     * profile information.
     * Used to display complete user profile including basic info, timestamps,
     * and agreement information.
     * 
     * <p>
     * HTTP request example:
     * 
     * <pre>{@code
     * GET / api / v1 / users / me / profile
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
     * <li>404 Not Found: Account not found or not active</li>
     * </ul>
     * 
     * <p>
     * Extensibility: When new fields need to be added to the profile,
     * update the UserDetailResponse DTO and the corresponding Service DTO.
     * The endpoint structure remains the same.
     * 
     * @param authentication Authentication object containing user information (must
     *                       not be null)
     * @return Success response with user detailed profile information (200 OK)
     */
    @GetMapping("/me/profile")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "현재 사용자 상세 프로필 조회 / Get current user detailed profile",
            description = "인증된 사용자의 상세 프로필 정보를 조회합니다. 기본 정보, 타임스탬프, 약관 동의 정보를 포함합니다. / Retrieves detailed profile information of the authenticated user. Includes basic info, timestamps, and agreement information."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
            @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
            @ApiResponse(responseCode = "404", description = "계정을 찾을 수 없거나 비활성화됨 / Account not found or not active")
    })
    public ResponseEntity<RestResponse<UserDetailResponse>> getUserProfileDetail(
            Authentication authentication) {

        // Extract user ID from authentication
        Long userId = JwtAuthenticationUtils.getUserId(authentication);

        // Call service to get user profile detail
        meetings.accounts.service.model.UserDetailDto userDetailDto = userService.getUserProfileDetail(userId);

        // Convert to response DTO
        UserDetailResponse response = UserDetailResponse.of(userDetailDto);

        return ResponseEntity.ok(RestResponse.success(response));
    }

    /**
     * 사용자 계정을 영구적으로 삭제(회원 탈퇴)한다.
     *
     * <p>
     * 맥락: 사용자가 회원 탈퇴를 요청할 때 호출되며, 본인 확인을 위해 현재 비밀번호를 다시 입력받는다.
     *
     * <p>
     * 데이터 흐름: UserId, CurrentPassword -> UserService -> 비밀번호 검증 -> 계정 상태 변경 또는 삭제 -> 응답 반환
     *
     * Deletes a user account permanently.
     * 
     * <p>
     * This method handles POST requests to delete the authenticated user's account.
     * Requires current password verification for security.
     * 
     * <p>
     * HTTP request example:
     * 
     * <pre>{@code
     * POST /api/v1/users/account/delete
     * {
     *   "currentPassword": "mySecurePassword123"
     * }
     * }</pre>
     * 
     * <p>
     * Success response: 204 No Content
     * 
     * <p>
     * Error responses:
     * <ul>
     * <li>400 Bad Request: Invalid password or validation error</li>
     * <li>401 Unauthorized: Not authenticated</li>
     * <li>403 Forbidden: Account cannot be deleted</li>
     * <li>404 Not Found: Account not found</li>
     * </ul>
     * 
     * @param request        Account deletion request containing current password
     *                       (must not be null)
     * @param authentication Authentication object containing user information (must
     *                       not be null)
     * @return Success response (204 No Content)
     */
    @PostMapping("/account/delete")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "계정 삭제 / Delete account",
            description = "인증된 사용자의 계정을 영구적으로 삭제합니다. 보안을 위해 현재 비밀번호 확인이 필요합니다. / Deletes the authenticated user's account permanently. Requires current password verification for security."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "삭제 성공 / Deletion successful"),
            @ApiResponse(responseCode = "400", description = "잘못된 비밀번호 또는 유효성 검사 실패 / Invalid password or validation error"),
            @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
            @ApiResponse(responseCode = "403", description = "계정 삭제 불가 / Account cannot be deleted"),
            @ApiResponse(responseCode = "404", description = "계정을 찾을 수 없음 / Account not found")
    })
    public ResponseEntity<RestResponse<Void>> deleteAccount(
            @Valid @RequestBody AccountDeleteRequest request,
            Authentication authentication) {

        // Extract user ID from authentication
        Long userId = JwtAuthenticationUtils.getUserId(authentication);

        // Call service to delete account
        userService.deleteAccount(userId, request.getCurrentPassword());

        return ResponseEntity.status(HttpStatus.NO_CONTENT)
                .body(RestResponse.success());
    }

    /**
     * 현재 인증된 사용자의 비밀번호를 변경한다.
     *
     * <p>
     * 맥락: 사용자가 보안을 위해 비밀번호를 변경하고자 할 때 호출된다. 현재 비밀번호 확인 절차를 포함한다.
     *
     * <p>
     * 데이터 흐름: UserId, CurrentPassword, NewPassword -> UserService -> 비밀번호 검증 및 변경 -> 응답 반환
     *
     * Changes the password for the authenticated user's account.
     * 
     * <p>
     * This method handles POST requests to change the authenticated user's
     * password.
     * Requires current password verification for security.
     * 
     * <p>
     * HTTP request example:
     * 
     * <pre>{@code
     * POST /api/v1/users/password/change
     * {
     *   "currentPassword": "oldPassword123",
     *   "newPassword": "newSecurePassword456"
     * }
     * }</pre>
     * 
     * <p>
     * Success response: 204 No Content
     * 
     * <p>
     * Error responses:
     * <ul>
     * <li>400 Bad Request: Invalid password or validation error</li>
     * <li>401 Unauthorized: Not authenticated</li>
     * <li>404 Not Found: Account not found</li>
     * </ul>
     * 
     * @param request        Password change request containing current password and
     *                       new password
     *                       (must not be null)
     * @param authentication Authentication object containing user information (must
     *                       not be null)
     * @return Success response (204 No Content)
     */
    @PostMapping("/password/change")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "비밀번호 변경 / Change password",
            description = "인증된 사용자의 비밀번호를 변경합니다. 보안을 위해 현재 비밀번호 확인이 필요합니다. / Changes the password for the authenticated user's account. Requires current password verification for security."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "변경 성공 / Change successful"),
            @ApiResponse(responseCode = "400", description = "잘못된 비밀번호 또는 유효성 검사 실패 / Invalid password or validation error"),
            @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
            @ApiResponse(responseCode = "404", description = "계정을 찾을 수 없음 / Account not found")
    })
    public ResponseEntity<RestResponse<Void>> changePassword(
            @Valid @RequestBody PasswordChangeRequest request,
            Authentication authentication) {

        // Extract user ID from authentication
        Long userId = JwtAuthenticationUtils.getUserId(authentication);

        // Call service to change password
        userService.changePassword(userId, request.getCurrentPassword(), request.getNewPassword());

        return ResponseEntity.status(HttpStatus.NO_CONTENT)
                .body(RestResponse.success());
    }

    /**
     * 사용자 정보(이름, 전화번호 등)를 수정한다.
     *
     * <p>
     * 맥락: 사용자가 본인의 프로필 정보를 업데이트할 때 호출된다.
     *
     * <p>
     * 데이터 흐름: UserUpdateRequest -> Service DTO 변환 -> UserService -> DB 업데이트 -> 응답 반환
     *
     * Updates user information (name, phone number).
     * 
     * <p>
     * This method handles PATCH requests to update the authenticated user's information.
     * Null or empty values in the request body are ignored.
     * 
     * @param request        Update request data
     * @param authentication Authentication object
     * @return Success response (200 OK)
     */
    @PatchMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "사용자 정보 수정 / Update user information",
            description = "인증된 사용자의 이름과 전화번호를 수정합니다. Null 또는 빈 값은 무시됩니다. / Updates the authenticated user's name and phone number. Null or empty values are ignored."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "수정 성공 / Update successful"),
            @ApiResponse(responseCode = "400", description = "유효성 검사 실패 / Validation error"),
            @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
            @ApiResponse(responseCode = "404", description = "계정을 찾을 수 없음 / Account not found")
    })
    public ResponseEntity<RestResponse<Void>> updateUser(
            @Valid @RequestBody UserUpdateRequest request,
            Authentication authentication) {

        // Extract user ID from authentication
        Long userId = JwtAuthenticationUtils.getUserId(authentication);

        // Call service to update user
        userService.updateUser(userId, request.toDto());

        return ResponseEntity.ok(RestResponse.success());
    }
}
