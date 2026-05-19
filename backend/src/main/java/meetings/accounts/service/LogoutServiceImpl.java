package meetings.accounts.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service implementation for user logout operations.
 * 
 * <p>
 * This class implements user logout by blacklisting the refresh token.
 * The refresh token is added to the blacklist to prevent its reuse.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class LogoutServiceImpl implements LogoutService {

    private final TokenService tokenService;

    @Override
    public void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            tokenService.blacklistRefresh(refreshToken);
        }
    }
}

