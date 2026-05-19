package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for account deletion.
 * 
 * <p>
 * This DTO is used to receive account deletion requests from clients.
 * Contains the current password for verification.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AccountDeleteRequest {

    /**
     * Current password for verification.
     * 
     * <p>
     * This field is required to verify that the user is authorized to delete the
     * account.
     */
    @Schema(description = "현재 비밀번호 / Current password for verification", example = "mySecurePassword123", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Current password is required")
    @Size(min = 1, max = 128, message = "Password length must be between 1 and 128 characters")
    private String currentPassword;
}

