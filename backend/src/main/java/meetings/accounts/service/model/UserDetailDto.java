package meetings.accounts.service.model;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserAgreement;
import meetings.accounts.entity.UserType;
import meetings.accounts.utils.UserAuthorityUtils;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service DTO containing detailed user profile information.
 * 
 * <p>
 * This DTO is used in the service layer when transferring detailed user profile
 * information.
 * It includes basic user information, timestamps, and agreement information.
 * Converted from Entity and then converted again to Controller DTO.
 * 
 * <p>
 * This DTO is designed to be extensible. When new fields need to be added in
 * the
 * future,
 * simply add the field to this DTO and update the {@code of()} method to map
 * the
 * new field.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDetailDto {

    /** User ID. */
    private Long id;

    /** User email. */
    private String email;

    /** User name. */
    private String username;

    /** User phone number. */
    private String phoneNumber;

    /** User type. */
    private UserType type;

    /** User roles included by the account type. */
    private List<UserType> roles;

    /** Account activation status. */
    private Boolean isActive;

    /** Account creation timestamp. */
    private LocalDateTime createdAt;

    /** Account last update timestamp. */
    private LocalDateTime updatedAt;

    /** Terms of service agreement status. */
    private Boolean termsOfService;

    /** Privacy policy agreement status. */
    private Boolean privacyPolicy;

    /** Age 14 or older agreement status. */
    private Boolean over14;

    /** Marketing consent status. */
    private Boolean marketingOptIn;

    /**
     * Creates a UserDetailDto from User and UserAgreement entities.
     * 
     * <p>
     * This method converts User and UserAgreement entities to UserDetailDto.
     * UserAgreement is optional and may be null if the user has not completed
     * the agreement process.
     * 
     * <p>
     * When UserAgreement is null, all agreement fields (termsOfService,
     * privacyPolicy, over14, marketingOptIn) are set to null.
     * 
     * <p>
     * Extensibility: When new fields need to be added, simply add the field to
     * this DTO
     * and update this method to map the new field from the entity.
     * 
     * @param user      User entity (must not be null)
     * @param agreement UserAgreement entity (may be null)
     * @return Created UserDetailDto
     */
    public static UserDetailDto of(User user, UserAgreement agreement) {
        return UserDetailDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .username(user.getName())
                .phoneNumber(user.getPhoneNumber())
                .type(user.getType())
                .roles(UserAuthorityUtils.rolesFor(user.getType()))
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .termsOfService(agreement != null ? agreement.getTermsOfService() : null)
                .privacyPolicy(agreement != null ? agreement.getPrivacyPolicy() : null)
                .over14(agreement != null ? agreement.getOver14() : null)
                .marketingOptIn(agreement != null ? agreement.getMarketingOptIn() : null)
                .build();
    }
}
