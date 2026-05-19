package meetings.accounts.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Service DTO for login request.
 * 
 * <p>
 * This DTO is used for data transfer between controller and service layers
 * for login operations. It contains email and password for user authentication.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequestDto {

    /**
     * User email address.
     */
    private String email;

    /**
     * User password.
     */
    private String password;
}

