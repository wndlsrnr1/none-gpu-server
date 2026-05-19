package meetings.admin.user.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 관리자용 사용자 생성 요청 DTO
 *
 * <p>
 * 맥락: 서비스 계층에서 관리자에 의한 신규 사용자 계정 생성을 위해 사용되는 데이터 전달 객체입니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>생성할 사용자의 이메일, 이름, 평문 비밀번호 데이터 보유</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: AdminUserCreateRequest -> toDto() -> AdminUserCreateRequestDto -> Service -> Entity 생성
 *
 * <p>
 * 부작용: 서비스 계층에서 비밀번호 암호화 후 엔티티로 변환됨
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserCreateRequestDto {
    private String email;
    private String username;
    private String password;
}
