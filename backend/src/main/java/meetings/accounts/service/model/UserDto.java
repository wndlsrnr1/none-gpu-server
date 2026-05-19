package meetings.accounts.service.model;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.utils.UserAuthorityUtils;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Service DTO containing user information.
 * 
 * <p>
 * This DTO is used in the service layer when transferring user information.
 * Converted from Entity and then converted again to Controller DTO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    
    /** User ID. */
    private Long id;
    
    /** User email. */
    private String email;
    
    /** User name. */
    private String username;
    
    /** User type. */
    private UserType type;

    /** User roles included by the account type. */
    private List<UserType> roles;
    
    /** Account activation status. */
    private Boolean isActive;
    
    /**
     * Creates a UserDto from a User entity.
     * 
     * @param user User entity (must not be null)
     * @return Created UserDto
     */
    public static UserDto of(User user) {
        return UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .username(user.getName())
                .type(user.getType())
                .roles(UserAuthorityUtils.rolesFor(user.getType()))
                .isActive(user.getIsActive())
                .build();
    }
}
