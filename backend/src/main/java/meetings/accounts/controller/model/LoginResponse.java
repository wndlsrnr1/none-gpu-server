package meetings.accounts.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.accounts.service.model.LoginResponseDto;

/**
 * 사용자 로그인을 위한 응답 DTO.
 *
 * <p>
 * 맥락: 로그인 엔드포인트({@link meetings.accounts.controller.LoginController})에서 인증에 성공한 사용자에게 JWT 토큰 쌍을 반환할 때 사용된다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>발급된 액세스 토큰 및 리프레시 토큰 정보 전달</li>
 *   <li>서비스 계층 DTO({@link LoginResponseDto})로부터의 변환</li>
 * </ul>
 *
 * <p>
 * 토큰 정보:
 * <ul>
 *   <li>accessToken: API 요청 인증을 위한 짧은 수명의 토큰 (일반적으로 10분)</li>
 *   <li>refreshToken: 액세스 토큰 재발급을 위한 긴 수명의 토큰 (일반적으로 7일)</li>
 * </ul>
 *
 * Response DTO for user login.
 * 
 * <p>
 * This DTO represents the HTTP response body for the login endpoint.
 * It contains access and refresh tokens issued after successful authentication.
 * 
 * <p>
 * Token information:
 * <ul>
 * <li>accessToken: Short-lived token for API authentication (typically 10
 * minutes)</li>
 * <li>refreshToken: Long-lived token for refreshing access tokens (typically 7
 * days)</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    /**
     * API 인증을 위한 액세스 토큰.
     * Authorization 헤더에 'Bearer {token}' 형식으로 포함되어야 한다.
     *
     * Access token for API authentication.
     * This token should be included in the Authorization header as Bearer token.
     */
    @Schema(description = "액세스 토큰 / Access token for API authentication (typically 10 minutes)", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
    private String accessToken;

    /**
     * 새 액세스 토큰을 발급받기 위한 리프레시 토큰.
     * 안전한 곳에 저장되어야 하며, 액세스 토큰 만료 시 재발급에 사용된다.
     *
     * Refresh token for obtaining new access tokens.
     * This token should be stored securely and used to refresh access tokens when
     * they expire.
     */
    @Schema(description = "리프레시 토큰 / Refresh token for obtaining new access tokens (typically 7 days)", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
    private String refreshToken;

    /**
     * 서비스 DTO를 응답 DTO로 변환한다.
     *
     * <p>
     * 데이터 흐름: LoginResponseDto (Service) -> of() -> LoginResponse (Controller)
     *
     * Creates a LoginResponse from a service DTO.
     * 
     * @param dto Service DTO containing token information
     * @return LoginResponse instance
     */
    public static LoginResponse of(LoginResponseDto dto) {
        return LoginResponse.builder()
                .accessToken(dto.getAccessToken())
                .refreshToken(dto.getRefreshToken())
                .build();
    }
}
