package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 비밀번호 재설정 확인을 위한 요청 DTO.
 *
 * <p>
 * 맥락: 사용자가 이메일로 받은 재설정 링크를 클릭하여 새로운 비밀번호를 설정할 때 클라이언트로부터 전달받는다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>비밀번호 재설정 토큰 전달</li>
 *   <li>새롭게 설정할 비밀번호 전달</li>
 *   <li>필수 값 및 비밀번호 최소 길이(8자) 검증</li>
 * </ul>
 *
 * Request DTO for password reset confirmation.
 * 
 * <p>
 * This DTO is used to receive password reset confirmation from clients.
 * Contains the reset token from email and the new password.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PasswordResetConfirmRequest {

    /**
     * 이메일에서 받은 비밀번호 재설정 토큰.
     * 
     * <p>
     * 필수 필드이며, 유효하고 사용되지 않은 만료되지 않은 토큰이어야 한다.
     *
     * Password reset token received from email.
     * 
     * <p>
     * This field is required and must match a valid, unused, and unexpired token.
     */
    @Schema(description = "이메일에서 받은 비밀번호 재설정 토큰 / Password reset token received from email", example = "abc123def456...", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Token is required")
    private String token;

    /**
     * 새로 설정할 비밀번호.
     * 
     * <p>
     * 비밀번호 정책(최소 8자)을 만족해야 한다.
     *
     * New password to set.
     * 
     * <p>
     * This field must meet the password policy requirements (minimum 8 characters).
     */
    @Schema(description = "새 비밀번호 (최소 8자) / New password to set (minimum 8 characters)", example = "newSecurePassword123", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "New password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String newPassword;
}
