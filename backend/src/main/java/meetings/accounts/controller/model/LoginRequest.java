package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.accounts.service.model.LoginRequestDto;

/**
 * 사용자 로그인을 위한 요청 DTO.
 *
 * <p>
 * 맥락: 로그인 엔드포인트({@link meetings.accounts.controller.LoginController})에서 클라이언트의 이메일 및 비밀번호를 수신할 때 사용된다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>인증에 필요한 이메일 주소 및 비밀번호 전달</li>
 *   <li>서비스 계층 DTO({@link LoginRequestDto})로의 변환</li>
 *   <li>필수 값 및 이메일 형식 기본 검증</li>
 * </ul>
 *
 * Request DTO for user login.
 * 
 * <p>
 * This DTO represents the HTTP request body for the login endpoint.
 * It contains email and password fields for user authentication.
 * 
 * <p>
 * Validation:
 * <ul>
 * <li>email: Must be a valid email format and not blank</li>
 * <li>password: Must not be blank</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    /**
     * 로그인에 사용되는 사용자 이메일 주소.
     * 유효한 이메일 형식이어야 한다.
     *
     * User email address used for login.
     * Must be a valid email format.
     */
    @Schema(description = "이메일 주소 / User email address", example = "user@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    private String email;

    /**
     * 인증을 위한 사용자 비밀번호.
     * 비어 있을 수 없다.
     *
     * User password for authentication.
     * Must not be blank.
     */
    @Schema(description = "비밀번호 / User password for authentication", example = "password123", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Password is required")
    private String password;

    /**
     * 컨트롤러 DTO를 서비스 DTO로 변환한다.
     *
     * <p>
     * 데이터 흐름: LoginRequest (Controller) -> toDto() -> LoginRequestDto (Service)
     *
     * Converts this controller DTO to a service DTO.
     * 
     * @return LoginRequestDto instance
     */
    public LoginRequestDto toDto() {
        return LoginRequestDto.builder()
                .email(email)
                .password(password)
                .build();
    }
}

