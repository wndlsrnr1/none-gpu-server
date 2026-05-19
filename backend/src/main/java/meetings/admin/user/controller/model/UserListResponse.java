package meetings.admin.user.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.accounts.entity.UserType;
import meetings.accounts.service.model.UserDetailDto;

import java.time.LocalDateTime;

/**
 * 관리자용 사용자 목록 응답 모델
 *
 * <p>
 * 맥락: 관리자 페이지에서 사용자 목록을 조회할 때 각 사용자 레코드의 요약 정보를 반환하기 위해 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>사용자 식별자, 이메일, 이름, 타입, 활성 상태 및 생성/수정일 정보 보유</li>
 *   <li>상세 정보(약관 동의 등)를 제외한 경량화된 데이터 구조 제공</li>
 *   <li>서비스 DTO를 응답 모델로 변환하는 팩토리 메서드 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: UserDetailDto -> of() -> UserListResponse -> HTTP Response Body
 *
 * <p>
 * 부작용: 없음
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserListResponse {

    /** User ID. */
    @Schema(description = "사용자 ID / User ID", example = "1")
    private Long id;

    /** User email. */
    @Schema(description = "이메일 주소 / Email address", example = "user@example.com")
    private String email;

    /** User name. */
    @Schema(description = "사용자 이름 / Username", example = "홍길동")
    private String username;

    /** User type. */
    @Schema(description = "사용자 타입 / User type", example = "USER")
    private UserType type;

    /** Account activation status. */
    @Schema(description = "계정 활성화 상태 / Account activation status", example = "true")
    private Boolean isActive;

    /** Account creation timestamp. */
    @Schema(description = "계정 생성 시각 / Account creation timestamp", example = "2024-01-15T10:30:00")
    private LocalDateTime createdAt;

    /** Account last update timestamp. */
    @Schema(description = "계정 마지막 수정 시각 / Account last update timestamp", example = "2024-01-20T14:45:00")
    private LocalDateTime updatedAt;

    /**
     * Creates a UserListResponse from a service DTO.
     * 
     * <p>
     * This method converts Service DTO to Controller DTO for HTTP response.
     * Only basic user information is included, excluding agreement information.
     * 
     * @param dto Service DTO containing user information (must not be null)
     * @return UserListResponse instance
     */
    public static UserListResponse of(UserDetailDto dto) {
        return UserListResponse.builder()
                .id(dto.getId())
                .email(dto.getEmail())
                .username(dto.getUsername())
                .type(dto.getType())
                .isActive(dto.getIsActive())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
    }
}
