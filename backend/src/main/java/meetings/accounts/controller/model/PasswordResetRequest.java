package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 비밀번호 재설정 요청을 위한 DTO.
 *
 * <p>
 * 맥락: 사용자가 비밀번호를 잊어버려 이메일로 재설정 링크를 받고자 할 때 클라이언트로부터 전달받는다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>비밀번호 재설정 링크를 보낼 대상 이메일 주소 전달</li>
 *   <li>필수 값 및 이메일 형식 기본 검증</li>
 * </ul>
 *
 * Request DTO for password reset request.
 * 
 * <p>
 * This DTO is used to receive password reset requests from clients.
 * Contains the email address to send the password reset link to.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PasswordResetRequest {

    /**
     * 비밀번호 재설정을 요청할 이메일 주소.
     * 
     * <p>
     * 필수 필드이며, 유효한 이메일 형식이어야 한다.
     *
     * Email address to request password reset for.
     * 
     * <p>
     * This field is required and must be a valid email format.
     */
    @Schema(description = "비밀번호 재설정을 요청할 이메일 주소 / Email address to request password reset for", example = "user@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;
}
