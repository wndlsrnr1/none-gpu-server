package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.accounts.entity.UserType;
import meetings.accounts.service.model.UserDetailDto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for user detailed profile information.
 * 
 * <p>
 * This DTO represents the HTTP response body for the user profile detail
 * endpoint.
 * It contains comprehensive user information including basic info, timestamps,
 * and agreement information.
 * 
 * <p>
 * This DTO is designed to be extensible. When new fields need to be added in
 * the
 * future,
 * simply add the field to this DTO and update the {@code of()} method to map
 * the
 * new field from the Service DTO.
 * 
 * <p>
 * User information fields:
 * <ul>
 * <li>Basic info: id, email, username, type, isActive</li>
 * <li>Timestamps: createdAt, updatedAt</li>
 * <li>Agreement info: termsOfService, privacyPolicy, over14,
 * marketingOptIn</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDetailResponse {

    /** User ID. */
    @Schema(description = "사용자 ID / User ID", example = "1")
    private Long id;

    /** User email. */
    @Schema(description = "이메일 주소 / Email address", example = "user@example.com")
    private String email;

    /** User name. */
    @Schema(description = "사용자 이름 / Username", example = "홍길동")
    private String username;

    /** User phone number. */
    @Schema(description = "전화번호 / Phone number", example = "010-1234-5678")
    private String phoneNumber;

    /** User type. */
    @Schema(description = "사용자 타입 / User type", example = "USER")
    private UserType type;

    /** User roles included by the account type. */
    @Schema(description = "사용자 타입에 포함된 권한 목록 / Roles included by user type", example = "[\"USER\", \"ADMIN\"]")
    private List<UserType> roles;

    /** Account activation status. */
    @Schema(description = "계정 활성화 상태 / Account activation status", example = "true")
    private Boolean isActive;

    /** Account creation timestamp. */
    @Schema(description = "계정 생성 시각 / Account creation timestamp", example = "2024-01-15T10:30:00")
    private LocalDateTime createdAt;

    /** Account last update timestamp. */
    @Schema(description = "계정 마지막 수정 시각 / Account last update timestamp", example = "2024-01-20T14:45:00")
    private LocalDateTime updatedAt;

    /** Terms of service agreement status. */
    @Schema(description = "이용약관 동의 여부 / Terms of service agreement status", example = "true")
    private Boolean termsOfService;

    /** Privacy policy agreement status. */
    @Schema(description = "개인정보 처리방침 동의 여부 / Privacy policy agreement status", example = "true")
    private Boolean privacyPolicy;

    /** Age 14 or older agreement status. */
    @Schema(description = "만 14세 이상 동의 여부 / Age 14 or older agreement status", example = "true")
    private Boolean over14;

    /** Marketing consent status. */
    @Schema(description = "마케팅 수신 동의 여부 / Marketing consent status", example = "false")
    private Boolean marketingOptIn;

    /**
     * Creates a UserDetailResponse from a service DTO.
     * 
     * <p>
     * This method converts Service DTO to Controller DTO for HTTP response.
     * 
     * <p>
     * Extensibility: When new fields need to be added, simply add the field to
     * this DTO
     * and update this method to map the new field from the Service DTO.
     * 
     * @param dto Service DTO containing detailed user information (must not be
     *            null)
     * @return UserDetailResponse instance
     */
    public static UserDetailResponse of(UserDetailDto dto) {
        return UserDetailResponse.builder()
                .id(dto.getId())
                .email(dto.getEmail())
                .username(dto.getUsername())
                .phoneNumber(dto.getPhoneNumber())
                .type(dto.getType())
                .roles(dto.getRoles())
                .isActive(dto.getIsActive())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .termsOfService(dto.getTermsOfService())
                .privacyPolicy(dto.getPrivacyPolicy())
                .over14(dto.getOver14())
                .marketingOptIn(dto.getMarketingOptIn())
                .build();
    }
}
