package meetings.session.websocket;

import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import meetings.accounts.service.TokenService;
import meetings.common.exception.ErrorCode;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class RecordingBackupHandshakeInterceptor implements HandshakeInterceptor {

    public static final String USER_ID_ATTRIBUTE = "recordingBackup.userId";

    private final TokenService tokenService;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler,
            Map<String, Object> attributes) {
        if (!(request instanceof ServletServerHttpRequest servletRequest)) {
            return false;
        }

        String accessToken = servletRequest.getServletRequest().getParameter("accessToken");
        if (accessToken == null || accessToken.isBlank()) {
            writeUnauthorized(response);
            return false;
        }

        try {
            Claims claims = tokenService.validateToken(accessToken);
            if (tokenService.isTokenBlacklisted(accessToken)) {
                writeUnauthorized(response);
                return false;
            }

            Long userId = claims.get("user_id", Long.class);
            if (userId == null) {
                writeUnauthorized(response);
                return false;
            }

            attributes.put(USER_ID_ATTRIBUTE, userId);
            return true;
        } catch (Exception e) {
            writeUnauthorized(response);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler,
            Exception exception) {
    }

    private void writeUnauthorized(ServerHttpResponse response) {
        response.setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
        if (response instanceof ServletServerHttpResponse servletResponse) {
            HttpServletResponse raw = servletResponse.getServletResponse();
            raw.setHeader("X-Error-Code", ErrorCode.UNAUTHORIZED.name());
        }
    }
}
