package meetings.accounts.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Service DTO for signup completion request.
 * 
 * <p>
 * This DTO is used in the service layer when processing signup completion requests.
 * Converted from Controller DTO and passed to the service layer.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignupCompleteRequestDto {
    
    /** User email. */
    private String email;
    
    /** User password (plain text). */
    private String password;
    
    /** User name. */
    private String name;
    
    /** Terms of service agreement status. */
    private Boolean termsOfService;
    
    /** Privacy policy agreement status. */
    private Boolean privacyPolicy;
    
    /** Age 14 or older agreement status. */
    private Boolean over14;
    
    /** Marketing consent status (optional). */
    private Boolean marketingOptIn;
}

