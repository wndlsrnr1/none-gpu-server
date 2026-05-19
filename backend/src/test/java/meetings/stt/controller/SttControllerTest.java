package meetings.stt.controller;

import io.jsonwebtoken.Claims;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.stt.controller.model.SttConvertResponse;
import meetings.stt.service.SttService;
import meetings.stt.service.model.SttResultDto;
import meetings.stt.service.model.SttSegmentDto;
import meetings.stt.service.model.SttSpeakerDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * Test class for SttController.
 * 
 * <p>
 * This test class contains unit tests for the STT controller endpoints.
 * It tests the controller's behavior by directly calling controller methods
 * with mocked dependencies.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mockito to mock SttService and Authentication</li>
 * <li>Directly tests controller's STT result retrieval method</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates HTTP response status</li>
 * <li>Validates SttService interactions</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class SttControllerTest {

    @Mock
    private SttService sttService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private SttController sttController;

    private Long userId;
    private Long sessionId;

    @BeforeEach
    void setUp() {
        userId = 1L;
        sessionId = 100L;
    }

    /**
     * Tests successful retrieval of STT results.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication and STT results exist</li>
     * <li><strong>When</strong>: Get session STT result endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with correct parameters, returns
     * 200 OK with STT results</li>
     * </ol>
     */
    @Test
    void testConvertSessionAudio_SyncEndpointRegression() {
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        List<SttSegmentDto> segments = new ArrayList<>();
        segments.add(SttSegmentDto.builder()
                .id(0)
                .start(0.0)
                .end(1.0)
                .text("안녕하세요")
                .speaker("Speaker 1")
                .build());

        List<SttSpeakerDto> speakers = new ArrayList<>();
        speakers.add(SttSpeakerDto.builder()
                .speakerId("Speaker 1")
                .totalTime(1.0)
                .segmentCount(1)
                .wordCount(1)
                .build());

        SttResultDto sttResultDto = SttResultDto.builder()
                .fullText("안녕하세요")
                .segments(segments)
                .speakers(speakers)
                .language("ko")
                .duration(1.0)
                .build();

        when(authentication.getDetails()).thenReturn(claims);
        when(sttService.convertSessionAudio(sessionId, userId)).thenReturn(sttResultDto);

        ResponseEntity<RestResponse<SttConvertResponse>> response = sttController.convertSessionAudio(
                sessionId, authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody()).isNotNull();
        assertThat(response.getBody().getBody().getFullText()).isEqualTo("안녕하세요");
        verify(sttService, times(1)).convertSessionAudio(sessionId, userId);
    }

    @Test
    void testGetSessionSttResult_Success() {
        // Given: Valid authentication with Claims in details and STT results exist
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        List<SttSegmentDto> segments = new ArrayList<>();
        segments.add(SttSegmentDto.builder()
                .id(0)
                .start(0.0)
                .end(5.0)
                .text("First segment text")
                .speaker("Speaker 1")
                .build());
        segments.add(SttSegmentDto.builder()
                .id(1)
                .start(5.0)
                .end(10.0)
                .text("Second segment text")
                .speaker("Speaker 2")
                .build());

        List<SttSpeakerDto> speakers = new ArrayList<>();
        speakers.add(SttSpeakerDto.builder()
                .speakerId("Speaker 1")
                .totalTime(100.0)
                .segmentCount(1)
                .wordCount(10)
                .build());
        speakers.add(SttSpeakerDto.builder()
                .speakerId("Speaker 2")
                .totalTime(200.0)
                .segmentCount(1)
                .wordCount(20)
                .build());

        SttResultDto sttResultDto = SttResultDto.builder()
                .fullText("Test transcription text")
                .segments(segments)
                .speakers(speakers)
                .language("ko")
                .duration(300.0)
                .build();

        when(authentication.getDetails()).thenReturn(claims);
        when(sttService.getSessionSttResult(anyLong(), anyLong())).thenReturn(sttResultDto);

        // When: Get session STT result
        ResponseEntity<RestResponse<SttConvertResponse>> response = sttController.getSessionSttResult(
                sessionId, authentication);

        // Then: Verify response and service call
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody()).isNotNull();
        assertThat(response.getBody().getBody().getFullText()).isEqualTo("Test transcription text");
        assertThat(response.getBody().getBody().getLanguage()).isEqualTo("ko");
        assertThat(response.getBody().getBody().getDuration()).isEqualTo(300.0);
        assertThat(response.getBody().getBody().getSegments()).hasSize(2);
        assertThat(response.getBody().getBody().getSpeakers()).hasSize(2);
        verify(sttService, times(1)).getSessionSttResult(sessionId, userId);
    }

    /**
     * Tests failure when session does not exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication, session does not exist</li>
     * <li><strong>When</strong>: Get session STT result endpoint is called</li>
     * <li><strong>Then</strong>: Service throws ClientException, exception is
     * propagated (ControllerExceptionHandler will handle it)</li>
     * </ol>
     * 
     * <p>
     * Note: This test verifies that the controller properly propagates the
     * exception.
     * The actual exception handling is done by ControllerExceptionHandler, which is
     * tested separately.
     */
    @Test
    void testGetSessionSttResult_SessionNotFound() {
        // Given: Valid authentication with Claims in details, session does not exist
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        when(authentication.getDetails()).thenReturn(claims);
        when(sttService.getSessionSttResult(anyLong(), anyLong()))
                .thenThrow(new ClientException(ErrorCode.NOT_FOUND, "Session not found. sessionId=%s".formatted(sessionId)));

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> sttController.getSessionSttResult(sessionId, authentication));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Session not found");
        verify(sttService, times(1)).getSessionSttResult(sessionId, userId);
    }

    /**
     * Tests failure when STT results do not exist.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication, STT results do not exist</li>
     * <li><strong>When</strong>: Get session STT result endpoint is called</li>
     * <li><strong>Then</strong>: Service throws ClientException, exception is
     * propagated</li>
     * </ol>
     */
    @Test
    void testGetSessionSttResult_SttResultsNotFound() {
        // Given: Valid authentication with Claims in details, STT results do not exist
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        when(authentication.getDetails()).thenReturn(claims);
        when(sttService.getSessionSttResult(anyLong(), anyLong()))
                .thenThrow(new ClientException(ErrorCode.NOT_FOUND,
                        "STT results not found for session. sessionId=%s".formatted(sessionId)));

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> sttController.getSessionSttResult(sessionId, authentication));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("STT results not found");
        verify(sttService, times(1)).getSessionSttResult(sessionId, userId);
    }

    /**
     * Tests failure when session ownership validation fails.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication, session does not belong to
     * user</li>
     * <li><strong>When</strong>: Get session STT result endpoint is called</li>
     * <li><strong>Then</strong>: Service throws ClientException, exception is
     * propagated</li>
     * </ol>
     */
    @Test
    void testGetSessionSttResult_SessionOwnershipValidation() {
        // Given: Valid authentication with Claims in details, session does not belong to user
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        when(authentication.getDetails()).thenReturn(claims);
        when(sttService.getSessionSttResult(anyLong(), anyLong()))
                .thenThrow(new ClientException(ErrorCode.FORBIDDEN,
                        "Session does not belong to the user. sessionId=%s, userId=%s".formatted(sessionId, userId)));

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> sttController.getSessionSttResult(sessionId, authentication));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
        assertThat(exception.getMessage()).contains("Session does not belong to the user");
        verify(sttService, times(1)).getSessionSttResult(sessionId, userId);
    }
}
