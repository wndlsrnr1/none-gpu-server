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
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ResourceNotFoundException;
import meetings.minutes.controller.model.CalendarCreateRequest;
import meetings.minutes.controller.model.CalendarListResponse;
import meetings.minutes.controller.model.CalendarResponse;
import meetings.minutes.controller.model.CalendarUpdateRequest;
import meetings.minutes.service.CalendarService;
import meetings.minutes.service.model.CalendarDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST Controller for managing Calendar (MinutesSchedule).
 * 
 * <p>
 * Provides endpoints for listing, retrieving, updating, and deleting calendars.
 * All operations are restricted to schedules belonging to the authenticated
 * user's company.
 */
@RestController
@RequestMapping("/api/v1/calendars")
@RequiredArgsConstructor
@Tag(name = "calendars", description = "Calendar Management API")
public class CalendarController {

        private final CalendarService calendarService;
        private final UserRepository userRepository;

        /**
         * Creates a new calendar (schedule).
         * 
         * <p>
         * This method handles POST requests to create a new schedule.
         * The schedule can be linked to a minutes document (when minutesId is
         * provided) or created independently (when minutesId is null).
         * 
         * <p>
         * Business rules:
         * <ul>
         * <li>User must have an active membership in a company</li>
         * <li>If minutesId is provided, the minutes must belong to the user's
         * company</li>
         * <li>If departmentId is provided, the department must belong to the user's
         * company</li>
         * <li>For independent schedules (minutesId is null), company ownership is
         * validated using the user's active membership</li>
         * </ul>
         * 
         * @param request        Create request containing schedule information
         * @param authentication Authentication object
         * @return Success response with created calendar information
         */
        @PostMapping
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "일정 생성 / Create calendar", description = "새로운 일정을 생성합니다. 회의록과 연결된 일정(minutesId 제공) 또는 독립적인 일정(minutesId null)을 생성할 수 있습니다. 부서 ID는 선택적입니다. / Creates a new schedule. Can create a schedule linked to a minutes document (when minutesId is provided) or an independent schedule (when minutesId is null). Department ID is optional.")
        @ApiResponses({
                        @ApiResponse(responseCode = "201", description = "생성 성공 / Creation successful"),
                        @ApiResponse(responseCode = "400", description = "잘못된 요청 (validation 실패, 다른 회사의 minutes/department ID) / Invalid request (validation failed, minutes/department ID from different company)"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "404", description = "회의록을 찾을 수 없음 (minutesId 제공 시) / Minutes not found (when minutesId is provided)")
        })
        public ResponseEntity<RestResponse<CalendarResponse>> createCalendar(
                        @Valid @RequestBody CalendarCreateRequest request,
                        Authentication authentication) {

                User user = getAuthenticatedUser(authentication);
                CalendarDto result = calendarService.createCalendar(user, request.toDto());
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(RestResponse.success(CalendarResponse.of(result)));
        }

        /**
         * * Retrieves a paginated list of calendars with filters.
         * 
         * <p>
         * This method handles GET requests to retrieve a paginated list of calendars
         * belonging to the authenticated user's company.
         * Supports filtering by year, month, day (based on {@code dueAt} field),
         * and department.
         * 
         * @param year           Filter year for {@code dueAt} field (optional)
         * @param month          Filter month for {@code dueAt} field (optional,
         *                       requires year)
         * @param day            Filter day for {@code dueAt} field (optional, requires
         *                       year and month)
         * @param departmentId   Filter department ID (optional)
         * @param pageable       Pageable object for pagination and sorting
         * @param authentication Authentication object
         * @return Success response with paginated calendars list
         */
        @GetMapping
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "일정 목록 조회 / List calendars", description = "필터링을 지원하는 페이지네이션된 일정 목록을 조회합니다. 사용자 회사의 일정만 조회됩니다. 연도/월/일 필터는 마감 일시(dueAt) 필드를 기준으로 적용됩니다. / Retrieves a paginated list of calendars with support for filtering. Only calendars belonging to the user's company are returned. Year/month/day filters are applied to the dueAt field.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed")
        })
        public ResponseEntity<RestResponse<PageResponse<CalendarListResponse>>> listCalendars(
                        @Parameter(description = "필터 연도 (마감 일시 기준) / Filter year (based on dueAt field)", example = "2024") @RequestParam(required = false) Integer year,
                        @Parameter(description = "필터 월 (마감 일시 기준) / Filter month (based on dueAt field)", example = "3") @RequestParam(required = false) Integer month,
                        @Parameter(description = "필터 일 (마감 일시 기준) / Filter day (based on dueAt field)", example = "25") @RequestParam(required = false) Integer day,
                        @Parameter(description = "부서 ID / Department ID", example = "1") @RequestParam(required = false) Long departmentId,
                        @Parameter(description = "페이지네이션 및 정렬 파라미터 / Pagination and sorting parameters") Pageable pageable,
                        Authentication authentication) {

                User user = getAuthenticatedUser(authentication);

                Page<CalendarDto> calendarPage = calendarService.listCalendars(
                                user, year, month, day, departmentId, pageable);

                List<CalendarListResponse> results = calendarPage.getContent().stream()
                                .map(CalendarListResponse::of)
                                .collect(Collectors.toList());

                PageResponse<CalendarListResponse> pageResponse = PageResponse.of(calendarPage, results);

                return ResponseEntity.ok(RestResponse.success(pageResponse));
        }

        /**
         * Retrieves a calendar by ID.
         * 
         * @param id             Calendar ID
         * @param authentication Authentication object
         * @return Calendar response
         */
        @GetMapping("/{id}")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "일정 조회 / Get calendar", description = "ID로 일정을 조회합니다. 사용자 회사의 일정만 조회 가능합니다. / Retrieves a calendar by ID. Only calendars belonging to the user's company can be retrieved.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "조회 성공 / Retrieval successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "404", description = "일정을 찾을 수 없음 / Calendar not found")
        })
        public ResponseEntity<RestResponse<CalendarResponse>> getCalendar(
                        @Parameter(description = "일정 ID / Calendar ID", required = true) @PathVariable Long id,
                        Authentication authentication) {

                User user = getAuthenticatedUser(authentication);
                CalendarDto result = calendarService.getCalendar(user, id);
                return ResponseEntity.ok(RestResponse.success(CalendarResponse.of(result)));
        }

        /**
         * Updates a calendar.
         * 
         * <p>
         * This method handles PATCH requests to update an existing calendar.
         * Only fields provided in the request body are updated (partial update).
         * Null or empty fields are ignored, preserving existing values.
         * 
         * @param id             Calendar ID
         * @param request        Update request
         * @param authentication Authentication object
         * @return Success response with updated calendar information
         */
        @PatchMapping("/{id}")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "일정 수정 / Update calendar", description = "기존 일정을 수정합니다. 제공된 필드만 업데이트되며, null 또는 빈 값 필드는 무시됩니다. 사용자 회사의 일정만 수정 가능합니다. / Updates existing calendar. Only provided fields are updated, null or empty fields are ignored. Only calendars belonging to the user's company can be updated.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "수정 성공 / Update successful"),
                        @ApiResponse(responseCode = "400", description = "잘못된 요청 / Invalid request"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "404", description = "일정을 찾을 수 없음 / Calendar not found")
        })
        public ResponseEntity<RestResponse<CalendarResponse>> updateCalendar(
                        @Parameter(description = "일정 ID / Calendar ID", required = true) @PathVariable Long id,
                        @Valid @RequestBody CalendarUpdateRequest request,
                        Authentication authentication) {

                User user = getAuthenticatedUser(authentication);
                CalendarDto result = calendarService.updateCalendar(user, id, request.toDto());
                return ResponseEntity.ok(RestResponse.success(CalendarResponse.of(result)));
        }

        /**
         * Deletes a calendar.
         * 
         * <p>
         * This method handles DELETE requests to remove an existing calendar.
         * Only calendars belonging to the authenticated user's company can be deleted.
         * 
         * @param id             Calendar ID
         * @param authentication Authentication object
         * @return Success response with no content
         */
        @DeleteMapping("/{id}")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "일정 삭제 / Delete calendar", description = "일정을 삭제합니다. 사용자 회사의 일정만 삭제 가능합니다. / Deletes a calendar. Only calendars belonging to the user's company can be deleted.")
        @ApiResponses({
                        @ApiResponse(responseCode = "204", description = "삭제 성공 / Deletion successful"),
                        @ApiResponse(responseCode = "401", description = "인증 실패 / Authentication failed"),
                        @ApiResponse(responseCode = "404", description = "일정을 찾을 수 없음 / Calendar not found")
        })
        public ResponseEntity<Void> deleteCalendar(
                        @Parameter(description = "일정 ID / Calendar ID", required = true) @PathVariable Long id,
                        Authentication authentication) {

                User user = getAuthenticatedUser(authentication);
                calendarService.deleteCalendar(user, id);
                return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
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
