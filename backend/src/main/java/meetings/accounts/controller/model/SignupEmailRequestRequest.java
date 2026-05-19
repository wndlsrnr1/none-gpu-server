package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 이메일 인증 코드 요청을 위한 컨트롤러 DTO.
 *
 * <p>
 * 맥락: 사용자가 회원가입을 시작할 때, 본인의 이메일로 인증 번호 발송을 요청하기 위해 클라이언트로부터 전달받는다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>인증 코드를 발송할 대상 이메일 주소 전달</li>
 *   <li>기본 필드 형식 검증 (필수 값, 이메일 형식)</li>
 * </ul>
 *
 * Controller DTO for email verification code request.
 * 
 * <p>
 * This DTO is used when receiving email verification code requests from clients.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignupEmailRequestRequest {
    
    /**
     * 인증 코드를 받을 이메일 주소.
     * 
     * <p>
     * 유효한 이메일 형식이어야 한다.
     *
     * Email address to receive the verification code.
     * 
     * <p>
     * Validates that the email format is correct.
     */
    @Schema(description = "인증 코드를 받을 이메일 주소 / Email address to receive the verification code", example = "user@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Email is required.")
    @Email(message = "Invalid email format.")
    private String email;
}

