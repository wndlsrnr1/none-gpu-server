package meetings.accounts.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.service.model.LoginRequestDto;
import meetings.accounts.service.model.LoginResponseDto;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Service implementation for user login operations.
 * 
 * <p>
 * This class implements user authentication and JWT token issuance.
 * It follows the same login logic as the Django implementation.
 * 
 * <p>
 * Login flow:
 * <ol>
 * <li>Find user by email</li>
 * <li>Verify password using BCrypt</li>
 * <li>Check account activation status</li>
 * <li>Issue new access and refresh tokens</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
@Transactional
public class LoginServiceImpl implements LoginService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Override
    public LoginResponseDto login(LoginRequestDto requestDto, String refreshToken) {
        // Note: refreshToken parameter is kept for backward compatibility but not used
        // All logins now always issue new tokens
        // Find user by email
        User user = userRepository.findByEmail(requestDto.getEmail())
                .orElseThrow(() -> new ClientException(ErrorCode.FORBIDDEN, "Invalid email or password"));

        // Verify password
        if (!passwordEncoder.matches(requestDto.getPassword(), user.getPassword())) {
            throw new ClientException(ErrorCode.FORBIDDEN, "Invalid email or password");
        }

        // Check account activation
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new ClientException(ErrorCode.FORBIDDEN, "Account is disabled");
        }

        // Issue new tokens (always issue both access and refresh tokens)
        Map<String, String> tokens = tokenService.issueTokensForUser(user);

        return LoginResponseDto.builder()
                .accessToken(tokens.get("access"))
                .refreshToken(tokens.get("refresh"))
                .build();
    }
}
