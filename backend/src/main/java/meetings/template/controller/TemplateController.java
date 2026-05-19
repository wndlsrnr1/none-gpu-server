package meetings.template.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import meetings.accounts.utils.JwtAuthenticationUtils;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.template.controller.model.TemplateCreateRequest;
import meetings.template.controller.model.TemplateResponse;
import meetings.template.controller.model.TemplateUpdateRequest;
import meetings.template.service.model.TemplateCreateRequestDto;
import meetings.template.service.model.TemplateDto;
import meetings.template.service.model.TemplateUpdateRequestDto;
import meetings.template.service.TemplateService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST API controller for meeting minutes template management endpoints.
 * 
 * <p>
 * This controller provides HTTP APIs for template operations such as template
 * creation.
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
 * All business logic is processed through the {@link TemplateService}
 * interface.
 */
@RestController
@RequestMapping("/api/v1/templates")
@RequiredArgsConstructor
@Tag(name = "template", description = "Template management API")
public class TemplateController {

        private final TemplateService templateService;
        private final ObjectMapper objectMapper;

        @org.springframework.web.bind.annotation.InitBinder
        public void initBinder(org.springframework.web.bind.WebDataBinder binder) {
                // Treat empty strings as null to support partial updates in multipart/form-data
                // where clients might send empty fields (e.g., name="") meaning "no change"
                binder.registerCustomEditor(String.class,
                                new org.springframework.beans.propertyeditors.StringTrimmerEditor(true));

                binder.registerCustomEditor(org.springframework.web.multipart.MultipartFile.class,
                                new java.beans.PropertyEditorSupport() {
                                        @Override
                                        public void setAsText(String text) {
                                                // Determine if we should treat this as null
                                                // If text is "null" (literal) or empty, treat as null value
                                                if (text == null || text.isBlank()) {
                                                        setValue(null);
                                                } else {
                                                        throw new IllegalArgumentException(
                                                                        "Cannot convert String to MultipartFile: "
                                                                                        + text);
                                                }
                                        }
                                });
        }

        /**
         * Creates a new meeting minutes template.
         * 
         * <p>
         * This method handles POST requests to create a new template.
         * The company information is automatically extracted from the authenticated
         * user's membership.
         * 
         * <p>
         * HTTP request example:
         * 
	 * <pre>{@code
	 * POST /api/v1/templates
	 * {
	 *   "name": "프로젝트 회의",
	 *   "departmentName": "개발팀",
	 *   "description": "양식에 대한 설명을 입력하세요",
	 *   "logPosition": "TOP_LEFT",
	 *   "ordersJson": "[\"회의 개요\", \"결정 사항\", \"다음 일정\"]",
	 *   "useMeetingOverview": true,
	 *   "useAuthor": true,
	 *   "useParticipants": true,
	 *   "useTitle": true,
	 *   "useSummary": true,
	 *   "useDecisions": true,
	 *   "useFutureSchedule": true,
	 *   "useMeetingDate": true,
	 *   "isDefault": false
	 * }
	 * }</pre>
         * 
         * <p>
         * Success response: 201 Created
         * 
         * <pre>{@code
         * {
         *   "errorCode": null,
         *   "errorMessage": null,
         *   "body": {
         *     "id": 1,
         *     "companyId": 1,
         *     "departmentId": 1,
         *     "departmentName": "개발팀",
         *     "name": "프로젝트 회의",
         *     "description": "양식에 대한 설명을 입력하세요",
         *     "logPosition": "TOP_LEFT",
         *     "useMeetingOverview": true,
         *     ...
         *   }
         * }
         * }</pre>
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>400 Bad Request: Validation error or business rule violation</li>
         * <li>401 Unauthorized: Not authenticated or no active membership</li>
         * <li>409 Conflict: Template name already exists in the scope</li>
         * </ul>
         * 
         * @param request        Template creation request (must not be null, must be
         *                       valid)
         * @param authentication Authentication object containing user information (must
         *                       not be null)
         * @return Success response with created template information (201 Created)
         */
        @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        @PreAuthorize("isAuthenticated()")
	@Operation(summary = "템플릿 생성 / Create template", description = "새로운 회의록 템플릿을 생성합니다. ordersJson은 JSON 배열 형식을 권장합니다. useMeetingOverview와 useMeetingContent는 독립 필드로 각각 전달됩니다. 회사 정보는 인증된 사용자의 멤버십에서 자동으로 추출됩니다. / Creates a new meeting minutes template. ordersJson should be in JSON array format. useMeetingOverview and useMeetingContent are independent fields and are passed separately. Company information is automatically extracted from the authenticated user's membership.")
        @ApiResponses({
                        @ApiResponse(responseCode = "201", description = "생성 성공 / Creation successful"),
                        @ApiResponse(responseCode = "400", description = "검증 오류 또는 비즈니스 규칙 위반 / Validation error or business rule violation"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership"),
                        @ApiResponse(responseCode = "409", description = "템플릿 이름 중복 / Template name already exists in the scope")
        })
        public ResponseEntity<RestResponse<TemplateResponse>> createTemplate(
                        @Valid @ModelAttribute TemplateCreateRequest request,
                        Authentication authentication) {

                // Extract user ID from authentication
                Long userId = JwtAuthenticationUtils.getUserId(authentication);

                // Parse JSON fields and convert Controller DTO to Service DTO
                TemplateCreateRequestDto requestDto = request.toDto(objectMapper);

                // Create template with logo file (if provided)
                TemplateDto templateDto = templateService.createWithLogoFile(userId,
                                requestDto, request.getLogoFile());

                // Convert Service DTO to Controller DTO
                TemplateResponse response = TemplateResponse.of(templateDto);

                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(RestResponse.success(response));
        }

        /**
         * Retrieves a meeting minutes template by ID.
         * 
         * <p>
         * This method handles GET requests to retrieve a template by its ID.
         * Only templates belonging to the authenticated user's company can be
         * retrieved.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * GET / api / v1 / templates / 1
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
         *     "id": 1,
         *     "companyId": 1,
         *     "departmentId": 1,
         *     "departmentName": "개발팀",
         *     "name": "프로젝트 회의",
         *     "description": "양식에 대한 설명을 입력하세요",
         *     "logPosition": "TOP_LEFT",
         *     "useMeetingOverview": true,
         *     ...
         *   }
         * }
         * }</pre>
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>401 Unauthorized: Not authenticated or no active membership</li>
         * <li>403 Forbidden: Template belongs to a different company</li>
         * <li>404 Not Found: Template not found</li>
         * </ul>
         * 
         * @param id             Template ID (must not be null)
         * @param authentication Authentication object containing user information (must
         *                       not be null)
         * @return Success response with template information (200 OK)
         */
        @GetMapping("/{id}")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "템플릿 조회 / Get template", description = "템플릿 ID로 회의록 템플릿을 조회합니다. 자신의 회사 소유 템플릿만 조회 가능합니다. / Retrieves a meeting minutes template by ID. Only templates belonging to the authenticated user's company can be retrieved.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership"),
                        @ApiResponse(responseCode = "403", description = "다른 회사의 템플릿에 접근 / Access to template belonging to different company"),
                        @ApiResponse(responseCode = "404", description = "템플릿을 찾을 수 없음 / Template not found")
        })
        public ResponseEntity<RestResponse<TemplateResponse>> getTemplate(
                        @Parameter(description = "템플릿 ID / Template ID", example = "1") @PathVariable Long id,
                        Authentication authentication) {

                // Extract user ID from authentication
                Long userId = JwtAuthenticationUtils.getUserId(authentication);

                // Call service to retrieve template
                TemplateDto templateDto = templateService.retrieve(userId, id);

                // Convert Service DTO to Controller DTO
                TemplateResponse response = TemplateResponse.of(templateDto);

                return ResponseEntity.ok(RestResponse.success(response));
        }

        /**
         * Partially updates an existing meeting minutes template.
         * 
         * <p>
         * This method handles PATCH requests to update an existing template.
         * Only fields provided in the request body are updated (partial update).
         * Null fields are ignored, preserving existing values.
         * The company information is automatically extracted from the authenticated
         * user's membership.
         * 
         * <p>
         * HTTP request example:
         * 
	 * <pre>{@code
	 * PATCH /api/v1/templates/1
	 * {
	 *   "name": "업데이트된 프로젝트 회의",
	 *   "ordersJson": "[\"업데이트된 의제 1\", \"업데이트된 의제 2\"]",
	 *   "useMeetingOverview": false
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
         *     "id": 1,
         *     "companyId": 1,
         *     "departmentId": 1,
         *     "departmentName": "개발팀",
         *     "name": "업데이트된 프로젝트 회의",
         *     ...
         *   }
         * }
         * }</pre>
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>400 Bad Request: Validation error or business rule violation</li>
         * <li>401 Unauthorized: Not authenticated or no active membership</li>
         * <li>403 Forbidden: Template belongs to a different company</li>
         * <li>404 Not Found: Template not found</li>
         * <li>409 Conflict: Template name already exists in the scope</li>
         * </ul>
         * 
         * @param id             Template ID (must not be null)
         * @param request        Template update request (must not be null)
         * @param authentication Authentication object containing user information (must
         *                       not be null)
         * @return Success response with updated template information (200 OK)
         */
        @PatchMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        @PreAuthorize("isAuthenticated()")
	@Operation(summary = "템플릿 부분 수정 / Partially update template", description = "기존 회의록 템플릿을 부분적으로 수정합니다. 제공된 필드만 업데이트되며, null 필드는 무시됩니다. ordersJson의 경우 빈 값(null, \"\", \"[]\") 전송 시 기존 값이 유지되고, 비어 있지 않은 배열 전송 시 전체 교체됩니다. useMeetingOverview와 useMeetingContent는 독립 필드로 각각 수정할 수 있습니다. / Partially updates an existing meeting minutes template. Only provided fields are updated, null fields are ignored. For ordersJson, sending an empty value (null, \"\", \"[]\") preserves existing values, while a non-empty array replaces all values. useMeetingOverview and useMeetingContent are independent fields and can be updated separately.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "수정 성공 / Update successful"),
                        @ApiResponse(responseCode = "400", description = "검증 오류 또는 비즈니스 규칙 위반 / Validation error or business rule violation"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership"),
                        @ApiResponse(responseCode = "403", description = "다른 회사의 템플릿에 접근 / Access to template belonging to different company"),
                        @ApiResponse(responseCode = "404", description = "템플릿을 찾을 수 없음 / Template not found"),
                        @ApiResponse(responseCode = "409", description = "템플릿 이름 중복 / Template name already exists in the scope")
        })
        public ResponseEntity<RestResponse<TemplateResponse>> patchTemplate(
                        @Parameter(description = "템플릿 ID / Template ID", example = "1") @PathVariable Long id,
                        @Valid @ModelAttribute TemplateUpdateRequest request,
                        Authentication authentication) {

                // Extract user ID from authentication
                Long userId = JwtAuthenticationUtils.getUserId(authentication);

                // Parse JSON fields and convert Controller DTO to Service DTO
                TemplateUpdateRequestDto requestDto = request.toDto(objectMapper);

                // Update template with logo file (if provided)
                TemplateDto templateDto = templateService.update(userId,
                                id, requestDto, request.getLogoFile());

                // Convert Service DTO to Controller DTO
                TemplateResponse response = TemplateResponse.of(templateDto);

                return ResponseEntity.ok(RestResponse.success(response));
        }

        /**
         * Deletes a meeting minutes template.
         * 
         * <p>
         * This method handles DELETE requests to delete a template by its ID.
         * Only templates belonging to the authenticated user's company can be deleted.
         * When a template is deleted, any DefaultTemplate entries referencing it are
         * also removed.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * DELETE / api / v1 / templates / 1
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
         * <li>403 Forbidden: Template belongs to a different company</li>
         * <li>404 Not Found: Template not found</li>
         * </ul>
         * 
         * @param id             Template ID (must not be null)
         * @param authentication Authentication object containing user information (must
         *                       not be null)
         * @return Success response (204 No Content)
         */
        @DeleteMapping("/{id}")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "템플릿 삭제 / Delete template", description = "회의록 템플릿을 삭제합니다. 자신의 회사 소유 템플릿만 삭제 가능합니다. 템플릿 삭제 시 해당 템플릿을 참조하는 기본 템플릿 설정도 함께 제거됩니다. / Deletes a meeting minutes template. Only templates belonging to the authenticated user's company can be deleted. When a template is deleted, any DefaultTemplate entries referencing it are also removed.")
        @ApiResponses({
                        @ApiResponse(responseCode = "204", description = "삭제 성공 / Deletion successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership"),
                        @ApiResponse(responseCode = "403", description = "다른 회사의 템플릿에 접근 / Access to template belonging to different company"),
                        @ApiResponse(responseCode = "404", description = "템플릿을 찾을 수 없음 / Template not found")
        })
        public ResponseEntity<RestResponse<Void>> deleteTemplate(
                        @Parameter(description = "템플릿 ID / Template ID", example = "1") @PathVariable Long id,
                        Authentication authentication) {

                // Extract user ID from authentication
                Long userId = JwtAuthenticationUtils.getUserId(authentication);

                // Call service to delete template
                templateService.delete(userId, id);

                return ResponseEntity.status(HttpStatus.NO_CONTENT)
                                .body(RestResponse.success());
        }

        /**
         * Lists meeting minutes templates with filters and pagination.
         * 
         * <p>
         * This method handles GET requests to retrieve a paginated list of templates.
         * Only templates belonging to the authenticated user's company are returned.
         * Supports filtering by keyword (name/description search) and department name.
         * 
         * <p>
         * HTTP request example:
         * 
         * <pre>{@code
         * GET /api/v1/templates?keyword=프로젝트&departmentName=개발팀&page=0&size=20&sort=createdAt&direction=desc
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
         *     "count": 50,
         *     "next": "http://example.com/api/v1/templates?page=1&size=20",
         *     "previous": null,
         *     "results": [
         *       {
         *         "id": 1,
         *         "companyId": 1,
         *         "departmentId": 1,
         *         "departmentName": "개발팀",
         *         "name": "프로젝트 회의",
         *         ...
         *       }
         *     ]
         *   }
         * }
         * }</pre>
         * 
         * <p>
         * Error responses:
         * <ul>
         * <li>400 Bad Request: Invalid sort field</li>
         * <li>401 Unauthorized: Not authenticated or no active membership</li>
         * </ul>
         * 
         * @param keyword        Search keyword for name or description (optional, null
         *                       or blank to ignore)
         * @param departmentName Department name filter (optional, null or blank to
         *                       ignore)
         * @param pageable       Pageable object for pagination and sorting (must not be
         *                       null)
         * @param authentication Authentication object containing user information (must
         *                       not be null)
         * @return Success response with paginated template list (200 OK)
         */
        @GetMapping
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "템플릿 목록 조회 / List templates", description = "회의록 템플릿 목록을 조회합니다. 자신의 회사 소유 템플릿만 조회 가능합니다. 키워드 검색 및 부서 필터링을 지원합니다. / Retrieves a paginated list of meeting minutes templates. Only templates belonging to the authenticated user's company can be retrieved. Supports keyword search and department filtering.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @ApiResponse(responseCode = "400", description = "잘못된 정렬 필드 / Invalid sort field"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 또는 활성 멤버십 없음 / Authentication failed or no active membership")
        })
        public ResponseEntity<RestResponse<PageResponse<TemplateResponse>>> listTemplates(
                        @Parameter(description = "검색 키워드 (이름 또는 설명에서 검색) / Search keyword (searches in name or description)", example = "프로젝트") @RequestParam(required = false) String keyword,
                        @Parameter(description = "부서 이름 필터 / Department name filter", example = "개발팀") @RequestParam(required = false) String departmentName,
                        @Parameter(description = "카테고리 ID 필터 / Category ID filter", example = "1") @RequestParam(required = false) Long categoryId,
                        @Parameter(description = "페이지네이션 및 정렬 파라미터 (page, size, sort, direction) / Pagination and sorting parameters") Pageable pageable,
                        Authentication authentication) {

                // Extract user ID from authentication
                Long userId = JwtAuthenticationUtils.getUserId(authentication);

                // Call service to get paginated template list
                Page<TemplateDto> templatePage = templateService.list(
                                userId, keyword, departmentName, categoryId, pageable);

                // Convert TemplateDto to TemplateResponse
                List<TemplateResponse> results = templatePage.getContent().stream()
                                .map(TemplateResponse::of)
                                .collect(Collectors.toList());

                // Convert to PageResponse (Django-style)
                PageResponse<TemplateResponse> pageResponse = PageResponse.of(templatePage, results);

                return ResponseEntity.ok(RestResponse.success(pageResponse));
        }
}
