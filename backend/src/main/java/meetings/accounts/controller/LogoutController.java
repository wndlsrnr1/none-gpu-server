package meetings.accounts.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import meetings.accounts.service.LogoutService;
import meetings.accounts.utils.JwtTokenUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 사용자 로그아웃 처리를 위한 REST API 컨트롤러.
 *
 * <p>
 * 맥락: 사용자가 로그아웃을 요청할 때 사용되며, 현재 사용 중인 리프레시 토큰을 무효화하는 기능을 제공한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>HTTP 요청 헤더에서 리프레시 토큰 추출</li>
 *   <li>추출된 토큰의 블랙리스트 처리 로직을 서비스 계층({@link LogoutService})으로 위임</li>
 *   <li>로그아웃 처리 결과 응답</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Client -> Controller -> JwtTokenUtils (토큰 추출) -> LogoutService -> TokenBlacklistRepository (블랙리스트 저장) -> Response
 *
 * <p>
 * 부작용: 로그아웃 성공 시 해당 리프레시 토큰은 블랙리스트에 등록되어 더 이상 사용할 수 없게 된다.
 *
 * Controller for handling user logout operations.
 * 
 * <p>
 * This controller provides the logout endpoint for user authentication.
 * It handles HTTP requests and delegates business logic to the service layer.
 * 
 * <p>
 * Endpoints:
 * <ul>
 * <li>POST /api/v1/auth/logout - User logout</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "account", description = "Account management API")
public class LogoutController {

    private final LogoutService logoutService;

    /**
     * 사용자 로그아웃 요청을 처리한다.
     *
     * <p>
     * 맥락: 클라이언트가 전달한 리프레시 토큰을 무효화하여 보안을 강화한다.
     *
     * <p>
     * 데이터 흐름: HttpServletRequest -> 리프레시 토큰 추출 -> LogoutService 호출 -> 200 OK 반환
     *
     * Handles user logout requests.
     * 
     * <p>
     * This endpoint blacklists the refresh token from the Authorization header.
     * The refresh token must be prefixed with "Refresh " in the Authorization header.
     * 
     * <p>
     * Request flow:
     * <ol>
     * <li>Extracts refresh token from Authorization header</li>
     * <li>Calls service layer to blacklist the token</li>
     * <li>Returns 200 OK response</li>
     * </ol>
     * 
     * <p>
     * If no refresh token is provided, the request is still processed successfully
     * (no error is returned).
     * 
     * @param httpRequest HTTP request containing refresh token in Authorization header
     * @return ResponseEntity with 200 OK status
     */
    @PostMapping("/logout")
    @Operation(
            summary = "사용자 로그아웃 / User logout",
            description = "Authorization 헤더에서 리프레시 토큰을 추출하여 블랙리스트에 추가합니다. 리프레시 토큰은 'Refresh {token}' 형식으로 Authorization 헤더에 포함되어야 합니다. 리프레시 토큰이 제공되지 않아도 요청은 성공적으로 처리됩니다. / Extracts refresh token from Authorization header and adds it to blacklist. Refresh token must be included in Authorization header as 'Refresh {token}'. Request is processed successfully even if no refresh token is provided."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "로그아웃 성공 / Logout successful"),
            @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed")
    })
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest) {
        String refreshToken = JwtTokenUtils.extractRefreshToken(httpRequest);
        logoutService.logout(refreshToken);
        return ResponseEntity.status(HttpStatus.OK).build();
    }
}

