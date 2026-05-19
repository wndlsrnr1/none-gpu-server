package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.accounts.entity.UserType;
import meetings.accounts.service.model.UserDto;

import java.util.List;

/**
 * Response DTO for user basic information.
 * 
 * <p>
 * This DTO represents the HTTP response body for the user basic info endpoint.
 * It contains essential user information that can be used to check login status
 * and display basic user profile.
 * 
 * <p>
 * User information fields:
 * <ul>
 * <li>id: User unique identifier</li>
 * <li>email: User email address</li>
 * <li>username: User display name</li>
 * <li>type: User type (ADMIN, USER)</li>
 * <li>isActive: Account activation status</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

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

    /** User roles included by the account type. */
    @Schema(description = "사용자 타입에 포함된 권한 목록 / Roles included by user type", example = "[\"USER\", \"ADMIN\"]")
    private List<UserType> roles;

    /** Account activation status. */
    @Schema(description = "계정 활성화 상태 / Account activation status", example = "true")
    private Boolean isActive;

    /**
     * Creates a UserResponse from a service DTO.
     * 
     * @param dto Service DTO containing user information (must not be null)
     * @return UserResponse instance
     */
    public static UserResponse of(UserDto dto) {
        return UserResponse.builder()
                .id(dto.getId())
                .email(dto.getEmail())
                .username(dto.getUsername())
                .type(dto.getType())
                .roles(dto.getRoles())
                .isActive(dto.getIsActive())
                .build();
    }
}
