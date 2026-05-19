package meetings.session.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class RecordingBackupWebSocketConfig implements WebSocketConfigurer {

    private static final int RECORDING_BACKUP_BINARY_BUFFER_SIZE = 1024 * 1024;
    private static final int RECORDING_BACKUP_TEXT_BUFFER_SIZE = 64 * 1024;

    private final RecordingBackupWebSocketHandler recordingBackupWebSocketHandler;
    private final RecordingBackupHandshakeInterceptor recordingBackupHandshakeInterceptor;

    @Bean
    @ConditionalOnProperty(
            name = "meetings.websocket.container-factory.enabled",
            havingValue = "true",
            matchIfMissing = true
    )
    public ServletServerContainerFactoryBean recordingBackupWebSocketContainerFactory() {
        ServletServerContainerFactoryBean container = new ServletServerContainerFactoryBean();
        container.setMaxBinaryMessageBufferSize(RECORDING_BACKUP_BINARY_BUFFER_SIZE);
        container.setMaxTextMessageBufferSize(RECORDING_BACKUP_TEXT_BUFFER_SIZE);
        return container;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(recordingBackupWebSocketHandler, "/ws/sessions/*/recording-backup")
                .addInterceptors(recordingBackupHandshakeInterceptor)
                .setAllowedOriginPatterns("*");
    }
}
