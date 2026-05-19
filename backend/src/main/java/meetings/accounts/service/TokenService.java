package meetings.accounts.service;

import meetings.accounts.entity.User;

import java.util.Map;

/**
 * Service interface for JWT token management.
 * 
 * <p>
 * This interface defines the contract for JWT token operations including
 * token issuance, validation, refresh, and blacklist management.
 * Following Effective Java Item 20 principle, it uses interfaces to separate
 * contract from implementation.
 * 
 * <p>
 * Service responsibilities:
 * <ul>
 * <li>Issue access and refresh tokens for users</li>
 * <li>Refresh access tokens using refresh tokens</li>
 * <li>Issue new access tokens from refresh tokens (for automatic refresh)</li>
 * <li>Blacklist refresh tokens</li>
 * <li>Check if tokens are blacklisted</li>
 * </ul>
 */
public interface TokenService {

    /**
     * Issues access and refresh tokens for a user.
     * 
     * @param user User entity for which to issue tokens
     * @return Map containing "access" and "refresh" token strings
     */
    Map<String, String> issueTokensForUser(User user);

    /**
     * Refreshes tokens using a refresh token.
     * 
     * <p>
     * This method validates the refresh token, issues a new access token,
     * and optionally rotates the refresh token if rotation is enabled.
     * 
     * @param refreshToken Refresh token to use for refreshing
     * @return Map containing "access" token and optionally "refresh" token if rotated
     */
    Map<String, String> refreshTokens(String refreshToken);

    /**
     * Issues only a new access token from a refresh token without rotation.
     * 
     * <p>
     * This method is used for automatic refresh flow during authentication
     * to avoid token rotation race conditions.
     * 
     * @param refreshToken Refresh token to use
     * @return Map containing only "access" token
     */
    Map<String, String> issueAccessFromRefresh(String refreshToken);

    /**
     * Blacklists a refresh token.
     * 
     * <p>
     * The token is added to the blacklist in Redis with a TTL matching
     * the token's expiration time.
     * 
     * @param refreshToken Refresh token to blacklist
     */
    void blacklistRefresh(String refreshToken);

    /**
     * Checks if a token is blacklisted.
     * 
     * @param token Token to check
     * @return true if the token is blacklisted, false otherwise
     */
    boolean isTokenBlacklisted(String token);

    /**
     * Validates a JWT token and returns its claims.
     * 
     * @param token Token to validate
     * @return Claims from the token
     * @throws IllegalArgumentException if token is invalid or expired
     */
    io.jsonwebtoken.Claims validateToken(String token);
}

