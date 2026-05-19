package meetings.accounts.service;

/**
 * Service interface for handling user logout operations.
 * 
 * <p>
 * This interface defines the contract for user logout business logic.
 * Following Effective Java Item 20 principle, it uses interfaces to separate
 * contract from implementation.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Blacklist refresh token on logout</li>
 * </ul>
 */
public interface LogoutService {

    /**
     * Logs out a user by blacklisting their refresh token.
     * 
     * <p>
     * This method blacklists the refresh token to prevent its reuse.
     * If the refresh token is null or empty, it is silently ignored.
     * 
     * @param refreshToken Refresh token to blacklist (may be null or empty)
     */
    void logout(String refreshToken);
}

