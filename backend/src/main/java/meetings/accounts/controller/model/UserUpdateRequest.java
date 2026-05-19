package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.accounts.service.model.UserUpdateRequestDto;

/**
 * 사용자 정보 수정을 위한 컨트롤러 DTO.
 *
 * <p>
 * 맥락: 사용자가 본인의 이름이나 전화번호를 변경하고자 할 때 사용된다. {@link meetings.accounts.controller.UserController#updateUser}에서 수신한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>수정할 사용자 이름 및 전화번호 정보 전달</li>
 *   <li>서비스 계층 DTO({@link UserUpdateRequestDto})로의 변환</li>
 *   <li>필드 길이 제한 검증</li>
 * </ul>
 *
 * Controller DTO for user update request.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "사용자 정보 수정 요청 / User Update Request")
public class UserUpdateRequest {

    /**
     * 수정할 사용자 이름.
     */
    @Size(max = 150)
    @Schema(description = "사용자 이름 / User Name", example = "홍길동")
    private String username;

    /**
     * 수정할 전화번호.
     */
    @Size(max = 20)
    @Schema(description = "전화번호 / Phone Number", example = "010-1234-5678")
    private String phoneNumber;

    /**
     * 서비스 DTO로 변환한다.
     *
     * <p>
     * 데이터 흐름: UserUpdateRequest (Controller) -> toDto() -> UserUpdateRequestDto (Service)
     *
     * Converts to Service DTO.
     * 
     * @return UserUpdateRequestDto instance
     */
    public UserUpdateRequestDto toDto() {
        return UserUpdateRequestDto.builder()
                .username(username)
                .phoneNumber(phoneNumber)
                .build();
    }
}
