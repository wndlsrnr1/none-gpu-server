package meetings.accounts.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import meetings.accounts.repository.TokenBlacklistRepository;
import meetings.accounts.repository.UserRepository;
import meetings.config.JwtConfig;
import meetings.accounts.entity.User;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Service implementation for JWT token management.
 * 
 * <p>
 * This class implements token issuance, validation, refresh, and blacklist
 * management using the jjwt library. It follows the same token management
 * patterns as the Django implementation.
 * 
 * <p>
 * Token structure:
 * <ul>
 * <li>Access token: Short-lived (default 10 minutes), contains user ID</li>
 * <li>Refresh token: Long-lived (default 7 days), contains user ID and jti (JWT
 * ID)</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class TokenServiceImpl implements TokenService {

    private final JwtConfig jwtConfig;
    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final UserRepository userRepository;

    /**
     * Gets the signing key for JWT tokens.
     * 
     * @return SecretKey for signing tokens
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = jwtConfig.getSecret().getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    @Override
    public Map<String, String> issueTokensForUser(User user) {
        String accessToken = createAccessToken(user);
        String refreshToken = createRefreshToken(user);
        return Map.of("access", accessToken, "refresh", refreshToken);
    }

    @Override
    public Map<String, String> refreshTokens(String refreshToken) {
        // Validate refresh token
        Claims claims = validateToken(refreshToken);

        // Check if token is blacklisted
        if (isTokenBlacklisted(refreshToken)) {
            throw new IllegalArgumentException("Token is blacklisted");
        }

        User currentUser = loadCurrentUser(claims);

        String newAccessToken = createAccessToken(currentUser);
        Map<String, String> tokens = new HashMap<>();
        tokens.put("access", newAccessToken);

        // Rotate refresh token if enabled
        if (Boolean.TRUE.equals(jwtConfig.getRotateRefreshTokens())) {
            // Blacklist old token if enabled
            if (Boolean.TRUE.equals(jwtConfig.getBlacklistAfterRotation())) {
                blacklistRefresh(refreshToken);
            }
            String newRefreshToken = createRefreshToken(currentUser);
            tokens.put("refresh", newRefreshToken);
        }

        return tokens;
    }

    @Override
    public Map<String, String> issueAccessFromRefresh(String refreshToken) {
        // Validate refresh token
        Claims claims = validateToken(refreshToken);

        // Check if token is blacklisted
        if (isTokenBlacklisted(refreshToken)) {
            throw new IllegalArgumentException("Token is blacklisted");
        }

        User currentUser = loadCurrentUser(claims);

        String newAccessToken = createAccessToken(currentUser);
        return Map.of("access", newAccessToken);
    }

    @Override
    public void blacklistRefresh(String refreshToken) {
        try {
            Claims claims = validateToken(refreshToken);
            Date expiration = claims.getExpiration();
            Instant expirationInstant = expiration.toInstant();
            Instant now = Instant.now();

            if (expirationInstant.isAfter(now)) {
                long ttlSeconds = expirationInstant.getEpochSecond() - now.getEpochSecond();
                tokenBlacklistRepository.addToBlacklist(refreshToken, java.time.Duration.ofSeconds(ttlSeconds));
            }
        } catch (Exception e) {
            // Silently ignore blacklist errors for expired/invalid tokens
        }
    }

    @Override
    public boolean isTokenBlacklisted(String token) {
        return tokenBlacklistRepository.isBlacklisted(token);
    }

    /**
     * Creates an access token for a user.
     * 
     * @param user User entity
     * @return Access token string
     */
    private String createAccessToken(User user) {
        return createAccessTokenFromClaims(user.getId(), user.getEmail(), user.getType().name());
    }

    /**
     * Creates an access token from user ID and email.
     * 
     * @param userId User ID
     * @param email  User email
     * @return Access token string
     */
    private String createAccessTokenFromClaims(Long userId, String email, String type) {
        Instant now = Instant.now();
        Instant expiration = now.plus(jwtConfig.getAccessTokenLifetime());

        return Jwts.builder()
                .setSubject(email)
                .claim("user_id", userId)
                .claim("type", type)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiration))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * Creates a refresh token for a user.
     * 
     * @param user User entity
     * @return Refresh token string
     */
    private String createRefreshToken(User user) {
        return createRefreshTokenFromClaims(user.getId(), user.getEmail(), user.getType().name());
    }

    /**
     * Creates a refresh token from user ID and email.
     * 
     * @param userId User ID
     * @param email  User email
     * @return Refresh token string
     */
    private String createRefreshTokenFromClaims(Long userId, String email, String type) {
        Instant now = Instant.now();
        Instant expiration = now.plus(jwtConfig.getRefreshTokenLifetime());

        return Jwts.builder()
                .setSubject(email)
                .claim("user_id", userId)
                .claim("type", type)
                .claim("jti", java.util.UUID.randomUUID().toString())
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiration))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * Validates a JWT token and returns its claims.
     * 
     * @param token Token to validate
     * @return Claims from the token
     * @throws IllegalArgumentException if token is invalid or expired
     */
    @Override
    public Claims validateToken(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid or expired token", e);
        }
    }

    private User loadCurrentUser(Claims claims) {
        Long userId = claims.get("user_id", Long.class);
        if (userId == null) {
            throw new IllegalArgumentException("user_id claim not found");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new IllegalArgumentException("User is disabled");
        }

        return user;
    }
}
