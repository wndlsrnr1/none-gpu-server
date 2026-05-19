package meetings.accounts.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.accounts.controller.model.LoginRequest;
import meetings.accounts.controller.model.LoginResponse;
import meetings.accounts.service.LoginService;
import meetings.accounts.service.model.LoginRequestDto;
import meetings.accounts.service.model.LoginResponseDto;
import meetings.accounts.utils.JwtTokenUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 사용자 로그인 처리를 위한 REST API 컨트롤러.
 *
 * <p>
 * 맥락: 사용자가 이메일과 비밀번호를 통해 시스템에 인증을 시도할 때 사용된다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>로그인 요청 데이터 수신 및 유효성 검사</li>
 *   <li>헤더로부터 기존 리프레시 토큰 추출</li>
 *   <li>인증 로직을 서비스 계층({@link LoginService})으로 위임</li>
 *   <li>발급된 토큰 정보를 응답 형식으로 변환하여 반환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Client (Credentials) -> Controller -> LoginService -> PasswordEncoder 검증 -> TokenService 토큰 발급 -> LoginResponse 반환
 *
 * <p>
 * 부작용: 로그인 성공 시 새로운 토큰 쌍이 발급되며, 필요한 경우 기존 리프레시 토큰이 갱신된다.
 *
 * Controller for handling user login operations.
 * 
 * <p>
 * This controller provides the login endpoint for user authentication.
 * It handles HTTP requests and delegates business logic to the service layer.
 * 
 * <p>
 * Endpoints:
 * <ul>
 * <li>POST /api/v1/auth/login - User login</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "account", description = "Account management API")
public class LoginController {

    private final LoginService loginService;

    /**
     * 사용자 로그인 요청을 처리한다.
     *
     * <p>
     * 맥락: 이메일과 비밀번호를 입력받아 사용자를 인증하고, 성공 시 JWT 액세스 토큰 및 리프레시 토큰을 반환한다.
     *
     * <p>
     * 데이터 흐름: LoginRequest -> 리프레시 토큰 추출 -> LoginService 호출 -> LoginResponse 생성 및 반환
     *
     * Handles user login requests.
     * 
     * <p>
     * This endpoint authenticates a user with email and password,
     * and returns JWT access and refresh tokens upon successful authentication.
     * 
     * <p>
     * Request flow:
     * <ol>
     * <li>Validates request DTO</li>
     * <li>Extracts refresh token from X-Refresh-Token header or Authorization
     * header if present</li>
     * <li>Calls service layer for authentication</li>
     * <li>Returns tokens in response</li>
     * </ol>
     * 
     * @param request     Login request containing email and password
     * @param httpRequest HTTP request for extracting refresh token
     * @return ResponseEntity containing access and refresh tokens
     */
    @PostMapping("/login")
    @Operation(summary = "사용자 로그인 / User login", description = "이메일과 비밀번호로 사용자를 인증하고 JWT 액세스 토큰과 리프레시 토큰을 반환합니다. X-Refresh-Token 헤더에 리프레시 토큰을 포함하면 토큰 재사용이 가능합니다. (하위 호환성: Authorization 헤더의 'Refresh {token}' 형식도 지원) / Authenticates a user with email and password, and returns JWT access and refresh tokens. If a refresh token is provided in X-Refresh-Token header, token reuse is possible. (Backward compatibility: Authorization header with 'Refresh {token}' format is also supported)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "로그인 성공 / Login successful"),
            @ApiResponse(responseCode = "400", description = "잘못된 요청 또는 유효성 검사 실패 / Invalid request or validation error"),
            @ApiResponse(responseCode = "401", description = "인증 실패 (이메일 또는 비밀번호 불일치) / Authentication failed (email or password mismatch)")
    })
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        // Extract refresh token from X-Refresh-Token header or Authorization header if
        // present
        String refreshToken = JwtTokenUtils.extractRefreshToken(httpRequest);

        // Convert controller DTO to service DTO
        LoginRequestDto requestDto = request.toDto();

        // Call service
        LoginResponseDto responseDto = loginService.login(requestDto, refreshToken);

        // Convert service DTO to controller DTO
        LoginResponse response = LoginResponse.of(responseDto);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
