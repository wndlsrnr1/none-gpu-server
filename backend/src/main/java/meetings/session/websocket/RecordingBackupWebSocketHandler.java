package meetings.session.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.session.service.RecordingBackupAckDto;
import meetings.session.service.RecordingBackupService;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.BinaryWebSocketHandler;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class RecordingBackupWebSocketHandler extends BinaryWebSocketHandler {

    private static final String FINALIZE_MESSAGE = "FINALIZE";
    private static final String FINALIZED_ATTRIBUTE = "recordingBackup.finalized";

    private final RecordingBackupService recordingBackupService;
    private final ObjectMapper objectMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long sessionId = extractSessionId(session);
        Long userId = extractUserId(session);
        recordingBackupService.validateSocketAccess(sessionId, userId);
        session.getAttributes().put(FINALIZED_ATTRIBUTE, false);
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) throws Exception {
        Long sessionId = extractSessionId(session);
        Long userId = extractUserId(session);
        byte[] chunkBytes = new byte[message.getPayloadLength()];
        message.getPayload().get(chunkBytes);
        RecordingBackupAckDto ack = recordingBackupService.appendChunk(sessionId, userId, chunkBytes);
        sendJson(session, Map.of(
                "type", "ack",
                "sessionId", ack.getSessionId(),
                "receivedChunkCount", ack.getReceivedChunkCount(),
                "savedAt", ack.getSavedAt().toString()));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        if (!FINALIZE_MESSAGE.equalsIgnoreCase(message.getPayload())) {
            try {
                sendJson(session, Map.of(
                        "type", "error",
                        "message", "Unsupported backup control message."));
            } catch (IOException e) {
                log.warn("Failed to send recording backup error message. uri={}", session.getUri(), e);
            }
            return;
        }

        try {
            Long sessionId = extractSessionId(session);
            Long userId = extractUserId(session);
            recordingBackupService.finalizeRecording(sessionId, userId);
            session.getAttributes().put(FINALIZED_ATTRIBUTE, true);
            sendJson(session, Map.of(
                    "type", "finalized",
                    "sessionId", sessionId,
                    "savedAt", LocalDateTime.now().toString()));
        } catch (Exception e) {
            log.warn("Failed to finalize recording backup session. uri={}", session.getUri(), e);
            try {
                sendJson(session, Map.of(
                        "type", "error",
                        "message", "녹음 백업 종료 처리에 실패했습니다."));
            } catch (IOException ioException) {
                log.warn("Failed to send finalize error message. uri={}", session.getUri(), ioException);
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        boolean finalized = Boolean.TRUE.equals(session.getAttributes().get(FINALIZED_ATTRIBUTE));
        if (finalized) {
            return;
        }

        try {
            recordingBackupService.markInterrupted(extractSessionId(session), extractUserId(session));
        } catch (Exception e) {
            log.warn("Failed to mark interrupted backup session. uri={}", session.getUri(), e);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.warn("Recording backup transport error. uri={}", session.getUri(), exception);
        if (session.isOpen()) {
            session.close(CloseStatus.SERVER_ERROR);
        }
    }

    private void sendJson(WebSocketSession session, Map<String, Object> payload) throws IOException {
        if (!session.isOpen()) {
            return;
        }
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(payload)));
    }

    private Long extractSessionId(WebSocketSession session) {
        String path = session.getUri() != null ? session.getUri().getPath() : null;
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("WebSocket session path is missing.");
        }

        String[] segments = path.split("/");
        if (segments.length < 4) {
            throw new IllegalArgumentException("Invalid recording backup websocket path: " + path);
        }

        return Long.parseLong(segments[3]);
    }

    private Long extractUserId(WebSocketSession session) {
        Object rawUserId = session.getAttributes().get(RecordingBackupHandshakeInterceptor.USER_ID_ATTRIBUTE);
        if (rawUserId instanceof Long userId) {
            return userId;
        }
        if (rawUserId instanceof Number number) {
            return number.longValue();
        }
        throw new IllegalArgumentException("Recording backup websocket user is missing.");
    }
}
