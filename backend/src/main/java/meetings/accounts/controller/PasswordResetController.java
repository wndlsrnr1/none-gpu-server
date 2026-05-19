package meetings.accounts.controller;

import meetings.common.controller.RestResponse;
import meetings.accounts.controller.model.PasswordResetConfirmRequest;
import meetings.accounts.controller.model.PasswordResetRequest;
import meetings.accounts.service.PasswordResetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 비밀번호 재설정 관련 엔드포인트를 제공하는 REST API 컨트롤러.
 *
 * <p>
 * 맥락: 사용자가 비밀번호를 분실했을 때 이메일 인증을 통해 비밀번호를 새로 설정할 수 있도록 돕는다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>비밀번호 재설정 이메일 발송 요청 처리</li>
 *   <li>전달된 토큰을 통한 비밀번호 재설정 확인 및 실제 변경 처리</li>
 *   <li>보안상 이유로 사용자 존재 여부와 무관하게 성공 응답 반환(요청 단계)</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Client -> Controller -> PasswordResetService -> PasswordResetToken 생성 -> EmailService 메일 발송 -> Client 링크 클릭 -> Controller (Confirm) -> PasswordResetService -> User 비밀번호 변경
 *
 * <p>
 * 부작용: 재설정 완료 시 해당 사용자의 비밀번호가 업데이트되며, 사용된 재설정 토큰은 만료된다.
 *
 * REST API controller for password reset endpoints.
 * 
 * <p>
 * This controller provides HTTP APIs for password reset operations.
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
 * All business logic is processed through the {@link PasswordResetService}
 * interface.
 */
@RestController
@RequestMapping("/api/v1/auth/password/reset")
@RequiredArgsConstructor
@Tag(name = "account", description = "Account management API")
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    /**
     * 비밀번호 재설정을 위한 이메일 발송을 요청한다.
     *
     * <p>
     * 맥락: 사용자가 이메일 주소를 입력하여 비밀번호 재설정 링크를 받고자 할 때 호출된다.
     *
     * <p>
     * 데이터 흐름: Email -> PasswordResetService -> 토큰 생성 및 이메일 발송 -> 성공 응답
     *
     * Requests a password reset for the given email address.
     * 
     * <p>
     * This method handles POST requests to send a password reset email.
     * For security reasons, this method always returns successfully even if the
     * user does not exist.
     * 
     * <p>
     * HTTP request example:
     * 
     * <pre>{@code
     * POST /api/v1/auth/password/reset/request
     * {
     *   "email": "user@example.com"
     * }
     * }</pre>
     * 
     * <p>
     * Success response: 204 No Content
     * 
     * <p>
     * Error responses:
     * <ul>
     * <li>400 Bad Request: Invalid email format</li>
     * </ul>
     * 
     * @param request Password reset request containing email address (must not be
     *                null)
     * @return Success response (204 No Content)
     */
    @PostMapping("/request")
    @Operation(
            summary = "비밀번호 재설정 요청 / Request password reset",
            description = "주어진 이메일 주소로 비밀번호 재설정 이메일을 전송합니다. 보안상의 이유로 사용자가 존재하지 않아도 항상 성공 응답을 반환합니다. / Sends a password reset email to the given email address. For security reasons, this method always returns successfully even if the user does not exist."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "요청 성공 / Request successful"),
            @ApiResponse(responseCode = "400", description = "잘못된 이메일 형식 / Invalid email format")
    })
    public ResponseEntity<RestResponse<Void>> requestPasswordReset(
            @Valid @RequestBody PasswordResetRequest request) {
        passwordResetService.requestPasswordReset(request.getEmail());
        return ResponseEntity.status(HttpStatus.NO_CONTENT)
                .body(RestResponse.success());
    }

    /**
     * 토큰을 확인하고 새로운 비밀번호로 변경한다.
     *
     * <p>
     * 맥락: 사용자가 이메일로 받은 링크를 통해 새로운 비밀번호와 토큰을 전달하여 최종 변경을 시도할 때 호출된다.
     *
     * <p>
     * 데이터 흐름: Token, NewPassword -> PasswordResetService -> 토큰 유효성 검증 -> User 비밀번호 업데이트
     *
     * Confirms password reset using the provided token and sets a new password.
     * 
     * <p>
     * This method handles POST requests to reset password using the token from
     * email.
     * 
     * <p>
     * HTTP request example:
     * 
     * <pre>{@code
     * POST /api/v1/auth/password/reset/confirm
     * {
     *   "token": "abc123def456...",
     *   "newPassword": "newSecurePassword123"
     * }
     * }</pre>
     * 
     * <p>
     * Success response: 204 No Content
     * 
     * <p>
     * Error responses:
     * <ul>
     * <li>400 Bad Request: Invalid or expired token, invalid password format</li>
     * <li>404 Not Found: User account not found</li>
     * </ul>
     * 
     * @param request Password reset confirmation request containing token and new
     *                password (must not be null)
     * @return Success response (204 No Content)
     */
    @PostMapping("/confirm")
    @Operation(
            summary = "비밀번호 재설정 확인 / Confirm password reset",
            description = "제공된 토큰을 사용하여 비밀번호를 재설정합니다. 이메일에서 받은 토큰과 새 비밀번호를 사용합니다. / Resets password using the provided token. Uses the token from email and the new password."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "재설정 성공 / Reset successful"),
            @ApiResponse(responseCode = "400", description = "잘못되었거나 만료된 토큰, 또는 잘못된 비밀번호 형식 / Invalid or expired token, or invalid password format"),
            @ApiResponse(responseCode = "404", description = "사용자 계정을 찾을 수 없음 / User account not found")
    })
    public ResponseEntity<RestResponse<Void>> confirmPasswordReset(
            @Valid @RequestBody PasswordResetConfirmRequest request) {
        passwordResetService.confirmPasswordReset(request.getToken(), request.getNewPassword());
        return ResponseEntity.status(HttpStatus.NO_CONTENT)
                .body(RestResponse.success());
    }
}
