package meetings.admin.user.controller.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.admin.user.service.model.AdminUserCreateRequestDto;

/**
 * 관리자용 사용자 생성 요청 모델
 *
 * <p>
 * 맥락: 관리자가 수동으로 신규 사용자를 등록할 때 클라이언트로부터 전달받는 데이터 모델입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>이메일 형식, 사용자 이름 길이, 비밀번호 복잡도 등 제약 조건 검증</li>
 *   <li>컨트롤러 계층의 요청 데이터를 서비스 계층의 DTO로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: HTTP Request Body -> AdminUserCreateRequest -> toDto() -> AdminUserCreateRequestDto
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserCreateRequest {

    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Size(min = 1, max = 150)
    private String username;

    @NotBlank
    @Size(min = 8, max = 128)
    private String password;

    /**
     * Converts to Service DTO.
     *
     * @return AdminUserCreateRequestDto
     */
    public AdminUserCreateRequestDto toDto() {
        return AdminUserCreateRequestDto.builder()
                .email(email)
                .username(username)
                .password(password)
                .build();
    }
}
