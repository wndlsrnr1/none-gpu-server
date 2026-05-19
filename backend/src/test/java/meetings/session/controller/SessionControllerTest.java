package meetings.session.controller;

import io.jsonwebtoken.Claims;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.session.controller.model.AudioFileResponse;
import meetings.session.controller.model.AudioUploadResponse;
import meetings.session.controller.model.RecordingStartRequest;
import meetings.session.controller.model.RecordingStartResponse;
import meetings.session.service.RecoveryPrepareService;
import meetings.session.service.RecordingBackupService;
import meetings.session.service.RecordingStartResultDto;
import meetings.session.service.SessionRecoveryQueryService;
import meetings.session.service.SessionService;
import meetings.session.service.model.AudioUploadResultDto;
import meetings.session.service.model.SessionDto;
import meetings.storage.service.model.FileDto;
import meetings.session.entity.SessionStatus;
import meetings.storage.entity.FileStatus;
import meetings.storage.service.FileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.web.multipart.MultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * Test class for SessionController.
 * 
 * <p>
 * This test class contains unit tests for the session controller endpoints.
 * It tests the controller's behavior by directly calling controller methods
 * with mocked dependencies.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mockito to mock SessionService and Authentication</li>
 * <li>Uses actual audio files from test resources</li>
 * <li>Directly tests controller's upload audio file method</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates HTTP response status and metadata</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class SessionControllerTest {

    @Mock
    private SessionService sessionService;

    @Mock
    private Authentication authentication;

    @Mock
    private RecordingBackupService recordingBackupService;

    @Mock
    private SessionRecoveryQueryService sessionRecoveryQueryService;

    @Mock
    private RecoveryPrepareService recoveryPrepareService;

    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private SessionController sessionController;

    private Long userId;
    private Long sessionId;
    private Long fileId;

    @BeforeEach
    void setUp() {
        userId = 1L;
        sessionId = 100L;
        fileId = 200L;
    }

    @Test
    void testStartRecording_Success() {
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);
        when(authentication.getDetails()).thenReturn(claims);

        when(recordingBackupService.startRecording(userId, null, false)).thenReturn(RecordingStartResultDto.builder()
                .sessionId(sessionId)
                .backupWsUrl("/ws/sessions/100/recording-backup")
                .recoveryMode(false)
                .build());

        ResponseEntity<RestResponse<RecordingStartResponse>> response = sessionController.startRecording(
                new RecordingStartRequest(),
                authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody()).isNotNull();
        assertThat(response.getBody().getBody().getSessionId()).isEqualTo(sessionId);
        assertThat(response.getBody().getBody().getBackupWsUrl()).isEqualTo("/ws/sessions/100/recording-backup");
    }

    /**
     * Tests successful audio file upload.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication, actual webm audio file, service returns
     * success</li>
     * <li><strong>When</strong>: Upload audio file endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with correct parameters, returns 200 OK
     * with session and file information including metadata</li>
     * </ol>
     */
    @Test
    void testUploadAudioFile_Success() throws Exception {
        // Given: Valid authentication with Claims in details, actual webm audio file
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        byte[] fileContent = resource.getInputStream().readAllBytes();
        MultipartFile audioFile = new MockMultipartFile(
                "audio",
                "test-audio.webm",
                "audio/webm",
                fileContent);

        SessionDto sessionDto = SessionDto.builder()
                .id(sessionId)
                .companyId(10L)
                .createdById(userId)
                .departmentId(20L)
                .status(SessionStatus.TEMP_CREATED)
                .build();

        FileDto fileDto = FileDto.builder()
                .id(fileId)
                .filePath("sessions/%d/audio.webm".formatted(sessionId))
                .sizeBytes((long) fileContent.length)
                .extension("webm")
                .durationSec(300L)
                .status(FileStatus.AVAILABLE)
                .build();

        AudioUploadResultDto resultDto = AudioUploadResultDto.builder()
                .session(sessionDto)
                .file(fileDto)
                .build();

        when(authentication.getDetails()).thenReturn(claims);
        when(sessionService.uploadAudioFile(any(), any(), anyLong())).thenReturn(resultDto);

        // When: Upload audio file
        ResponseEntity<RestResponse<AudioUploadResponse>> response = sessionController.uploadAudioFile(
                audioFile, null, authentication);

        // Then: Verify response and service call
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody()).isNotNull();
        assertThat(response.getBody().getBody().getSession()).isNotNull();
        assertThat(response.getBody().getBody().getSession().getId()).isEqualTo(sessionId);
        assertThat(response.getBody().getBody().getFile()).isNotNull();
        assertThat(response.getBody().getBody().getFile().getExtension()).isEqualTo("webm");
        assertThat(response.getBody().getBody().getFile().getDurationSec()).isNotNull();

        verify(sessionService, times(1)).uploadAudioFile(null, audioFile, userId);
    }

    /**
     * Tests successful audio file upload with new session creation.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication, sessionId is null, actual webm audio
     * file</li>
     * <li><strong>When</strong>: Upload audio file endpoint is called</li>
     * <li><strong>Then</strong>: New session is created, file is uploaded with metadata</li>
     * </ol>
     */
    @Test
    void testUploadAudioFile_NewSession_Success() throws Exception {
        // Given: Valid authentication, sessionId is null, actual webm audio file
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        byte[] fileContent = resource.getInputStream().readAllBytes();
        MultipartFile audioFile = new MockMultipartFile(
                "audio",
                "test-audio.webm",
                "audio/webm",
                fileContent);

        SessionDto sessionDto = SessionDto.builder()
                .id(sessionId)
                .companyId(10L)
                .createdById(userId)
                .status(SessionStatus.TEMP_CREATED)
                .build();

        FileDto fileDto = FileDto.builder()
                .id(fileId)
                .filePath("sessions/%d/audio.webm".formatted(sessionId))
                .sizeBytes((long) fileContent.length)
                .extension("webm")
                .durationSec(300L)
                .status(FileStatus.AVAILABLE)
                .build();

        AudioUploadResultDto resultDto = AudioUploadResultDto.builder()
                .session(sessionDto)
                .file(fileDto)
                .build();

        when(authentication.getDetails()).thenReturn(claims);
        when(sessionService.uploadAudioFile(any(), any(), anyLong())).thenReturn(resultDto);

        // When: Upload audio file with null sessionId
        ResponseEntity<RestResponse<AudioUploadResponse>> response = sessionController.uploadAudioFile(
                audioFile, null, authentication);

        // Then: New session created, file uploaded with metadata
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getBody().getSession()).isNotNull();
        assertThat(response.getBody().getBody().getSession().getId()).isEqualTo(sessionId);
        assertThat(response.getBody().getBody().getFile().getExtension()).isEqualTo("webm");

        verify(sessionService, times(1)).uploadAudioFile(null, audioFile, userId);
    }

    /**
     * Tests that unauthorized request throws exception.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Authentication without Claims (unauthorized)</li>
     * <li><strong>When</strong>: Upload audio file endpoint is called</li>
     * <li><strong>Then</strong>: IllegalArgumentException is thrown (JwtAuthenticationUtils
     * fails)</li>
     * </ol>
     */
    @Test
    void testUploadAudioFile_Unauthorized() {
        // Given: Authentication without Claims (unauthorized)
        MultipartFile audioFile = mock(MultipartFile.class);
        when(authentication.getDetails()).thenReturn(null);

        // When/Then: IllegalArgumentException thrown (JwtAuthenticationUtils.getUserId fails)
        assertThrows(IllegalArgumentException.class,
                () -> sessionController.uploadAudioFile(audioFile, null, authentication));

        verify(sessionService, never()).uploadAudioFile(any(), any(), anyLong());
    }

    /**
     * Tests that webm file upload response contains metadata.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Actual webm audio file, service returns result with metadata</li>
     * <li><strong>When</strong>: Upload audio file endpoint is called</li>
     * <li><strong>Then</strong>: Response contains extension and durationSec metadata</li>
     * </ol>
     */
    @Test
    void testUploadAudioFile_WebmFile_ResponseContainsMetadata() throws Exception {
        // Given: Actual webm audio file, service returns result with metadata
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        byte[] fileContent = resource.getInputStream().readAllBytes();
        MultipartFile audioFile = new MockMultipartFile(
                "audio",
                "test-audio.webm",
                "audio/webm",
                fileContent);

        SessionDto sessionDto = SessionDto.builder()
                .id(sessionId)
                .companyId(10L)
                .createdById(userId)
                .status(SessionStatus.TEMP_CREATED)
                .build();

        FileDto fileDto = FileDto.builder()
                .id(fileId)
                .filePath("sessions/%d/audio.webm".formatted(sessionId))
                .sizeBytes((long) fileContent.length)
                .extension("webm")
                .durationSec(300L)
                .status(FileStatus.AVAILABLE)
                .build();

        AudioUploadResultDto resultDto = AudioUploadResultDto.builder()
                .session(sessionDto)
                .file(fileDto)
                .build();

        when(authentication.getDetails()).thenReturn(claims);
        when(sessionService.uploadAudioFile(any(), any(), anyLong())).thenReturn(resultDto);

        // When: Upload webm file
        ResponseEntity<RestResponse<AudioUploadResponse>> response = sessionController.uploadAudioFile(
                audioFile, sessionId, authentication);

        // Then: Response contains metadata
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getBody().getFile()).isNotNull();
        assertThat(response.getBody().getBody().getFile().getExtension()).isEqualTo("webm");
        assertThat(response.getBody().getBody().getFile().getDurationSec()).isEqualTo(300L);

        verify(sessionService, times(1)).uploadAudioFile(sessionId, audioFile, userId);
    }

    /**
     * Tests successful audio file upload using PUT method with required sessionId.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication, actual webm audio file, sessionId provided</li>
     * <li><strong>When</strong>: PUT upload audio file endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with sessionId, returns 200 OK with session and file information</li>
     * </ol>
     */
    @Test
    void testUploadAudioFilePut_Success() throws Exception {
        // Given: Valid authentication with Claims in details, actual webm audio file, sessionId provided
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        byte[] fileContent = resource.getInputStream().readAllBytes();
        MultipartFile audioFile = new MockMultipartFile(
                "audio",
                "test-audio.webm",
                "audio/webm",
                fileContent);

        SessionDto sessionDto = SessionDto.builder()
                .id(sessionId)
                .companyId(10L)
                .createdById(userId)
                .departmentId(20L)
                .status(SessionStatus.TEMP_CREATED)
                .build();

        FileDto fileDto = FileDto.builder()
                .id(fileId)
                .filePath("sessions/%d/audio.webm".formatted(sessionId))
                .sizeBytes((long) fileContent.length)
                .extension("webm")
                .durationSec(300L)
                .status(FileStatus.AVAILABLE)
                .build();

        AudioUploadResultDto resultDto = AudioUploadResultDto.builder()
                .session(sessionDto)
                .file(fileDto)
                .build();

        when(authentication.getDetails()).thenReturn(claims);
        when(sessionService.uploadAudioFile(anyLong(), any(), anyLong())).thenReturn(resultDto);

        // When: PUT upload audio file with sessionId
        ResponseEntity<RestResponse<AudioUploadResponse>> response = sessionController.uploadAudioFilePut(
                audioFile, sessionId, authentication);

        // Then: Verify response and service call
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody()).isNotNull();
        assertThat(response.getBody().getBody().getSession()).isNotNull();
        assertThat(response.getBody().getBody().getSession().getId()).isEqualTo(sessionId);
        assertThat(response.getBody().getBody().getFile()).isNotNull();
        assertThat(response.getBody().getBody().getFile().getExtension()).isEqualTo("webm");

        verify(sessionService, times(1)).uploadAudioFile(sessionId, audioFile, userId);
    }

    /**
     * Tests that PUT endpoint throws exception when sessionId is null.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication, actual webm audio file, sessionId is null</li>
     * <li><strong>When</strong>: PUT upload audio file endpoint is called</li>
     * <li><strong>Then</strong>: ClientException with BAD_REQUEST is thrown</li>
     * </ol>
     */
    @Test
    void testUploadAudioFilePut_SessionIdNull_ThrowsException() throws Exception {
        // Given: Valid authentication, actual webm audio file, sessionId is null
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        ClassPathResource resource = new ClassPathResource("audio/test-audio.webm");
        byte[] fileContent = resource.getInputStream().readAllBytes();
        MultipartFile audioFile = new MockMultipartFile(
                "audio",
                "test-audio.webm",
                "audio/webm",
                fileContent);

        when(authentication.getDetails()).thenReturn(claims);
        when(sessionService.uploadAudioFile(any(), any(), anyLong()))
                .thenThrow(new ClientException(ErrorCode.BAD_REQUEST, "Session ID is required. sessionId must not be null"));

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> sessionController.uploadAudioFilePut(audioFile, null, authentication));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("Session ID is required");

        verify(sessionService, times(1)).uploadAudioFile(null, audioFile, userId);
    }

    /**
     * Tests successful audio file retrieval.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication, sessionId, service returns file information</li>
     * <li><strong>When</strong>: GET audio file endpoint is called</li>
     * <li><strong>Then</strong>: Service is called with sessionId, returns 200 OK with file information</li>
     * </ol>
     */
    @Test
    void testGetAudioFile_Success() {
        // Given: Valid authentication with Claims in details, service returns file information
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        FileDto fileDto = FileDto.builder()
                .id(fileId)
                .filePath("sessions/%d/audio.webm".formatted(sessionId))
                .sizeBytes(1024000L)
                .extension("webm")
                .durationSec(300L)
                .status(FileStatus.AVAILABLE)
                .build();

        when(authentication.getDetails()).thenReturn(claims);
        when(sessionService.getAudioFile(anyLong(), anyLong())).thenReturn(fileDto);

        // When: Get audio file
        ResponseEntity<RestResponse<AudioFileResponse>> response = sessionController.getAudioFile(
                sessionId, authentication);

        // Then: Verify response and service call
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBody()).isNotNull();
        assertThat(response.getBody().getBody().getFile()).isNotNull();
        assertThat(response.getBody().getBody().getFile().getId()).isEqualTo(fileId);
        assertThat(response.getBody().getBody().getFile().getFilePath()).contains("sessions");
        assertThat(response.getBody().getBody().getFile().getExtension()).isEqualTo("webm");
        assertThat(response.getBody().getBody().getFile().getDurationSec()).isEqualTo(300L);

        verify(sessionService, times(1)).getAudioFile(sessionId, userId);
    }

    /**
     * Tests that GET endpoint throws exception when audio file is not found.
     * 
     * <p>
     * Test scenario (Given-When-Then):
     * <ol>
     * <li><strong>Given</strong>: Valid authentication, sessionId, service throws NOT_FOUND exception</li>
     * <li><strong>When</strong>: GET audio file endpoint is called</li>
     * <li><strong>Then</strong>: ClientException with NOT_FOUND is thrown</li>
     * </ol>
     */
    @Test
    void testGetAudioFile_FileNotFound_ThrowsException() {
        // Given: Valid authentication, service throws NOT_FOUND exception
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);

        when(authentication.getDetails()).thenReturn(claims);
        when(sessionService.getAudioFile(anyLong(), anyLong()))
                .thenThrow(new ClientException(ErrorCode.NOT_FOUND,
                        "Audio file not found for session. sessionId=%s".formatted(sessionId)));

        // When/Then: ClientException thrown
        ClientException exception = assertThrows(ClientException.class,
                () -> sessionController.getAudioFile(sessionId, authentication));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(exception.getMessage()).contains("Audio file not found");

        verify(sessionService, times(1)).getAudioFile(sessionId, userId);
    }

    @Test
    void downloadAudioFile_AttachmentBinary() throws Exception {
        Claims claims = mock(Claims.class);
        when(claims.get("user_id", Long.class)).thenReturn(userId);
        byte[] payload = "recording-bytes".getBytes();
        FileDto fileDto = FileDto.builder()
                .id(fileId)
                .filePath("sessions/%d/recording-backup/recording-backup.wav".formatted(sessionId))
                .sizeBytes((long) payload.length)
                .extension("wav")
                .durationSec(300L)
                .status(FileStatus.AVAILABLE)
                .build();

        when(authentication.getDetails()).thenReturn(claims);
        when(sessionService.getDownloadAudioFile(sessionId, userId)).thenReturn(fileDto);
        when(fileStorageService.getFileContent(fileId)).thenReturn(new ByteArrayResource(payload));

        ResponseEntity<Resource> response = sessionController.downloadAudioFile(sessionId, authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION))
                .isEqualTo("attachment; filename=\"recording-100.wav\"");
        assertThat(response.getHeaders().getContentLength()).isEqualTo(payload.length);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.parseMediaType("audio/wav"));
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getInputStream().readAllBytes()).isEqualTo(payload);
        verify(sessionService).getDownloadAudioFile(sessionId, userId);
        verify(fileStorageService).getFileContent(fileId);
    }
}
