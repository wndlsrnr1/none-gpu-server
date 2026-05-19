package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for password change.
 * 
 * <p>
 * This DTO is used to receive password change requests from clients.
 * Contains the current password for verification and the new password.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PasswordChangeRequest {

    /**
     * Current password for verification.
     * 
     * <p>
     * This field is required to verify that the user is authorized to change the
     * password.
     */
    @Schema(description = "현재 비밀번호 / Current password for verification", example = "oldPassword123", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Current password is required")
    @Size(min = 1, max = 128, message = "Password length must be between 1 and 128 characters")
    private String currentPassword;

    /**
     * New password to set.
     * 
     * <p>
     * This field must meet the password policy requirements (minimum 8 characters).
     */
    @Schema(description = "새 비밀번호 / New password to set (minimum 8 characters)", example = "newSecurePassword456", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "New password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String newPassword;
}
