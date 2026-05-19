package meetings.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.accounts.filter.JwtAuthenticationFilter;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ErrorCode;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Spring Security 설정 클래스 / Spring Security configuration class.
 * 
 * <p>
 * 맥락: 애플리케이션의 보안 체계(인증, 인가, 세션 정책 등)를 정의합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>필터 체인 구성 및 보안 정책 정의</li>
 *   <li>JWT 인증 필터 추가</li>
 *   <li>세션 정책 설정 (STATELESS)</li>
 *   <li>비밀번호 암호화 빈(Bean) 등록</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: HTTP Request -> SecurityFilterChain -> JwtAuthenticationFilter -> Controller
 *
 * <p>
 * 부작용: 모든 요청에 대해 보안 검사가 수행되며, 인증 실패 시 401/403 응답 반환
 * 
 * <p>
 * This class defines security settings for the application.
 * All paths are allowed by default. Authentication and authorization
 * are controlled at the controller level using annotations such as
 * {@code @PreAuthorize}.
 * 
 * <p>
 * Main settings:
 * <ul>
 * <li>All paths default to allowed: `permitAll()`</li>
 * <li>JWT authentication filter: Validates Bearer tokens and sets
 * Authentication in SecurityContext</li>
 * <li>Controller-level security: Use {@code @PreAuthorize} annotations in
 * controllers to enforce authentication/authorization</li>
 * <li>CSRF disabled: Not needed for REST API</li>
 * <li>Session policy: STATELESS (No session usage for REST API)</li>
 * <li>Method Security enabled: Annotation-based security policies like
 * {@code @PreAuthorize} can be used</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
// https://github.com/spring-projects/spring-framework/issues/23744#issuecomment-537358899
@EnableMethodSecurity(proxyTargetClass = true)
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter, ObjectMapper objectMapper) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.objectMapper = objectMapper;
    }

    /**
     * Configures the security filter chain.
     * 
     * <p>
     * All paths are allowed by default. Authentication and authorization
     * are controlled at the controller level using annotations such as
     * {@code @PreAuthorize}.
     * 
     * <p>
     * JWT authentication filter is added to validate Bearer tokens.
     * Controllers can use {@code @PreAuthorize} to enforce authentication
     * and authorization requirements.
     * 
     * <p>
     * Exception handling is configured to return consistent error responses
     * in RestResponse format for authentication and authorization failures.
     * 
     * @param http HttpSecurity object
     * @return Configured SecurityFilterChain
     * @throws Exception Exception that may occur during configuration
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests((authorize) -> authorize
                        // All paths allowed by default
                        // Authentication/authorization controlled via @PreAuthorize in controllers
                        .anyRequest()
                        .permitAll())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .rememberMe(AbstractHttpConfigurer::disable)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint())
                        .accessDeniedHandler(accessDeniedHandler()))
                // Anonymous authentication enabled to allow @PreAuthorize("isAuthenticated()")
                // to work properly
                // Add JWT authentication filter before UsernamePasswordAuthenticationFilter
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Creates an authentication entry point that handles authentication failures.
     * 
     * <p>
     * This entry point is called when an unauthenticated user attempts to access
     * a protected resource. It returns a 401 Unauthorized response with
     * RestResponse format.
     * 
     * @return AuthenticationEntryPoint instance
     */
    private AuthenticationEntryPoint authenticationEntryPoint() {
        return (HttpServletRequest request, HttpServletResponse response,
                AuthenticationException authException) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");

            RestResponse<Void> restResponse = RestResponse.fail(ErrorCode.UNAUTHORIZED);
            String jsonResponse = objectMapper.writeValueAsString(restResponse);
            response.getWriter().write(jsonResponse);
        };
    }

    /**
     * Creates an access denied handler that handles authorization failures.
     * 
     * <p>
     * This handler is called when an authenticated user attempts to access
     * a resource without sufficient permissions. It returns a 403 Forbidden
     * response with RestResponse format.
     * 
     * @return AccessDeniedHandler instance
     */
    private AccessDeniedHandler accessDeniedHandler() {
        return (HttpServletRequest request, HttpServletResponse response,
                org.springframework.security.access.AccessDeniedException accessDeniedException) -> {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");

            RestResponse<Void> restResponse = RestResponse.fail(ErrorCode.FORBIDDEN);
            String jsonResponse = objectMapper.writeValueAsString(restResponse);
            response.getWriter().write(jsonResponse);
        };
    }

    /**
     * Registers a PasswordEncoder bean for password encryption.
     * 
     * <p>
     * BCryptPasswordEncoder encrypts passwords using the BCrypt hashing algorithm.
     * This is the password encryption method recommended by Spring Security.
     * 
     * @return BCryptPasswordEncoder instance
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
