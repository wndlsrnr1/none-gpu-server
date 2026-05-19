package meetings.accounts.service;

import meetings.accounts.service.model.LoginRequestDto;
import meetings.accounts.service.model.LoginResponseDto;

/**
 * Service interface for handling user login operations.
 * 
 * <p>
 * This interface defines the contract for user login business logic.
 * Following Effective Java Item 20 principle, it uses interfaces to separate
 * contract from implementation.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>User authentication (email and password verification)</li>
 * <li>Account activation status verification</li>
 * <li>JWT token issuance</li>
 * <li>Refresh token reuse policy</li>
 * </ul>
 */
public interface LoginService {

    /**
     * Authenticates a user and issues JWT tokens.
     * 
     * <p>
     * This method validates the user's email and password, checks account
     * activation status, and issues access and refresh tokens. If a valid
     * refresh token is provided, it may be reused according to the token
     * rotation policy.
     * 
     * @param requestDto Login request containing email and password
     * @param refreshToken Optional refresh token to reuse (may be null)
     * @return LoginResponseDto containing access and refresh tokens
     * @throws meetings.common.exception.ClientException if authentication fails
     */
    LoginResponseDto login(LoginRequestDto requestDto, String refreshToken);
}

