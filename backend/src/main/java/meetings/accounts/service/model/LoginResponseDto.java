package meetings.accounts.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Service DTO for login response.
 * 
 * <p>
 * This DTO is used for data transfer between service and controller layers
 * for login operations. It contains access and refresh tokens issued after
 * successful authentication.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponseDto {

    /**
     * Access token for API authentication.
     */
    private String accessToken;

    /**
     * Refresh token for obtaining new access tokens.
     */
    private String refreshToken;
}

