package meetings.accounts.service;

import meetings.accounts.service.model.UserDto;
import meetings.accounts.service.model.UserDetailDto;
import meetings.accounts.service.model.UserUpdateRequestDto;

/**
 * Service interface for handling user-related business logic.
 * 
 * <p>
 * This interface defines the contract for user business operations such as
 * account deletion. Following Effective Java Item 20 principle,
 * it uses interfaces to separate contract from implementation.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Account deletion with password verification</li>
 * <li>Account deletion eligibility checks</li>
 * <li>Transaction management</li>
 * <li>Data access through repositories</li>
 * </ul>
 * 
 * <p>
 * This interface is used by the controller layer, and implementation classes
 * access
 * the database through repositories. Implementation classes are automatically
 * injected
 * via Spring's dependency injection.
 * 
 * <p>
 * Implementation classes use {@code @Service} and {@code @Transactional}
 * annotations
 * to perform transaction management.
 */
public interface UserService {

    /**
     * Deletes a user account permanently (hard delete).
     * 
     * <p>
     * This method receives a user ID and current password, verifies the password,
     * checks if the account can be deleted, and then permanently deletes the
     * account
     * and all related data from the database.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>User must exist and be active</li>
     * <li>Current password must match</li>
     * <li>Account must pass deletion eligibility check</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>If an error occurs, all changes are automatically rolled back</li>
     * <li>On success, the user and related entities are permanently deleted</li>
     * </ul>
     * 
     * @param userId          ID of the user to delete (must not be null)
     * @param currentPassword Current password for verification (must not be null)
     * @throws meetings.common.exception.ClientException if password is incorrect,
     *                                                   user not found, or account
     *                                                   cannot be deleted
     */
    void deleteAccount(Long userId, String currentPassword);

    /**
     * Changes the password for a user account.
     * 
     * <p>
     * This method receives a user ID, current password, and new password, verifies
     * the current password,
     * and then updates the user's password to the new password.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>User must exist and be active</li>
     * <li>Current password must match</li>
     * <li>New password must meet password policy requirements</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>If an error occurs, all changes are automatically rolled back</li>
     * <li>On success, the user's password is updated in the database</li>
     * </ul>
     * 
     * @param userId          ID of the user to change password for (must not be
     *                        null)
     * @param currentPassword Current password for verification (must not be null)
     * @param newPassword     New password to set (must not be null)
     * @throws meetings.common.exception.ClientException if password is incorrect,
     *                                                   user not found, or account
     *                                                   is not active
     */
    void changePassword(Long userId, String currentPassword, String newPassword);

    /**
     * Checks if a user account can be deleted.
     * 
     * <p>
     * This method checks business rules to determine if the account can be deleted.
     * Currently, this is a stub method that always returns true.
     * 
     * <p>
     * Future implementation may check:
     * <ul>
     * <li>Active subscriptions</li>
     * <li>Pending orders</li>
     * <li>Active sessions</li>
     * <li>Other business constraints</li>
     * </ul>
     * 
     * @param userId ID of the user to check (must not be null)
     * @return true if the account can be deleted, false otherwise
     */
    boolean checkIfPossibleToDelete(Long userId);

    /**
     * Retrieves basic information of the current authenticated user.
     * 
     * <p>
     * This method retrieves the user information for the authenticated user
     * identified by the provided user ID. It is used to check login status
     * and display basic user profile information.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>User must exist</li>
     * <li>User must be active</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a read-only transaction</li>
     * <li>No data modification is performed</li>
     * </ul>
     * 
     * @param userId ID of the user to retrieve (must not be null)
     * @return UserDto containing user basic information
     * @throws meetings.common.exception.ClientException if user not found or
     *                                                   account is not active
     */
    UserDto getCurrentUser(Long userId);

    /**
     * Retrieves detailed profile information of the current authenticated user.
     * 
     * <p>
     * This method retrieves comprehensive user profile information including
     * basic user info, timestamps, and agreement information. It is used to
     * display the user's complete profile details.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>User must exist</li>
     * <li>User must be active</li>
     * <li>UserAgreement is optional (may be null if not completed)</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a read-only transaction</li>
     * <li>No data modification is performed</li>
     * </ul>
     * 
     * <p>
     * Extensibility: When new fields need to be added to the profile,
     * update the UserDetailDto and this method's implementation accordingly.
     * 
     * @param userId ID of the user to retrieve (must not be null)
     * @return UserDetailDto containing detailed user profile information
     * @throws meetings.common.exception.ClientException if user not found or
     *                                                   account is not active
     */
    UserDetailDto getUserProfileDetail(Long userId);

    /**
     * Updates user information (name, phone number).
     * 
     * <p>
     * This method updates the user's name and phone number.
     * Null or empty values in the DTO are ignored.
     * 
     * @param userId               ID of the user to update (must not be null)
     * @param userUpdateRequestDto Update request data
     * @throws meetings.common.exception.ClientException if user not found or not
     *                                                   active
     */
    void updateUser(Long userId, UserUpdateRequestDto userUpdateRequestDto);
}
