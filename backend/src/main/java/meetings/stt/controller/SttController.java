package meetings.stt.controller;

import meetings.common.controller.RestResponse;
import meetings.stt.controller.model.SttConvertResponse;
import meetings.stt.service.SttService;
import meetings.stt.service.model.SttResultDto;
import meetings.accounts.utils.JwtAuthenticationUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API controller for STT conversion endpoints.
 * 
 * <p>
 * This controller provides HTTP APIs for STT conversion operations.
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
 * All business logic is processed through the {@link SttService} interface.
 */
@RestController
@RequestMapping("/api/v1/stt/sessions")
@RequiredArgsConstructor
@Tag(name = "stt", description = "STT conversion API")
public class SttController {

        private final SttService sttService;

        /**
         * Converts session audio to text using STT service.
         * 
         * <p>
         * This method handles POST requests to convert a session's audio file to text.
         * The session must exist and belong to the authenticated user's company.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * POST /api/v1/stt/sessions/{sessionId}/convert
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
         *     "fullText": "안녕하십니까...",
         *     "segments": [
         *       {
         *         "id": 0,
         *         "start": 3.78,
         *         "end": 5.46,
         *         "text": "안녕하십니까. 안녕하십니까.",
         *         "speaker": "Unknown"
         *       }
         *     ],
         *     "speakers": [
         *       {
         *         "speakerId": "Unknown",
         *         "totalTime": 274.47,
         *         "segmentCount": 88,
         *         "wordCount": 555
         *       }
         *     ],
         *     "language": "ko",
         *     "duration": 300.01
         *   }
         * }
         * }</pre>
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>400 Bad Request: Invalid request or validation error</li>
         * <li>401 Unauthorized: Not authenticated</li>
         * <li>403 Forbidden: Session does not belong to the user's company</li>
         * <li>404 Not Found: Session, recording, or audio file not found</li>
         * <li>500 Internal Server Error: STT conversion failed</li>
         * </ul>
         * 
         * @param sessionId      Session ID to convert audio for (must not be null)
         * @param authentication Authentication object containing user information (must
         *                       not be null)
         * @return Success response with STT conversion results (200 OK)
         */
        @PostMapping("/{sessionId}/convert")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "세션 오디오 STT 변환 / Convert session audio to text", description = "세션의 오디오 파일을 텍스트로 변환합니다. 세션이 존재하고 인증된 사용자의 회사에 속해야 합니다. / Converts a session's audio file to text. The session must exist and belong to the authenticated user's company.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "변환 성공 / Conversion successful"),
                        @ApiResponse(responseCode = "400", description = "잘못된 요청 또는 검증 오류 / Invalid request or validation error"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "세션이 사용자의 회사에 속하지 않음 / Session does not belong to the user's company"),
                        @ApiResponse(responseCode = "404", description = "세션, 녹음 또는 오디오 파일을 찾을 수 없음 / Session, recording, or audio file not found"),
                        @ApiResponse(responseCode = "500", description = "STT 변환 실패 / STT conversion failed")
        })
        public ResponseEntity<RestResponse<SttConvertResponse>> convertSessionAudio(
                        @Parameter(description = "변환할 세션 ID / Session ID to convert", required = true) @PathVariable("sessionId") Long sessionId,
                        Authentication authentication) {

                Long userId = JwtAuthenticationUtils.getUserId(authentication);

                // Call service to convert audio
                SttResultDto sttResult = sttService.convertSessionAudio(sessionId, userId);

                // Convert to response DTO
                SttConvertResponse response = SttConvertResponse.of(sttResult);

                return ResponseEntity.status(HttpStatus.OK).body(RestResponse.success(response));
        }

        /**
         * Retrieves STT conversion results for a session.
         * 
         * <p>
         * This method handles GET requests to retrieve stored STT conversion results
         * for a session. The session must exist and belong to the authenticated user's company,
         * and STT conversion must have been completed.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * GET /api/v1/stt/sessions/{sessionId}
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
         *     "fullText": "안녕하십니까...",
         *     "segments": [
         *       {
         *         "id": 0,
         *         "start": 3.78,
         *         "end": 5.46,
         *         "text": "안녕하십니까. 안녕하십니까.",
         *         "speaker": "Unknown"
         *       }
         *     ],
         *     "speakers": [
         *       {
         *         "speakerId": "Unknown",
         *         "totalTime": 274.47,
         *         "segmentCount": 88,
         *         "wordCount": 555
         *       }
         *     ],
         *     "language": "ko",
         *     "duration": 300.01
         *   }
         * }
         * }</pre>
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>400 Bad Request: Invalid request or validation error</li>
         * <li>401 Unauthorized: Not authenticated</li>
         * <li>403 Forbidden: Session does not belong to the user's company</li>
         * <li>404 Not Found: Session or STT results not found</li>
         * </ul>
         * 
         * @param sessionId      Session ID to retrieve STT results for (must not be null)
         * @param authentication Authentication object containing user information (must
         *                       not be null)
         * @return Success response with STT conversion results (200 OK)
         */
        @GetMapping("/{sessionId}")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "세션 STT 결과 조회 / Get session STT result", description = "세션의 STT 변환 결과를 조회합니다. 세션이 존재하고 인증된 사용자의 회사에 속해야 하며, STT 변환이 완료되어야 합니다. / Retrieves STT conversion results for a session. The session must exist and belong to the authenticated user's company, and STT conversion must have been completed.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @ApiResponse(responseCode = "400", description = "잘못된 요청 또는 검증 오류 / Invalid request or validation error"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "세션이 사용자의 회사에 속하지 않음 / Session does not belong to the user's company"),
                        @ApiResponse(responseCode = "404", description = "세션 또는 STT 결과를 찾을 수 없음 / Session or STT results not found")
        })
        public ResponseEntity<RestResponse<SttConvertResponse>> getSessionSttResult(
                        @Parameter(description = "STT 결과를 조회할 세션 ID / Session ID to retrieve STT results for", required = true) @PathVariable("sessionId") Long sessionId,
                        Authentication authentication) {

                // Extract user ID from authentication
                Long userId = JwtAuthenticationUtils.getUserId(authentication);

                // Call service to retrieve STT results
                SttResultDto sttResult = sttService.getSessionSttResult(sessionId, userId);

                // Convert to response DTO
                SttConvertResponse response = SttConvertResponse.of(sttResult);

                return ResponseEntity.status(HttpStatus.OK).body(RestResponse.success(response));
        }
}
