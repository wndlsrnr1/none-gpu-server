package meetings.session.controller;

import meetings.common.controller.RestResponse;
import meetings.session.controller.model.AudioFileResponse;
import meetings.session.controller.model.AudioUploadResponse;
import meetings.session.controller.model.RecoveryPrepareResponse;
import meetings.session.controller.model.RecoverySessionListResponse;
import meetings.session.controller.model.RecoverySessionResponse;
import meetings.session.controller.model.RecordingStartRequest;
import meetings.session.controller.model.RecordingStartResponse;
import meetings.session.service.RecoveryPrepareService;
import meetings.session.service.RecoveryPrepareResultDto;
import meetings.session.service.RecordingBackupService;
import meetings.session.service.RecordingStartResultDto;
import meetings.session.service.SessionRecoveryQueryService;
import meetings.session.service.SessionService;
import meetings.session.service.model.AudioUploadResultDto;
import meetings.storage.service.model.FileDto;
import meetings.storage.service.FileStorageService;
import meetings.accounts.utils.JwtAuthenticationUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 세션 관리를 위한 REST API 컨트롤러.
 *
 * <p>
 * 맥락: 클라이언트로부터 세션 생성, 오디오 파일 업로드, 조회 등의 HTTP 요청을 받아 처리하는 진입점.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>HTTP 요청 매개변수 추출 및 유효성 검사</li>
 *   <li>비즈니스 로직 처리를 위해 SessionService 호출</li>
 *   <li>서비스 처리 결과를 HTTP 응답 형식(RestResponse)으로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Client (HTTP) -> SessionController -> SessionService -> SessionController -> Client (JSON)
 *
 * <p>
 * 부작용: 오디오 파일 업로드 시 파일 시스템 및 DB 데이터 생성/변경
 *
 * REST API controller for session management endpoints.
 * 
 * <p>
 * This controller provides HTTP APIs for session operations such as audio file
 * upload.
 * 
 * <p>
 * Controller responsibilities:
 * <ul>
 * <li>Receiving HTTP requests and extracting parameters</li>
 * <li>Delegating business logic processing to the service layer</li>
 * <li>Converting service results to HTTP response format</li>
 * </ul>
 * 
 * <p>
 * This controller does not contain business logic and only handles HTTP
 * request/response processing.
 * All business logic is processed through the {@link SessionService} interface.
 */
@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
@Tag(name = "session", description = "Session management API")
public class SessionController {

    private final SessionService sessionService;
    private final RecordingBackupService recordingBackupService;
    private final SessionRecoveryQueryService sessionRecoveryQueryService;
    private final RecoveryPrepareService recoveryPrepareService;
    private final FileStorageService fileStorageService;

    @PostMapping("/recording/start")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<RestResponse<RecordingStartResponse>> startRecording(
            @org.springframework.web.bind.annotation.RequestBody(required = false) RecordingStartRequest request,
            Authentication authentication) {
        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        Long requestedSessionId = request != null ? request.getSessionId() : null;
        boolean recoveryMode = request != null && Boolean.TRUE.equals(request.getRecoveryMode());
        RecordingStartResultDto result = recordingBackupService.startRecording(userId, requestedSessionId, recoveryMode);
        return ResponseEntity.ok(RestResponse.success(RecordingStartResponse.of(result)));
    }

    @GetMapping("/recovery")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<RestResponse<RecoverySessionListResponse>> getRecoverySessions(Authentication authentication) {
        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        RecoverySessionListResponse response = RecoverySessionListResponse.builder()
                .sessions(sessionRecoveryQueryService.getRecoverySessions(userId).stream()
                        .map(RecoverySessionResponse::of)
                        .toList())
                .build();
        return ResponseEntity.ok(RestResponse.success(response));
    }

    @PostMapping("/{sessionId}/recovery/prepare")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<RestResponse<RecoveryPrepareResponse>> prepareRecovery(
            @PathVariable Long sessionId,
            Authentication authentication) {
        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        RecoveryPrepareResultDto result = recoveryPrepareService.prepareRecoverySource(sessionId, userId);
        return ResponseEntity.ok(RestResponse.success(RecoveryPrepareResponse.of(result)));
    }

    /**
     * Uploads an audio file for a session.
     * 
     * <p>
     * This method handles POST requests to upload an audio file for a session.
     * If sessionId is not provided, a new session is created automatically.
     * The file is saved using FileStorageService and linked to the session.
     * 
     * <p>
     * HTTP request example:
     * 
     * <pre>{@code
     * POST /api/v1/sessions/audio/upload
     * Content-Type: multipart/form-data
     * 
     * audio: [binary file data]
     * sessionId: 123 (optional)
     * }</pre>
     * 
     * <p>
     * Success response: 200 OK
     * 
     * <pre>{@code
     * {
     *   "errorCode": null,
     *   "errorMessage": null,
     *   "body": {
     *     "session": {
     *       "id": 123,
     *       "companyId": 1,
     *       "createdById": 10,
     *       "departmentId": null,
     *       "status": "temp_created",
     *       "createdAt": "2024-01-15T10:30:00",
     *       "updatedAt": "2024-01-15T10:30:00"
     *     },
     *     "file": {
     *       "id": 456,
     *       "filePath": "sessions/123/audio.wav",
     *       "sizeBytes": 1024000,
     *       "status": "AVAILABLE",
     *       "createdAt": "2024-01-15T10:30:00",
     *       "updatedAt": "2024-01-15T10:30:00"
     *     }
     *   }
     * }
     * }</pre>
     * 
     * <p>
     * Error responses:
     * <ul>
     * <li>400 Bad Request: Invalid file or validation error</li>
     * <li>401 Unauthorized: Not authenticated or no active membership</li>
     * <li>403 Forbidden: Session does not belong to the user's company</li>
     * <li>404 Not Found: Session not found</li>
     * </ul>
     * 
     * @param audio          Audio file to upload (must not be null)
     * @param sessionId      Session ID (optional, if not provided a new session is
     *                       created)
     * @param authentication Authentication object containing user information (must
     *                       not be null)
     * @return Success response with session and file information (200 OK)
     */
    @PostMapping(value = "/audio/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "오디오 파일 업로드 / Upload audio file",
            description = "세션에 오디오 파일을 업로드합니다. sessionId가 제공되지 않으면 새 세션이 자동으로 생성됩니다. / Uploads an audio file for a session. If sessionId is not provided, a new session is automatically created.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "업로드 성공 / Upload successful"),
            @ApiResponse(responseCode = "400", description = "파일 검증 오류 또는 비즈니스 규칙 위반 / File validation error or business rule violation"),
            @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership"),
            @ApiResponse(responseCode = "403", description = "세션이 사용자의 회사에 속하지 않음 / Session does not belong to the user's company"),
            @ApiResponse(responseCode = "404", description = "세션을 찾을 수 없음 / Session not found")
    })
    public ResponseEntity<RestResponse<AudioUploadResponse>> uploadAudioFile(
            @Parameter(
                    description = "업로드할 오디오 파일 / Audio file to upload",
                    required = true,
                    content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE, schema = @Schema(type = "string", format = "binary"))
            ) @RequestPart("audio") MultipartFile audio,
            @Parameter(description = "세션 ID (선택사항, 제공되지 않으면 새 세션 생성) / Session ID (optional, creates new session if not provided)") @RequestParam(value = "sessionId", required = false) Long sessionId,
            Authentication authentication) {

        // Extract user ID from authentication
        Long userId = JwtAuthenticationUtils.getUserId(authentication);

        // Call service to upload audio file
        AudioUploadResultDto resultDto = sessionService.uploadAudioFile(sessionId, audio, userId);

        // Convert to response DTO
        AudioUploadResponse response = AudioUploadResponse.of(resultDto);

        return ResponseEntity.ok(RestResponse.success(response));
    }

    /**
     * Uploads an audio file for a session (PUT method with required sessionId).
     * 
     * <p>
     * This method handles PUT requests to upload an audio file for an existing session.
     * The sessionId is required and must belong to the authenticated user's company.
     * The file is saved using FileStorageService and linked to the session.
     * 
     * <p>
     * HTTP request example:
     * 
     * <pre>{@code
     * PUT /api/v1/sessions/audio/upload?sessionId=123
     * Content-Type: multipart/form-data
     * 
     * audio: [binary file data]
     * }</pre>
     * 
     * <p>
     * Success response: 200 OK
     * 
     * <pre>{@code
     * {
     *   "errorCode": null,
     *   "errorMessage": null,
     *   "body": {
     *     "session": {
     *       "id": 123,
     *       "companyId": 1,
     *       "createdById": 10,
     *       "departmentId": null,
     *       "status": "temp_created",
     *       "createdAt": "2024-01-15T10:30:00",
     *       "updatedAt": "2024-01-15T10:30:00"
     *     },
     *     "file": {
     *       "id": 456,
     *       "filePath": "sessions/123/audio.wav",
     *       "sizeBytes": 1024000,
     *       "status": "AVAILABLE",
     *       "createdAt": "2024-01-15T10:30:00",
     *       "updatedAt": "2024-01-15T10:30:00"
     *     }
     *   }
     * }
     * }</pre>
     * 
     * <p>
     * Error responses:
     * <ul>
     * <li>400 Bad Request: Invalid file, validation error, or sessionId not provided</li>
     * <li>401 Unauthorized: Not authenticated or no active membership</li>
     * <li>403 Forbidden: Session does not belong to the user's company</li>
     * <li>404 Not Found: Session not found</li>
     * </ul>
     * 
     * @param audio          Audio file to upload (must not be null)
     * @param sessionId      Session ID (required, must not be null)
     * @param authentication Authentication object containing user information (must
     *                       not be null)
     * @return Success response with session and file information (200 OK)
     */
    @PutMapping(value = "/audio/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "세션 오디오 파일 업로드 (PUT) / Upload session audio file (PUT)",
            description = "기존 세션에 오디오 파일을 업로드합니다. sessionId는 필수이며, 세션은 인증된 사용자의 회사에 속해야 합니다. / Uploads an audio file for an existing session. sessionId is required, and the session must belong to the authenticated user's company.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "업로드 성공 / Upload successful"),
            @ApiResponse(responseCode = "400", description = "파일 검증 오류, 비즈니스 규칙 위반 또는 sessionId 미제공 / File validation error, business rule violation, or sessionId not provided"),
            @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership"),
            @ApiResponse(responseCode = "403", description = "세션이 사용자의 회사에 속하지 않음 / Session does not belong to the user's company"),
            @ApiResponse(responseCode = "404", description = "세션을 찾을 수 없음 / Session not found")
    })
    public ResponseEntity<RestResponse<AudioUploadResponse>> uploadAudioFilePut(
            @Parameter(
                    description = "업로드할 오디오 파일 / Audio file to upload",
                    required = true,
                    content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE, schema = @Schema(type = "string", format = "binary"))
            ) @RequestPart("audio") MultipartFile audio,
            @Parameter(description = "세션 ID (필수) / Session ID (required)", required = true) @RequestParam("sessionId") Long sessionId,
            Authentication authentication) {

        // Extract user ID from authentication
        Long userId = JwtAuthenticationUtils.getUserId(authentication);

        // Call service to upload audio file
        AudioUploadResultDto resultDto = sessionService.uploadAudioFile(sessionId, audio, userId);

        // Convert to response DTO
        AudioUploadResponse response = AudioUploadResponse.of(resultDto);

        return ResponseEntity.ok(RestResponse.success(response));
    }

    /**
     * Retrieves audio file information for a session.
     * 
     * <p>
     * This method handles GET requests to retrieve audio file information for a session.
     * The session must exist and belong to the authenticated user's company.
     * 
     * <p>
     * HTTP request example:
     * 
     * <pre>{@code
     * GET /api/v1/sessions/123/audio
     * }</pre>
     * 
     * <p>
     * Success response: 200 OK
     * 
     * <pre>{@code
     * {
     *   "errorCode": null,
     *   "errorMessage": null,
     *   "body": {
     *     "file": {
     *       "id": 456,
     *       "filePath": "sessions/123/audio.wav",
     *       "sizeBytes": 1024000,
     *       "extension": "wav",
     *       "durationSec": 300,
     *       "status": "AVAILABLE",
     *       "createdAt": "2024-01-15T10:30:00",
     *       "updatedAt": "2024-01-15T10:30:00"
     *     }
     *   }
     * }
     * }</pre>
     * 
     * <p>
     * Error responses:
     * <ul>
     * <li>401 Unauthorized: Not authenticated or no active membership</li>
     * <li>403 Forbidden: Session does not belong to the user's company</li>
     * <li>404 Not Found: Session, session recording, or audio file not found</li>
     * </ul>
     * 
     * @param sessionId      Session ID to retrieve audio file for (must not be null)
     * @param authentication Authentication object containing user information (must
     *                       not be null)
     * @return Success response with audio file information (200 OK)
     */
    @GetMapping("/{sessionId}/audio")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "세션 오디오 파일 조회 / Get session audio file",
            description = "세션에 연결된 오디오 파일 정보를 조회합니다. 세션은 인증된 사용자의 회사에 속해야 합니다. / Retrieves audio file information for a session. The session must belong to the authenticated user's company.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
            @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership"),
            @ApiResponse(responseCode = "403", description = "세션이 사용자의 회사에 속하지 않음 / Session does not belong to the user's company"),
            @ApiResponse(responseCode = "404", description = "세션, 세션 녹음 또는 오디오 파일을 찾을 수 없음 / Session, session recording, or audio file not found")
    })
    public ResponseEntity<RestResponse<AudioFileResponse>> getAudioFile(
            @Parameter(description = "조회할 세션 ID / Session ID to retrieve", required = true) @PathVariable("sessionId") Long sessionId,
            Authentication authentication) {

        // Extract user ID from authentication
        Long userId = JwtAuthenticationUtils.getUserId(authentication);

        // Call service to get audio file
        FileDto fileDto = sessionService.getAudioFile(sessionId, userId);

        // Convert to response DTO
        AudioFileResponse response = AudioFileResponse.of(fileDto);

        return ResponseEntity.ok(RestResponse.success(response));
    }

    @GetMapping("/{sessionId}/audio/download")
    @PreAuthorize("isAuthenticated()")
    @Operation(
            summary = "세션 녹음 파일 다운로드 / Download session recording audio",
            description = "세션의 업로드본과 백업본 중 더 긴 녹음 파일을 attachment로 반환합니다. 세션은 인증된 사용자의 회사에 속해야 합니다. / Returns the longer downloadable audio source for a session. The session must belong to the authenticated user's company.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "다운로드 성공 / Download successful"),
            @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership"),
            @ApiResponse(responseCode = "403", description = "세션이 사용자의 회사에 속하지 않음 / Session does not belong to the user's company"),
            @ApiResponse(responseCode = "404", description = "세션, 세션 녹음 또는 오디오 파일을 찾을 수 없음 / Session, session recording, or audio file not found")
    })
    public ResponseEntity<Resource> downloadAudioFile(
            @Parameter(description = "다운로드할 세션 ID / Session ID to download", required = true) @PathVariable("sessionId") Long sessionId,
            Authentication authentication) {

        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        FileDto fileDto = sessionService.getDownloadAudioFile(sessionId, userId);
        Resource content = fileStorageService.getFileContent(fileDto.getId());
        String extension = fileDto.getExtension() != null && !fileDto.getExtension().isBlank()
                ? fileDto.getExtension()
                : "bin";
        MediaType contentType = switch (extension.toLowerCase()) {
            case "webm" -> MediaType.parseMediaType("audio/webm");
            case "wav" -> MediaType.parseMediaType("audio/wav");
            default -> MediaTypeFactory.getMediaType("recording." + extension)
                    .orElse(MediaType.APPLICATION_OCTET_STREAM);
        };

        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                .contentType(contentType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"recording-%d.%s\"".formatted(sessionId, extension));

        if (fileDto.getSizeBytes() != null) {
            builder.contentLength(fileDto.getSizeBytes());
        }

        return builder.body(content);
    }
}
