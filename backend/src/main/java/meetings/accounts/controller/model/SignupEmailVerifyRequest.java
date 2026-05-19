package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 이메일 인증 코드 확인을 위한 컨트롤러 DTO.
 *
 * <p>
 * 맥락: 사용자가 이메일로 받은 6자리 인증 코드를 입력하여 소유권을 증명하고자 할 때 클라이언트로부터 전달받는다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>인증 대상 이메일 주소 정보 전달</li>
 *   <li>사용자가 입력한 6자리 숫자 인증 코드 전달</li>
 *   <li>기본 필드 형식 검증 (이메일 형식, 6자리 숫자 여부)</li>
 * </ul>
 *
 * Controller DTO for email verification code verification.
 * 
 * <p>
 * This DTO is used when receiving email verification code verification requests from clients.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignupEmailVerifyRequest {
    
    /**
     * 인증할 이메일 주소.
     *
     * Email address to verify.
     */
    @Schema(description = "인증할 이메일 주소 / Email address to verify", example = "user@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Email is required.")
    @Email(message = "Invalid email format.")
    private String email;
    
    /**
     * 인증 코드.
     *
     * <p>
     * 6자리 숫자 형식이어야 한다.
     *
     * Verification code.
     * 
     * <p>
     * Must be a 6-digit number format.
     */
    @Schema(description = "인증 코드 (6자리 숫자) / Verification code (6-digit number)", example = "123456", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Verification code is required.")
    @Pattern(regexp = "^\\d{6}$", message = "Verification code must be 6 digits.")
    private String code;
}

