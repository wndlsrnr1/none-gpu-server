package meetings.accounts.utils;

import io.jsonwebtoken.Claims;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * JWT 클레임에서 Spring Security 인증 객체를 생성하는 순수 함수를 제공하는 유틸리티 클래스.
 *
 * <p>
 * 맥락: {@link meetings.accounts.filter.JwtAuthenticationFilter}에서 유효한 토큰을 확인한 후, 해당 정보를 바탕으로 SecurityContext에 저장할 Authentication 객체를 생성할 때 사용된다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>JWT 클레임 정보를 기반으로 UserDetails 및 Authentication 객체 생성</li>
 *   <li>사용자 역할(Role) 결정 (ADMIN 여부 확인)</li>
 *   <li>Authentication 객체에서 사용자 ID(user_id) 추출 기능 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Claims -> Authentication 생성 -> SecurityContext 저장 -> 필요 시 Authentication에서 user_id 추출
 *
 * <p>
 * 부작용: 없음 (순수 함수)
 *
 * Utility class providing pure functions for creating Spring Security
 * Authentication
 * objects from JWT claims.
 * 
 * <p>
 * This class provides pure functions for converting JWT claims into Spring
 * Security
 * Authentication objects. Pure functions always return the same output for the
 * same
 * input and have no side effects.
 * 
 * <p>
 * Utils layer responsibilities:
 * <ul>
 * <li>Providing domain-agnostic pure functions for authentication object
 * creation</li>
 * <li>Encapsulating reusable common logic for JWT claims to Authentication
 * conversion</li>
 * <li>Providing utility features separated from business logic</li>
 * </ul>
 * 
 * <p>
 * All methods in this class are static methods, and the class cannot be
 * instantiated.
 */
public final class JwtAuthenticationUtils {

    /**
     * 인스턴스화를 방지하기 위한 private 생성자.
     */
    private JwtAuthenticationUtils() {
        throw new AssertionError("Utility class cannot be instantiated");
    }

    /**
     * JWT 클레임에서 Authentication 객체를 생성한다.
     *
     * <p>
     * 맥락: 유효한 액세스 토큰이 확인되면, 토큰 내부의 이메일과 권한 정보를 추출하여 Spring Security가 인식할 수 있는 인증 객체를 만든다.
     *
     * <p>
     * 데이터 흐름: Claims -> UserDetails 생성 -> UsernamePasswordAuthenticationToken 생성 -> Claims를 details에 저장
     *
     * Creates Authentication object from JWT claims.
     * 
     * <p>
     * This method extracts the email (subject) from JWT claims and creates a Spring
     * Security Authentication object with default user role. The email is used as
     * the username in UserDetails. The Claims object is stored in the
     * Authentication's
     * details for later extraction of user_id.
     * 
     * <p>
     * Usage example:
     * 
     * <pre>{@code
     * Claims claims = ...; // JWT claims with subject "user@example.com" and user_id claim
     * Authentication auth = JwtAuthenticationUtils.createAuthentication(claims);
     * // Result: Authentication object with username "user@example.com" and ROLE_USER
     * // Claims are stored in auth.getDetails() for later extraction
     * }</pre>
     * 
     * @param claims JWT claims containing user information (must not be null, must
     *               have subject and user_id claim)
     * @return Authentication object configured with user email and default role,
     *         with
     *         Claims stored in details
     */
    public static Authentication createAuthentication(Claims claims) {
        String email = claims.getSubject();
        String type = claims.get("type", String.class);

        // Create UserDetails
        UserDetails userDetails = User.builder()
                .username(email)
                .password("") // Password not needed for JWT authentication
                .authorities(UserAuthorityUtils.authoritiesForTypeName(type))
                .build();

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities());

        // Store Claims in details for later extraction of user_id
        auth.setDetails(claims);

        return auth;
    }

    /**
     * Authentication 객체에서 사용자 ID를 추출한다.
     *
     * <p>
     * 맥락: 컨트롤러나 서비스에서 현재 로그인한 사용자의 고유 ID(Long)가 필요할 때 호출된다.
     *
     * <p>
     * 데이터 흐름: Authentication -> details(Claims) 추출 -> "user_id" 클레임 반환
     *
     * Extracts user ID from Authentication object.
     * 
     * <p>
     * This method extracts the user_id claim from the JWT Claims stored in the
     * Authentication's details. The Claims are stored by
     * {@link #createAuthentication(Claims)}
     * when creating the Authentication object.
     * 
     * <p>
     * Usage example:
     * 
     * <pre>{@code
     * Authentication authentication = ...; // Authentication with Claims in details
     * Long userId = JwtAuthenticationUtils.getUserId(authentication);
     * // Result: User ID extracted from JWT claims
     * }</pre>
     * 
     * @param authentication Authentication object containing JWT claims in details
     *                       (must not be null, details must be Claims instance)
     * @return User ID extracted from JWT claims
     * @throws IllegalArgumentException if Authentication details does not contain
     *                                  JWT claims or user_id is not found in claims
     */
    public static Long getUserId(Authentication authentication) {
        if (authentication.getDetails() instanceof Claims) {
            Claims claims = (Claims) authentication.getDetails();
            Long userId = claims.get("user_id", Long.class);
            if (userId == null) {
                throw new IllegalArgumentException("user_id claim not found in JWT claims");
            }
            return userId;
        }
        throw new IllegalArgumentException("Authentication details does not contain JWT claims");
    }
}
