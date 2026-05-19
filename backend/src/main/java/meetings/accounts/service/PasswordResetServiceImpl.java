package meetings.accounts.service;

import meetings.accounts.entity.PasswordResetToken;
import meetings.accounts.entity.User;
import meetings.accounts.repository.PasswordResetTokenRepository;
import meetings.accounts.repository.UserRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

/**
 * Service implementation class for handling password reset business logic.
 * 
 * <p>
 * This class is an implementation of the {@link PasswordResetService}
 * interface,
 * implementing business logic such as password reset request and confirmation.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Password reset request handling</li>
 * <li>Password reset token generation and validation</li>
 * <li>Password reset confirmation</li>
 * <li>Transaction management</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PasswordResetServiceImpl implements PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.frontend.url:http://localhost:9200}")
    private String frontendUrl;

    @Override
    public void requestPasswordReset(String email) {
        // Check if user exists
        Optional<User> userOptional = userRepository.findByEmail(email);

        // Security: Don't reveal if user exists, always return success
        if (userOptional.isEmpty()) {
            return;
        }

        // Generate secure token
        String token = generateSecureToken();

        // Set expiration time (1 hour from now)
        LocalDateTime expiresAt = LocalDateTime.now().plusHours(1);

        // Create and save token
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .email(email)
                .token(token)
                .expiresAt(expiresAt)
                .build();

        passwordResetTokenRepository.save(resetToken);

        // Generate reset URL
        String resetUrl = frontendUrl + "/reset-password?token=" + token;

        // Send email asynchronously
        emailService.sendPasswordResetEmail(email, resetUrl);
    }

    @Override
    public void confirmPasswordReset(String token, String newPassword) {
        // Find valid token
        LocalDateTime now = LocalDateTime.now();
        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByTokenAndIsUsedFalseAndExpiresAtAfter(token, now)
                .orElseThrow(() -> new ClientException(ErrorCode.BAD_REQUEST,
                        "Invalid or expired password reset token"));

        // Find user by email from token
        User user = userRepository.findByEmail(resetToken.getEmail())
                .orElseThrow(() -> new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "User not found for password reset. email=%s".formatted(resetToken.getEmail())));

        // Check if user is active
        if (!user.getIsActive()) {
            throw new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                    "User account is not active. email=%s".formatted(resetToken.getEmail()));
        }

        // Encode new password
        String encodedPassword = passwordEncoder.encode(newPassword);

        // Update user password
        user.setPassword(encodedPassword);
        userRepository.save(user);

        // Mark token as used
        resetToken.markAsUsed();
        passwordResetTokenRepository.save(resetToken);
    }

    /**
     * Generates a cryptographically secure URL-safe token.
     * 
     * <p>
     * This method uses SecureRandom to generate 32 bytes of random data
     * and encodes it as a URL-safe Base64 string without padding.
     * 
     * @return URL-safe token string (44 characters)
     */
    private String generateSecureToken() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
