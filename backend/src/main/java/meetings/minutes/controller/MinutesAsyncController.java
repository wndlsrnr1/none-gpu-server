package meetings.minutes.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.accounts.utils.JwtAuthenticationUtils;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ResourceNotFoundException;
import meetings.minutes.controller.model.MinutesAsyncStartRequest;
import meetings.minutes.controller.model.MinutesAsyncRecoveryStartRequest;
import meetings.minutes.controller.model.MinutesAsyncStartResponse;
import meetings.minutes.controller.model.MinutesAsyncStatusResponse;
import meetings.minutes.service.MinutesAsyncPipelineService;
import meetings.minutes.service.model.MinutesAsyncRequestDto;
import meetings.minutes.service.model.MinutesAsyncStatusDto;
import meetings.session.service.SessionService;
import meetings.session.service.RecoveryPrepareService;
import meetings.session.service.model.AudioUploadResultDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 비동기 회의록 생성 API 컨트롤러이다. / REST controller for async minutes generation flow.
 *
 * <p>
 * 호출자/맥락: 웹/앱 클라이언트가 회의록 비동기 생성을 시작하거나 작업 상태를 조회할 때 호출된다.
 * 동기 생성 API와 분리된 `/api/v1/minutes/async` 경로를 통해 장시간 작업을 비동기 파이프라인에 위임한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>비동기 작업 시작 요청을 받아 `MinutesAsyncPipelineService`로 전달</li>
 *   <li>오디오 업로드 + 작업 시작 복합 시나리오 처리</li>
 *   <li>작업 상태 조회 시 완료 상태라면 결과 회의록을 함께 반환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: HTTP Request -> Controller -> Service/Repository -> RestResponse(JSON)
 *
 * <p>
 * 아주 친절한 설명: 이 컨트롤러는 "작업 시작"과 "작업 조회" 두 역할을 담당한다.
 * 실제 STT/Gemini 처리 시간은 길 수 있으므로, 클라이언트는 먼저 jobId를 받고 이후 status를 polling한다.
 * 완료된 경우에만 `result`에 회의록 본문 정보가 포함된다.
 */
@RestController
@RequestMapping("/api/v1/minutes/async")
@RequiredArgsConstructor
@Tag(name = "minutes-async", description = "Async Meeting Minutes API")
public class MinutesAsyncController {

    private final MinutesAsyncPipelineService minutesAsyncPipelineService;
    private final UserRepository userRepository;
    private final SessionService sessionService;
    private final RecoveryPrepareService recoveryPrepareService;

    /**
     * 비동기 회의록 생성 작업을 시작한다.
     *
     * <p>
     * 호출자/맥락: 기존 세션의 녹음 파일이 이미 존재하는 경우 클라이언트가 호출한다.
     *
     * <p>
     * HTTP 요청 예시:
     * <pre>{@code
     * POST /api/v1/minutes/async
     * {
     *   "sessionId": 1,
     *   "templateId": 1,
     *   "meetingDateTime": "2024-01-01T10:00:00"
     * }
     * }</pre>
     *
     * <p>
     * HTTP 응답 예시(202 Accepted):
     * <pre>{@code
     * {
     *   "errorCode": null,
     *   "errorMessage": null,
     *   "body": {
     *     "jobId": 123
     *   }
     * }
     * }</pre>
     *
     * <p>
     * 아주 친절한 설명: 이 API는 오래 걸리는 변환을 즉시 끝내지 않는다.
     * 먼저 `jobId`만 발급하고, 실제 완료 여부는 status API로 확인한다.
     *
     * @param request 작업 시작 요청 DTO (세션/템플릿/회의일시)
     * @param authentication 인증 사용자 정보
     * @return 생성된 비동기 작업 ID를 포함한 응답
     * @throws ResourceNotFoundException 인증 사용자 정보를 찾을 수 없는 경우
     */
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "비동기 회의록 생성 시작 / Start async minutes generation", description = "회의록 생성을 위한 비동기 작업을 시작합니다. / Starts an asynchronous job for meeting minutes generation.")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "작업 시작 성공 / Job started successfully"),
            @ApiResponse(responseCode = "400", description = "잘못된 요청 / Invalid request"),
            @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed")
    })
    public ResponseEntity<RestResponse<MinutesAsyncStartResponse>> startJob(
            @Valid @RequestBody MinutesAsyncStartRequest request,
            Authentication authentication) {
        User user = getAuthenticatedUser(authentication);
        Long jobId = minutesAsyncPipelineService.startJob(user, request.toDto());
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(RestResponse.success(MinutesAsyncStartResponse.of(jobId, request.getSessionId())));
    }

    /**
     * 오디오를 업로드하고 비동기 회의록 생성 작업을 시작한다.
     *
     * <p>
     * 호출자/맥락: 세션 오디오가 아직 업로드되지 않은 클라이언트 흐름에서 사용한다.
     * `SessionService.uploadAudioFile`로 파일을 먼저 저장한 뒤, 업로드된 세션 ID로 비동기 작업을 시작한다.
     *
     * <p>
     * 데이터 흐름: multipart audio -> session 업로드 -> async job 생성 -> jobId 반환
     *
     * <p>
     * 아주 친절한 설명: 한 API에서 "파일 업로드 + 작업 시작"을 처리해 호출 수를 줄인다.
     * 업로드 결과에서 세션 ID를 얻지 못하면 즉시 404 예외로 종료한다.
     * `meetingDateTime`은 ISO-8601 문자열로 전달해야 파싱 오류를 피할 수 있다.
     *
     * @param audio 업로드할 오디오 파일
     * @param templateId 회의록 생성 템플릿 ID
     * @param meetingDateTime 회의 일시(ISO-8601 문자열)
     * @param sessionId 기존 세션 ID(없으면 새 세션 생성 흐름으로 처리)
     * @param authentication 인증 사용자 정보
     * @return 생성된 비동기 작업 ID를 포함한 응답
     * @throws ResourceNotFoundException 업로드 결과에서 세션을 찾을 수 없는 경우
     * @throws java.time.format.DateTimeParseException meetingDateTime 문자열 형식이 ISO-8601이 아닌 경우
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "오디오 업로드 + 비동기 회의록 생성 시작 / Upload audio and start async minutes generation", description = "오디오 파일 업로드 이후 비동기 회의록 생성을 시작합니다. / Uploads audio file and starts async minutes generation.")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "작업 시작 성공 / Job started successfully"),
            @ApiResponse(responseCode = "400", description = "잘못된 요청 / Invalid request"),
            @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed")
    })
    public ResponseEntity<RestResponse<MinutesAsyncStartResponse>> startUploadJob(
            @RequestPart("audio") MultipartFile audio,
            @RequestParam("templateId") Long templateId,
            @RequestParam("meetingDateTime") String meetingDateTime,
            @RequestParam(value = "sessionId", required = false) Long sessionId,
            Authentication authentication) {
        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        User user = getAuthenticatedUser(authentication);

        AudioUploadResultDto uploadResult = sessionService.uploadAudioFile(sessionId, audio, userId);
        if (uploadResult == null || uploadResult.getSession() == null || uploadResult.getSession().getId() == null) {
            throw new ResourceNotFoundException("Session", sessionId != null ? sessionId : -1L);
        }

        MinutesAsyncRequestDto requestDto = MinutesAsyncRequestDto.builder()
                .sessionId(uploadResult.getSession().getId())
                .templateId(templateId)
                .meetingDateTime(java.time.LocalDateTime.parse(meetingDateTime))
                .useRecoverySource(false)
                .build();

        Long jobId = minutesAsyncPipelineService.startJob(user, requestDto);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(RestResponse.success(MinutesAsyncStartResponse.of(jobId, uploadResult.getSession().getId())));
    }

    /**
     * 비동기 회의록 작업 상태를 조회한다.
     *
     * <p>
     * 호출자/맥락: 클라이언트가 `jobId`를 기준으로 polling하며 진행 상태를 추적할 때 사용한다.
     *
     * <p>
     * HTTP 요청 예시:
     * <pre>{@code
     * GET /api/v1/minutes/async/status/123
     * }</pre>
     *
     * <p>
     * HTTP 응답 예시(성공 + 완료):
     * <pre>{@code
     * {
     *   "errorCode": null,
     *   "errorMessage": null,
     *   "body": {
     *     "jobId": 123,
     *     "status": "SUCCEEDED",
     *     "minutesId": 456,
     *     "result": { ... },
     *     "errorMessage": null
     *   }
     * }
     * }</pre>
     *
     * <p>
     * 아주 친절한 설명: RUNNING 상태에서는 진행 정보만 오고,
     * SUCCEEDED 상태에서는 `result`가 함께 와서 추가 조회 없이 화면에 표시할 수 있다.
     * FAILED 상태에서는 `errorMessage`를 확인해 원인 안내에 사용한다.
     *
     * @param jobId 조회 대상 작업 ID
     * @return 작업 상태 및 완료 시 회의록 결과를 포함한 응답
     * @throws ResourceNotFoundException 작업 또는 완료된 회의록 리소스를 찾을 수 없는 경우
     */
    @GetMapping("/status/{jobId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "비동기 작업 상태 조회 / Get async job status", description = "비동기 작업의 현재 상태를 조회합니다. / Retrieves the current status of an async job.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
            @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
            @ApiResponse(responseCode = "404", description = "작업을 찾을 수 없음 / Job not found")
    })
    public ResponseEntity<RestResponse<MinutesAsyncStatusResponse>> getJobStatus(
            @Parameter(description = "작업 ID / Job ID", required = true, example = "123") @PathVariable Long jobId,
            Authentication authentication) {
        User user = getAuthenticatedUser(authentication);
        MinutesAsyncStatusDto status = minutesAsyncPipelineService.getJobStatus(user, jobId);
        return ResponseEntity.ok(RestResponse.success(MinutesAsyncStatusResponse.of(status)));
    }

    @PostMapping("/sessions/{sessionId}/recovery")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<RestResponse<MinutesAsyncStartResponse>> startRecoveryJob(
            @PathVariable Long sessionId,
            @Valid @RequestBody MinutesAsyncRecoveryStartRequest request,
            Authentication authentication) {
        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        User user = getAuthenticatedUser(authentication);
        recoveryPrepareService.prepareRecoverySource(sessionId, userId);

        MinutesAsyncRequestDto requestDto = MinutesAsyncRequestDto.builder()
                .sessionId(sessionId)
                .templateId(request.getTemplateId())
                .meetingDateTime(request.getMeetingDateTime())
                .useRecoverySource(true)
                .build();

        Long jobId = minutesAsyncPipelineService.startJob(user, requestDto);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(RestResponse.success(MinutesAsyncStartResponse.of(jobId, sessionId)));
    }

    /**
     * 인증 정보에서 사용자 엔티티를 조회한다.
     *
     * <p>
     * 호출자/맥락: 본 컨트롤러의 작업 시작 API에서 공통적으로 인증 사용자를 로딩할 때 사용한다.
     *
     * <p>
     * 데이터 흐름: Authentication -> userId 추출 -> UserRepository 조회 -> User 반환
     *
     * <p>
     * 아주 친절한 설명: JWT에 userId가 있어도 DB에 사용자가 없을 수 있다.
     * 이 경우 즉시 예외를 던져 권한 없는 요청이 다음 단계로 내려가지 않게 막는다.
     *
     * @param authentication 스프링 시큐리티 인증 객체
     * @return 인증 주체에 해당하는 User 엔티티
     * @throws ResourceNotFoundException 인증 사용자 ID에 해당하는 사용자가 없는 경우
     */
    private User getAuthenticatedUser(Authentication authentication) {
        Long userId = JwtAuthenticationUtils.getUserId(authentication);
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }
}
