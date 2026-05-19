package meetings.accounts.filter;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import meetings.accounts.service.TokenService;
import meetings.accounts.utils.JwtAuthenticationUtils;
import meetings.accounts.utils.JwtTokenUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWT authentication filter for validating Bearer tokens and automatic token
 * refresh.
 * 
 * <p>
 * This filter implements the same authentication flow as Django's
 * CookieJWTAuthentication
 * and JWTRefreshCookieMiddleware, but uses Bearer tokens instead of cookies.
 * 
 * <p>
 * Authentication flow:
 * <ol>
 * <li>Extract Bearer token from Authorization header</li>
 * <li>Validate access token</li>
 * <li>If valid, set Authentication in SecurityContext</li>
 * <li>If expired/invalid, try to refresh using refresh token from header</li>
 * <li>If refresh succeeds, set new access token in response header and
 * authenticate</li>
 * </ol>
 * 
 * <p>
 * Response headers:
 * <ul>
 * <li>X-New-Access-Token: New access token when auto-refresh occurs</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String NEW_ACCESS_TOKEN_HEADER = "X-New-Access-Token";

    private final TokenService tokenService;

    @Override
    protected void doFilterInternal(
            @org.springframework.lang.NonNull HttpServletRequest request,
            @org.springframework.lang.NonNull HttpServletResponse response,
            @org.springframework.lang.NonNull FilterChain filterChain) throws ServletException, IOException {

        String accessToken = JwtTokenUtils.extractAccessToken(request);

        if (accessToken != null) {
            try {
                // Step 1: Try to validate access token
                Claims claims = tokenService.validateToken(accessToken);

                // Step 2: Check if token is blacklisted
                if (!tokenService.isTokenBlacklisted(accessToken)) {
                    // Step 3: Set authentication in SecurityContext
                    Authentication authentication = JwtAuthenticationUtils.createAuthentication(claims);
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (Exception e) {
                // Step 4: Access token is invalid or expired, try to refresh
                handleTokenRefresh(request, response);
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Handles token refresh flow when access token is invalid or expired.
     * 
     * <p>
     * This method extracts refresh token from request header and attempts to
     * issue a new access token. If successful, sets the new token in response
     * header and authenticates the user.
     * 
     * @param request  HTTP request containing refresh token
     * @param response HTTP response to set new access token header
     */
    private void handleTokenRefresh(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = JwtTokenUtils.extractRefreshToken(request);

        if (refreshToken != null) {
            try {
                // Step 4a: Issue new access token from refresh token
                var tokens = tokenService.issueAccessFromRefresh(refreshToken);
                String newAccessToken = tokens.get("access");

                // Step 4b: Set new access token in response header
                response.setHeader(NEW_ACCESS_TOKEN_HEADER, newAccessToken);

                // Step 4c: Validate and set authentication with new token
                Claims newClaims = tokenService.validateToken(newAccessToken);
                Authentication authentication = JwtAuthenticationUtils.createAuthentication(newClaims);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (Exception refreshException) {
                // Refresh failed, clear security context
                SecurityContextHolder.clearContext();
            }
        } else {
            // No refresh token, clear security context
            SecurityContextHolder.clearContext();
        }
    }
}
