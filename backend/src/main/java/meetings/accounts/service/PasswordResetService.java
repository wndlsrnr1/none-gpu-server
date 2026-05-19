package meetings.accounts.service;

/**
 * Service interface for handling password reset business logic.
 * 
 * <p>
 * This interface defines the contract for password reset operations.
 * Following Effective Java Item 20 principle, it uses interfaces to separate contract from implementation.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Password reset request handling</li>
 * <li>Password reset token validation</li>
 * <li>Password reset confirmation</li>
 * <li>Transaction management</li>
 * </ul>
 */
public interface PasswordResetService {

    /**
     * Requests a password reset for the given email address.
     * 
     * <p>
     * This method generates a secure token and sends a password reset email.
     * For security reasons, this method always returns successfully even if the user does not exist,
     * to prevent user enumeration attacks.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>If user exists, a reset token is generated and email is sent</li>
     * <li>If user does not exist, method returns without error (security)</li>
     * <li>Token expires after 1 hour</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>Token is saved to database</li>
     * <li>Email is sent asynchronously</li>
     * </ul>
     * 
     * @param email Email address to request password reset for (must not be null)
     */
    void requestPasswordReset(String email);

    /**
     * Confirms password reset using the provided token and sets a new password.
     * 
     * <p>
     * This method validates the token, checks if it's valid and not expired,
     * and updates the user's password.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Token must be valid (exists, not used, not expired)</li>
     * <li>User must exist and be active</li>
     * <li>New password must meet password policy requirements</li>
     * <li>Token is marked as used after successful reset</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>If an error occurs, all changes are automatically rolled back</li>
     * <li>On success, the user's password is updated and token is marked as used</li>
     * </ul>
     * 
     * @param token Token string from email (must not be null)
     * @param newPassword New password to set (must not be null, must meet password policy)
     * @throws meetings.common.exception.ClientException if token is invalid, expired, or user is not found
     */
    void confirmPasswordReset(String token, String newPassword);
}
