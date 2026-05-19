package meetings.minutes.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import meetings.common.controller.PageResponse;
import meetings.common.exception.ResourceNotFoundException;
import meetings.minutes.controller.model.MinutesGenerateRequest;
import meetings.minutes.controller.model.MinutesDocumentEmailSendRequest;
import meetings.minutes.controller.model.MinutesDocumentEmailSendResponse;
import meetings.minutes.controller.model.MinutesListResponse;
import meetings.minutes.controller.model.MinutesResponse;
import meetings.minutes.controller.model.MinutesUpdateRequest;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.service.MinutesDocumentEmailService;
import meetings.minutes.service.MinutesDocumentService;
import meetings.minutes.service.MinutesService;
import meetings.minutes.service.model.MinutesDocumentEmailSendResultDto;
import meetings.minutes.service.model.MinutesDocumentResultDto;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.model.FileDto;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * REST Controller for managing Meeting Minutes.
 *
 * <p>
 * Provides endpoints for generating, retrieving, and updating meeting minutes.
 */
@RestController
@RequestMapping("/api/v1/minutes")
@RequiredArgsConstructor
@Tag(name = "minutes", description = "Meeting Minutes Management API")
public class MinutesController {

        private final MinutesService minutesService;
        private final MinutesDocumentService minutesDocumentService;
        private final MinutesDocumentEmailService minutesDocumentEmailService;
        private final FileStorageService fileStorageService;
        private final UserRepository userRepository;
        private final ObjectMapper objectMapper;

        /**
         * Generates new meeting minutes.
         *
         * @param request        Request containing session ID and template ID
         * @param authentication Authentication object
         * @return Created minutes response
         */
        @PostMapping
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "회의록 생성 / Generate meeting minutes", description = "세션 ID와 템플릿 ID를 받아 회의록을 생성합니다. / Generates meeting minutes using session ID and template ID.")
        @ApiResponses({
                        @ApiResponse(responseCode = "201", description = "생성 성공 / Generation successful"),
                        @ApiResponse(responseCode = "400", description = "잘못된 요청 또는 전사 데이터 없음 / Invalid request or no transcript data"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "404", description = "세션 또는 템플릿을 찾을 수 없음 / Session or template not found")
        })
        public ResponseEntity<RestResponse<MinutesResponse>> generateMinutes(
                        @Valid @RequestBody MinutesGenerateRequest request,
                        Authentication authentication) {
                User user = getAuthenticatedUser(authentication);
                MinutesResultDto result = minutesService.generateMinutes(user, request.toDto());
                return ResponseEntity.status(HttpStatus.CREATED).body(RestResponse.success(MinutesResponse.of(result)));
        }

        /**
         * Retrieves a paginated list of meeting minutes with filters.
         * 
         * <p>
         * This method handles GET requests to retrieve a paginated list of meeting
         * minutes
         * belonging to the authenticated user's company.
         * Supports filtering, searching, and sorting.
         * 
         * @param keyword        Search keyword for title, summary, or full content
         *                       (optional)
         * @param meetingAtFrom  Meeting date range start (optional)
         * @param meetingAtTo    Meeting date range end (optional)
         * @param createdAtFrom  Creation date range start (optional)
         * @param createdAtTo    Creation date range end (optional)
         * @param updatedAtFrom  Update date range start (optional)
         * @param updatedAtTo    Update date range end (optional)
         * @param departmentName Department name filter (optional)
         * @param templateName   Template name filter (optional)
         * @param createdById    Creator ID filter (optional)
         * @param categoryId     Template category ID filter (optional)
         * @param pageable       Pageable object for pagination and sorting
         * @param authentication Authentication object
         * @return Success response with paginated minutes list
         */
        @GetMapping
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "회의록 목록 조회 / List meeting minutes", description = "필터링, 검색, 정렬을 지원하는 페이지네이션된 회의록 목록을 조회합니다. 사용자 회사의 회의록만 조회됩니다. / Retrieves a paginated list of meeting minutes with support for filtering, searching, and sorting. Only minutes belonging to the user's company are returned.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed")
        })
        public ResponseEntity<RestResponse<PageResponse<MinutesListResponse>>> listMinutes(
                        @Parameter(description = "검색 키워드 (제목, 요약, 내용) / Search keyword (title, summary, full content)", example = "프로젝트") @RequestParam(required = false) String keyword,
                        @Parameter(description = "회의 일시 시작 범위 (ISO 8601) / Meeting date range start (ISO 8601)", example = "2024-01-01T00:00:00") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime meetingAtFrom,
                        @Parameter(description = "회의 일시 종료 범위 (ISO 8601) / Meeting date range end (ISO 8601)", example = "2024-12-31T23:59:59") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime meetingAtTo,
                        @Parameter(description = "생성일 시작 범위 (ISO 8601) / Creation date range start (ISO 8601)", example = "2024-01-01T00:00:00") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime createdAtFrom,
                        @Parameter(description = "생성일 종료 범위 (ISO 8601) / Creation date range end (ISO 8601)", example = "2024-12-31T23:59:59") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime createdAtTo,
                        @Parameter(description = "수정일 시작 범위 (ISO 8601) / Update date range start (ISO 8601)", example = "2024-01-01T00:00:00") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime updatedAtFrom,
                        @Parameter(description = "수정일 종료 범위 (ISO 8601) / Update date range end (ISO 8601)", example = "2024-12-31T23:59:59") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime updatedAtTo,
                        @Parameter(description = "부서 이름 / Department name", example = "개발팀") @RequestParam(required = false) String departmentName,
                        @Parameter(description = "템플릿 이름 / Template name", example = "주간 회의") @RequestParam(required = false) String templateName,
                        @Parameter(description = "작성자 ID / Creator ID", example = "1") @RequestParam(required = false) Long createdById,
                        @Parameter(description = "템플릿 카테고리 ID / Template category ID", example = "1") @RequestParam(required = false) Long categoryId,
                        @Parameter(description = "페이지네이션 및 정렬 파라미터 / Pagination and sorting parameters") Pageable pageable,
                        Authentication authentication) {

                User user = getAuthenticatedUser(authentication);

                Page<MinutesResultDto> minutesPage = minutesService.list(
                                user.getId(),
                                keyword,
                                meetingAtFrom, meetingAtTo,
                                createdAtFrom, createdAtTo,
                                updatedAtFrom, updatedAtTo,
                                departmentName,
                                templateName,
                                createdById,
                                categoryId,
                                pageable);

                List<MinutesListResponse> results = minutesPage.getContent().stream()
                                .map(MinutesListResponse::of)
                                .collect(Collectors.toList());

                PageResponse<MinutesListResponse> pageResponse = PageResponse.of(minutesPage, results);

                return ResponseEntity.ok(RestResponse.success(pageResponse));
        }

        /**
         * Retrieves meeting minutes by ID.
         *
         * @param id Minutes ID
         * @return Minutes response
         */
        @GetMapping("/{id}")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "회의록 조회 / Get meeting minutes", description = "ID로 회의록을 조회합니다. / Retrieves meeting minutes by ID.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "404", description = "회의록을 찾을 수 없음 / Minutes not found")
        })
        public ResponseEntity<RestResponse<MinutesResponse>> getMinutes(
                        @Parameter(description = "회의록 ID / Minutes ID", required = true) @PathVariable Long id,
                        Authentication authentication) {
                User user = getAuthenticatedUser(authentication);
                MinutesResultDto result = minutesService.getMinutes(user, id);
                return ResponseEntity.ok(RestResponse.success(MinutesResponse.of(result)));
        }

        @GetMapping("/{id}/documents")
        @PreAuthorize("isAuthenticated()")
        @Operation(
                        summary = "회의록 문서 다운로드 / Download minutes document",
                        description = "minutesId 기준으로 요청 포맷 문서를 새로 생성한 뒤 파일로 반환합니다. / Regenerates and returns a minutes document by minutesId and format."
        )
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "다운로드 성공 / Download successful"),
                        @ApiResponse(responseCode = "400", description = "잘못된 포맷 파라미터 / Invalid format parameter"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "다른 회사 문서 접근 / Forbidden company access"),
                        @ApiResponse(responseCode = "404", description = "회의록 또는 파일을 찾을 수 없음 / Minutes or file not found")
        })
        public ResponseEntity<Resource> downloadMinutesDocument(
                        @Parameter(description = "회의록 ID / Minutes ID", required = true) @PathVariable Long id,
                        @Parameter(description = "문서 포맷 / Document format", required = true) @RequestParam("format") MinutesDocumentFormat format,
                        Authentication authentication) {

                User user = getAuthenticatedUser(authentication);
                MinutesDocumentResultDto result = minutesDocumentService.putByMinutesId(user, id, format);
                FileDto fileDto = fileStorageService.getFile(result.getFileId());
                Resource content = fileStorageService.getFileContent(result.getFileId());

                ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                                .contentType(MediaType.parseMediaType(format.getMimeType()))
                                .header(HttpHeaders.CONTENT_DISPOSITION,
                                                "attachment; filename=\"minutes-%d.%s\"".formatted(id, format.getExtension()));
                if (fileDto.getSizeBytes() != null) {
                        builder.contentLength(fileDto.getSizeBytes());
                }
                return builder.body(content);
        }

        @GetMapping("/{id}/transcript-source")
        @PreAuthorize("isAuthenticated()")
        @Operation(
                        summary = "회의 전사 원본 다운로드 / Download transcript source",
                        description = "minutesId 기준으로 세션 STT 원본 전사를 TXT 파일로 조회하거나 생성한 뒤 반환합니다. / Returns the session STT source transcript as a TXT attachment by minutesId."
        )
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "다운로드 성공 / Download successful"),
                        @ApiResponse(responseCode = "400", description = "전사 원본 없음 / Empty transcript source"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "다른 회사 문서 접근 / Forbidden company access"),
                        @ApiResponse(responseCode = "404", description = "회의록, STT 결과 또는 파일을 찾을 수 없음 / Minutes, STT result, or file not found")
        })
        public ResponseEntity<Resource> downloadTranscriptSource(
                        @Parameter(description = "회의록 ID / Minutes ID", required = true) @PathVariable Long id,
                        Authentication authentication) {

                User user = getAuthenticatedUser(authentication);
                MinutesDocumentResultDto result = minutesDocumentService.getOrCreateTranscriptSourceByMinutesId(user, id);
                FileDto fileDto = fileStorageService.getFile(result.getFileId());
                Resource content = fileStorageService.getFileContent(result.getFileId());

                ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                                .contentType(MediaType.parseMediaType(MinutesDocumentFormat.TXT.getMimeType()))
                                .header(HttpHeaders.CONTENT_DISPOSITION,
                                                "attachment; filename=\"minutes-%d-transcript.txt\"".formatted(id));
                if (fileDto.getSizeBytes() != null) {
                        builder.contentLength(fileDto.getSizeBytes());
                }
                return builder.body(content);
        }

        @PostMapping("/{id}/documents/email")
        @PreAuthorize("isAuthenticated()")
        @Operation(
                        summary = "회의록 문서 이메일 발송 / Send minutes documents by email",
                        description = "minutesId 기준으로 PDF/DOCX/HWP 문서를 생성 또는 조회한 뒤 수신자 배열에 개별 메일로 발송합니다. / Sends PDF, DOCX, and HWP minutes documents to each recipient after get-or-create."
        )
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "발송 요청 처리 성공 / Email send request handled"),
                        @ApiResponse(responseCode = "400", description = "잘못된 요청 (수신자 검증 실패) / Invalid recipients"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "다른 회사 회의록 접근 / Forbidden company access"),
                        @ApiResponse(responseCode = "404", description = "회의록을 찾을 수 없음 / Minutes not found")
        })
        public ResponseEntity<RestResponse<MinutesDocumentEmailSendResponse>> sendMinutesDocumentsEmail(
                        @Parameter(description = "회의록 ID / Minutes ID", required = true) @PathVariable Long id,
                        @Valid @RequestBody MinutesDocumentEmailSendRequest request,
                        Authentication authentication) {

                User user = getAuthenticatedUser(authentication);
                MinutesDocumentEmailSendResultDto result = minutesDocumentEmailService.sendByMinutesId(
                                user,
                                id,
                                request.getRecipients()
                );
                return ResponseEntity.ok(RestResponse.success(MinutesDocumentEmailSendResponse.of(result)));
        }

        /**
         * Partially updates an existing meeting minutes.
         *
         * <p>
         * This method handles PATCH requests to update an existing meeting minutes.
         * Only fields provided in the request body are updated (partial update).
         * Null fields are ignored, preserving existing values.
         *
         * <p>
         * Key behaviors:
         * <ul>
         * <li><b>Custom Fields (customFields)</b>: If provided, completely replaces
         * existing custom fields (overwrite, not merge).</li>
         * <li><b>Schedules</b>: If provided, replaces all existing schedules with the
         * new list (replace-all strategy).</li>
         * <li><b>Null fields</b>: Ignored, existing values are preserved.</li>
         * </ul>
         *
         * <p>
         * HTTP request example:
         *
         * <pre>{@code
         * PATCH /api/v1/minutes/12
         * {
         *   "title": "업데이트된 회의 제목",
         *   "summary": "수정된 요약 내용",
         *   "participants": ["홍길동", "김철수"],
         *   "schedules": [
         *     {
         *       "name": "보고서 작성",
         *       "speaker": "김철수",
         *       "assignee": "이영희",
         *       "dueAt": "2023-12-31T18:00:00",
         *       "originText": "다음 주까지 보고서를 작성하겠습니다."
         *     }
         *   ],
         *   "customFields": {
         *     "하이": "추가 정보",
         *     "비고": "특이사항 없음"
         *   }
         * }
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
         *     "id": 12,
         *     "sessionId": 2,
         *     "createdById": 2,
         *     "title": "업데이트된 회의 제목",
         *     "summary": "수정된 요약 내용",
         *     ...
         *   }
         * }
         * }</pre>
         *
         * <p>
         * Error responses:
         * <ul>
         * <li>400 Bad Request: Validation error (e.g., field size exceeds limit,
         * invalid JSON format for customFields)</li>
         * <li>401 Unauthorized: Not authenticated</li>
         * <li>403 Forbidden: Only the creator can update the minutes</li>
         * <li>404 Not Found: Minutes not found</li>
         * </ul>
         *
         * @param id             Minutes ID (must not be null)
         * @param request        Minutes update request (must not be null)
         * @param authentication Authentication object containing user information (must
         *                       not be null)
         * @return Success response with updated minutes information (200 OK)
         */
        @PatchMapping("/{id}")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "회의록 수정 / Update meeting minutes", description = "기존 회의록을 수정합니다. 제공된 필드만 업데이트되며, null 필드는 무시됩니다. Custom Fields와 Schedules는 제공 시 전체 교체됩니다. / Updates existing meeting minutes. Only provided fields are updated, null fields are ignored. Custom Fields and Schedules are completely replaced if provided.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "수정 성공 / Update successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "수정 권한 없음 (작성자만 가능) / Update forbidden (only author)"),
                        @ApiResponse(responseCode = "404", description = "회의록을 찾을 수 없음 / Minutes not found")
        })
        public ResponseEntity<RestResponse<MinutesResponse>> updateMinutes(
                        @Parameter(description = "회의록 ID / Minutes ID", required = true) @PathVariable Long id,
                        @Valid @RequestBody MinutesUpdateRequest request,
                        Authentication authentication) {
                User user = getAuthenticatedUser(authentication);
                MinutesResultDto result = minutesService.updateMinutes(user, id, request.toDto(objectMapper));
                return ResponseEntity.ok(RestResponse.success(MinutesResponse.of(result)));
        }

        /**
         * Updates the logo of an existing meeting minutes.
         *
         * <p>
         * This method handles PUT requests to update the logo file for a meeting minutes.
         * The old logo is replaced with the new one (atomic put operation).
         * The logoPosition parameter is optional and only updates if provided.
         *
         * <p>
         * HTTP request example:
         *
         * <pre>{@code
         * PUT /api/v1/minutes/12/logo
         * Content-Type: multipart/form-data
         *
         * logoFile: [binary file data]
         * logPosition: top-left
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
         *     "id": 12,
         *     "sessionId": 2,
         *     "logoFileId": 456,
         *     "logPosition": "top-left",
         *     ...
         *   }
         * }
         * }</pre>
         *
         * <p>
         * Error responses:
         * <ul>
         * <li>400 Bad Request: No file provided or invalid file format</li>
         * <li>401 Unauthorized: Not authenticated</li>
         * <li>403 Forbidden: Only the creator can update the logo</li>
         * <li>404 Not Found: Minutes not found</li>
         * </ul>
         *
         * @param id             Minutes ID (must not be null)
         * @param logoFile       Logo image file to upload (must not be null)
         * @param authentication Authentication object containing user information (must not be null)
         * @return Success response with updated minutes information (200 OK)
         */
        @PutMapping(value = "/{id}/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        @PreAuthorize("isAuthenticated()")
        @Operation(
                        summary = "회의록 로고 업데이트 / Update meeting logo",
                        description = "회의록의 로고 파일과 위치를 업데이트합니다. 기존 로고는 삭제되고 새 로고로 대체됩니다. / Updates the meeting logo file and position. Existing logo is deleted and replaced with new one."
        )
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "업데이트 성공 / Update successful"),
                        @ApiResponse(responseCode = "400", description = "잘못된 요청 (파일 없음) / Bad request (no file)"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "403", description = "수정 권한 없음 / Update forbidden"),
                        @ApiResponse(responseCode = "404", description = "회의록을 찾을 수 없음 / Minutes not found")
        })
        public ResponseEntity<RestResponse<MinutesResponse>> updateMinutesLogo(
                        @Parameter(description = "회의록 ID / Minutes ID", required = true) @PathVariable Long id,
                        @RequestPart("logoFile") MultipartFile logoFile,
                        Authentication authentication) {

                User user = getAuthenticatedUser(authentication);
                MinutesResultDto result = minutesService.updateMinutesLogo(user, id, logoFile);
                return ResponseEntity.ok(RestResponse.success(MinutesResponse.of(result)));
        }

        /**
         * Deletes a meeting minutes.
         * 
         * <p>
         * This method handles DELETE requests to delete a minutes by its ID.
         * Only minutes belonging to the authenticated user's company can be deleted.
         * When a minutes is deleted, related MinutesSchedule entries are also removed.
         * Session, Template, and STT data are preserved.
         * 
         * <p>
         * Data preservation:
         * <ul>
         * <li><b>Session</b>: Preserved (FK relationship, no cascade delete)</li>
         * <li><b>Template</b>: Preserved (only templateName string reference, no entity
         * relationship)</li>
         * <li><b>STT Data</b>: Preserved (connected to Session, not directly to
         * Minutes)</li>
         * <li><b>MinutesSchedule</b>: Automatically deleted (orphanRemoval=true)</li>
         * </ul>
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * DELETE / api / v1 / minutes / 12
         * }</pre>
         * 
         * <p>
         * Success response: 204 No Content
         * 
         * <pre>{@code
         * {
         *   "errorCode": null,
         *   "errorMessage": null,
         *   "body": null
         * }
         * }</pre>
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>401 Unauthorized: Not authenticated or no active membership</li>
         * <li>403 Forbidden: Minutes belongs to a different company</li>
         * <li>404 Not Found: Minutes not found</li>
         * </ul>
         * 
         * @param id             Minutes ID (must not be null)
         * @param authentication Authentication object containing user information (must
         *                       not be null)
         * @return Success response (204 No Content)
         */
        @DeleteMapping("/{id}")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "회의록 삭제 / Delete meeting minutes", description = "회의록을 삭제합니다. 자신의 회사 소유 회의록만 삭제 가능합니다. 회의록 삭제 시 관련 일정(MinutesSchedule)도 함께 제거되며, Session, Template, STT 데이터는 유지됩니다. / Deletes a meeting minutes. Only minutes belonging to the authenticated user's company can be deleted. When a minutes is deleted, related MinutesSchedule entries are also removed. Session, Template, and STT data are preserved.")
        @ApiResponses({
                        @ApiResponse(responseCode = "204", description = "삭제 성공 / Deletion successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership"),
                        @ApiResponse(responseCode = "403", description = "다른 회사의 회의록에 접근 / Access to minutes belonging to different company"),
                        @ApiResponse(responseCode = "404", description = "회의록을 찾을 수 없음 / Minutes not found")
        })
        public ResponseEntity<RestResponse<Void>> deleteMinutes(
                        @Parameter(description = "회의록 ID / Minutes ID", example = "1") @PathVariable Long id,
                        Authentication authentication) {

                User user = getAuthenticatedUser(authentication);

                // Call service to delete minutes
                minutesService.delete(user, id);

                return ResponseEntity.status(HttpStatus.NO_CONTENT)
                                .body(RestResponse.success());
        }

        /**
         * Helper method to get User entity from Authentication.
         *
         * @param authentication Authentication object
         * @return User entity
         */
        private User getAuthenticatedUser(Authentication authentication) {
                Long userId = JwtAuthenticationUtils.getUserId(authentication);
                return userRepository.findById(userId)
                                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        }
}
