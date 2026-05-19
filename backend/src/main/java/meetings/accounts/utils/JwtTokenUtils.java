package meetings.accounts.utils;

import jakarta.servlet.http.HttpServletRequest;

/**
 * HTTP 요청에서 JWT 토큰을 추출하는 순수 함수를 제공하는 유틸리티 클래스.
 *
 * <p>
 * 맥락: Spring Security 필터({@link meetings.accounts.filter.JwtAuthenticationFilter})에서 클라이언트의 요청 헤더에 포함된 엑세스 토큰 및 리프레시 토큰을 파싱할 때 사용된다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>Authorization 헤더에서 Bearer 토큰(Access Token) 추출</li>
 *   <li>X-Refresh-Token 헤더 또는 Authorization 헤더에서 Refresh 토큰 추출</li>
 *   <li>도메인 비즈니스 로직과 분리된 순수 문자열 파싱 기능 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: HttpServletRequest -> 헤더 문자열 추출 -> 접두사(Bearer, Refresh) 제거 -> 순수 토큰 문자열 반환
 *
 * <p>
 * 부작용: 없음 (순수 함수)
 *
 * Utility class providing pure functions for JWT token extraction from HTTP
 * requests.
 * 
 * <p>
 * This class provides pure functions for extracting access and refresh tokens
 * from HTTP request headers. Pure functions always return the same output for
 * the same input and have no side effects.
 * 
 * <p>
 * Utils layer responsibilities:
 * <ul>
 * <li>Providing domain-agnostic pure functions for token extraction</li>
 * <li>Encapsulating reusable common logic for parsing Authorization
 * headers</li>
 * <li>Providing utility features separated from business logic</li>
 * </ul>
 * 
 * <p>
 * All methods in this class are static methods, and the class cannot be
 * instantiated.
 */
public final class JwtTokenUtils {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String REFRESH_PREFIX = "Refresh ";
    private static final String X_REFRESH_TOKEN_HEADER = "X-Refresh-Token";

    /**
     * 인스턴스화를 방지하기 위한 private 생성자.
     */
    private JwtTokenUtils() {
        throw new AssertionError("Utility class cannot be instantiated");
    }

    /**
     * Authorization 헤더에서 액세스 토큰(Bearer)을 추출한다.
     *
     * <p>
     * 맥락: 보안 필터 계층에서 인증이 필요한 요청의 유효성을 검사하기 위해 액세스 토큰을 확보할 때 호출된다.
     *
     * Extracts access token from Authorization header.
     * 
     * <p>
     * This method looks for a Bearer token in the Authorization header.
     * The token must be prefixed with "Bearer " to be extracted.
     * 
     * <p>
     * Usage example:
     * 
     * <pre>{@code
     * HttpServletRequest request = ...; // request with "Authorization: Bearer token123"
     * String token = JwtTokenUtils.extractAccessToken(request);
     * // Result: "token123"
     * }</pre>
     * 
     * @param request HTTP request containing Authorization header (must not be
     *                null)
     * @return Access token if present and valid format, null otherwise
     */
    public static String extractAccessToken(HttpServletRequest request) {
        String authHeader = request.getHeader(AUTHORIZATION_HEADER);
        if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
            return authHeader.substring(BEARER_PREFIX.length());
        }
        return null;
    }

    /**
     * 요청 헤더에서 리프레시 토큰을 추출한다.
     *
     * <p>
     * 맥락: 액세스 토큰이 만료되었을 때, 토큰 재발급 요청(Refresh) 단계에서 리프레시 토큰을 확보하기 위해 호출된다.
     *
     * <p>
     * 우선순위:
     * 1. X-Refresh-Token 헤더 (권장)
     * 2. Authorization 헤더의 "Refresh " 접두사 (하위 호환성용)
     *
     * Extracts refresh token from request headers.
     * 
     * <p>
     * This method looks for a refresh token in the following order:
     * <ol>
     * <li>X-Refresh-Token header (preferred)</li>
     * <li>Authorization header with "Refresh " prefix (for backward
     * compatibility)</li>
     * </ol>
     * 
     * <p>
     * Usage examples:
     * 
     * <pre>{@code
     * // Preferred: X-Refresh-Token header
     * HttpServletRequest request1 = ...; // request with "X-Refresh-Token: token456"
     * String token1 = JwtTokenUtils.extractRefreshToken(request1);
     * // Result: "token456"
     * 
     * // Backward compatibility: Authorization header
     * HttpServletRequest request2 = ...; // request with "Authorization: Refresh token456"
     * String token2 = JwtTokenUtils.extractRefreshToken(request2);
     * // Result: "token456"
     * }</pre>
     * 
     * @param request HTTP request containing refresh token in header (must not be
     *                null)
     * @return Refresh token if present and valid format, null otherwise
     */
    public static String extractRefreshToken(HttpServletRequest request) {
        // Step 1: Check X-Refresh-Token header (preferred)
        String refreshTokenHeader = request.getHeader(X_REFRESH_TOKEN_HEADER);
        if (refreshTokenHeader != null && !refreshTokenHeader.isBlank()) {
            return refreshTokenHeader.trim();
        }

        // Step 2: Check Authorization header with Refresh prefix (backward
        // compatibility)
        String authHeader = request.getHeader(AUTHORIZATION_HEADER);
        if (authHeader != null && authHeader.startsWith(REFRESH_PREFIX)) {
            return authHeader.substring(REFRESH_PREFIX.length());
        }

        return null;
    }
}
