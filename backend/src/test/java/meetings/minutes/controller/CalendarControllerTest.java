package meetings.minutes.controller;

import io.jsonwebtoken.Claims;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.UserRepository;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ResourceNotFoundException;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.minutes.controller.model.CalendarCreateRequest;
import meetings.minutes.controller.model.CalendarListResponse;
import meetings.minutes.controller.model.CalendarResponse;
import meetings.minutes.controller.model.CalendarUpdateRequest;
import meetings.minutes.service.CalendarService;
import meetings.minutes.service.model.CalendarDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Test class for CalendarController.
 * 
 * <p>
 * This test class contains unit tests for the calendar controller endpoints.
 * It tests the controller's behavior by directly calling controller methods
 * with mocked dependencies.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mockito to mock CalendarService and UserRepository</li>
 * <li>Directly tests controller's calendar management methods</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates HTTP response status and body</li>
 * <li>Validates service interactions</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class CalendarControllerTest {

        @Mock
        private CalendarService calendarService;

        @Mock
        private UserRepository userRepository;

        @InjectMocks
        private CalendarController calendarController;

        private Long userId;
        private Long calendarId;
        private User user;
        private Authentication authentication;
        private CalendarDto calendarDto;

        @BeforeEach
        void setUp() {
                userId = 1L;
                calendarId = 10L;

                user = User.builder()
                                .email("test@example.com")
                                .username("Test User")
                                .password("encodedPassword")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                user.setId(userId);

                Claims claims = mock(Claims.class);
                lenient().when(claims.get("user_id", Long.class)).thenReturn(userId);

                authentication = mock(Authentication.class);
                lenient().when(authentication.getDetails()).thenReturn(claims);

                calendarDto = CalendarDto.builder()
                                .id(calendarId)
                                .minutesId(5L)
                                .minutesTitle("Weekly Meeting")
                                .name("Review Q3 Report")
                                .assignee("John Doe")
                                .speaker("Jane Smith")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .originText("Please review Q3 report by next week")
                                .utteredAt(LocalDateTime.of(2024, 3, 20, 10, 15))
                                .createdAt(LocalDateTime.of(2024, 3, 20, 11, 30))
                                .build();
        }

        /**
         * Tests successful retrieval of calendar list.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists and calendars exist</li>
         * <li><strong>When</strong>: List calendars endpoint is called</li>
         * <li><strong>Then</strong>: Service is called with correct parameters,
         * returns 200 OK with paginated calendar list</li>
         * </ol>
         */
        @Test
        void testListCalendars_Success() {
                // Given: User exists and calendars exist
                Pageable pageable = PageRequest.of(0, 20);
                Page<CalendarDto> calendarPage = new PageImpl<>(List.of(calendarDto), pageable, 1);

                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                when(calendarService.listCalendars(
                                eq(user), isNull(), isNull(), isNull(), isNull(), eq(pageable)))
                                .thenReturn(calendarPage);

                // Setup request context for URL generation
                MockHttpServletRequest request = new MockHttpServletRequest();
                request.setRequestURI("/api/v1/calendars");
                request.setMethod("GET");
                RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

                // When: List calendars
                ResponseEntity<RestResponse<PageResponse<CalendarListResponse>>> response = calendarController
                                .listCalendars(
                                                null, null, null, null, pageable, authentication);

                // Then: Verify response and service call
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getCount()).isEqualTo(1);
                assertThat(response.getBody().getBody().getResults()).hasSize(1);
                assertThat(response.getBody().getBody().getResults().get(0).getId()).isEqualTo(calendarId);
                assertThat(response.getBody().getBody().getResults().get(0).getName()).isEqualTo("Review Q3 Report");

                verify(calendarService, times(1)).listCalendars(
                                eq(user), isNull(), isNull(), isNull(), isNull(), eq(pageable));
        }

        /**
         * Tests successful retrieval of calendar list with filters.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists and filters are provided</li>
         * <li><strong>When</strong>: List calendars endpoint is called with
         * filters</li>
         * <li><strong>Then</strong>: Service is called with correct filter
         * parameters</li>
         * </ol>
         */
        @Test
        void testListCalendars_WithFilters() {
                // Given: User exists and filters are provided
                Integer year = 2024;
                Integer month = 3;
                Integer day = 25;
                Long departmentId = 1L;
                Pageable pageable = PageRequest.of(0, 20);
                Page<CalendarDto> calendarPage = new PageImpl<>(List.of(calendarDto), pageable, 1);

                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                when(calendarService.listCalendars(
                                eq(user), eq(year), eq(month), eq(day), eq(departmentId), eq(pageable)))
                                .thenReturn(calendarPage);

                // Setup request context for URL generation
                MockHttpServletRequest request = new MockHttpServletRequest();
                request.setRequestURI("/api/v1/calendars");
                request.setMethod("GET");
                RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

                // When: List calendars with filters
                ResponseEntity<RestResponse<PageResponse<CalendarListResponse>>> response = calendarController
                                .listCalendars(
                                                year, month, day, departmentId, pageable, authentication);

                // Then: Verify response
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                verify(calendarService, times(1)).listCalendars(
                                eq(user), eq(year), eq(month), eq(day), eq(departmentId), eq(pageable));
        }

        /**
         * Tests pagination with next and previous URLs.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: Multiple pages of calendars exist</li>
         * <li><strong>When</strong>: List calendars endpoint is called for a middle
         * page</li>
         * <li><strong>Then</strong>: Verify that next and previous URLs are generated
         * correctly</li>
         * </ol>
         */
        @Test
        void testListCalendars_Pagination() {
                // Given: Multiple pages exist (page 1 of 3)
                Pageable pageable = PageRequest.of(1, 20);
                Page<CalendarDto> calendarPage = new PageImpl<>(List.of(calendarDto), pageable, 50);

                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                when(calendarService.listCalendars(
                                eq(user), isNull(), isNull(), isNull(), isNull(), eq(pageable)))
                                .thenReturn(calendarPage);

                // Setup request context for URL generation
                MockHttpServletRequest request = new MockHttpServletRequest();
                request.setRequestURI("/api/v1/calendars");
                request.setMethod("GET");
                request.setParameter("page", "1");
                request.setParameter("size", "20");
                RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

                // When: List calendars (page 1)
                ResponseEntity<RestResponse<PageResponse<CalendarListResponse>>> response = calendarController
                                .listCalendars(
                                                null, null, null, null, pageable, authentication);

                // Then: Verify pagination
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getCount()).isEqualTo(50);
                assertThat(response.getBody().getBody().getNext()).isNotNull(); // Next page exists
                assertThat(response.getBody().getBody().getPrevious()).isNotNull(); // Previous page exists
                verify(calendarService, times(1)).listCalendars(
                                eq(user), isNull(), isNull(), isNull(), isNull(), eq(pageable));
        }

        /**
         * Tests successful creation of calendar with minutesId.
         * 
         * <p>
         *
         * 
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists and valid request with minutesId</li>
         * <li><strong>When</strong>: Create calendar endpoint is called</li>
         * <li><strong>Then</strong>: Service is called with correct parameters,
         * returns 201 Created with calendar information</li>
         * </ol>
         */

        @Test
        void testCreateCalendar_Success_WithMinutesId() {
                // Given: User exists and valid request with minutesId
                CalendarCreateRequest request = CalendarCreateRequest.builder()
                                .minutesId(5L)
                                .departmentId(1L)
                                .name("Review Q3 Report")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .assignee("John Doe")
                                .speaker("Jane Smith")
                                .originText("Please review Q3 report by next week")
                                .build();

                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                when(calendarService.createCalendar(eq(user), any())).thenReturn(calendarDto);

                // When: Create calendar
                ResponseEntity<RestResponse<CalendarResponse>> response = calendarController
                                .createCalendar(request, authentication);

                // Then: Verify response and service call
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getId()).isEqualTo(calendarId);
                assertThat(response.getBody().getBody().getName()).isEqualTo("Review Q3 Report");

                verify(calendarService, times(1)).createCalendar(eq(user), any());
        }

        /**
         * Tests successful creation of independent calendar (minutesId is null).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists and valid request without minutesId
         * (independent schedule)</li>
         * <li><strong>When</strong>: Create calendar endpoint is called</li>
         * <li><strong>Then</strong>: Service is called with correct parameters,
         * returns 201 Created with calendar information</li>
         * </ol>
         */
        @Test
        void testCreateCalendar_Success_IndependentSchedule() {
                // Given: User exists and valid request without minutesId (independent schedule)
                CalendarCreateRequest request = CalendarCreateRequest.builder()
                                .name("Manual Schedule")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .assignee("John Doe")
                                .build();

                CalendarDto independentDto = CalendarDto.builder()
                                .id(calendarId)
                                .minutesId(null)
                                .minutesTitle(null)
                                .name("Manual Schedule")
                                .assignee("John Doe")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .build();

                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                when(calendarService.createCalendar(eq(user), any())).thenReturn(independentDto);

                // When: Create independent calendar
                ResponseEntity<RestResponse<CalendarResponse>> response = calendarController
                                .createCalendar(request, authentication);

                // Then: Verify response and service call
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getId()).isEqualTo(calendarId);
                assertThat(response.getBody().getBody().getName()).isEqualTo("Manual Schedule");
                assertThat(response.getBody().getBody().getMinutesId()).isNull();

                verify(calendarService, times(1)).createCalendar(eq(user), any());
        }

        /**
         * Tests successful creation of independent calendar with departmentId.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists and valid request without minutesId
         * but with departmentId</li>
         * <li><strong>When</strong>: Create calendar endpoint is called</li>
         * <li><strong>Then</strong>: Service is called with correct parameters,
         * returns 201 Created with calendar information</li>
         * </ol>
         */
        @Test
        void testCreateCalendar_Success_IndependentSchedule_WithDepartmentId() {
                // Given: User exists and valid request without minutesId but with departmentId
                CalendarCreateRequest request = CalendarCreateRequest.builder()
                                .departmentId(1L)
                                .name("Department Schedule")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .assignee("John Doe")
                                .build();

                CalendarDto independentDto = CalendarDto.builder()
                                .id(calendarId)
                                .minutesId(null)
                                .minutesTitle(null)
                                .name("Department Schedule")
                                .assignee("John Doe")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .build();

                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                when(calendarService.createCalendar(eq(user), any())).thenReturn(independentDto);

                // When: Create independent calendar with department
                ResponseEntity<RestResponse<CalendarResponse>> response = calendarController
                                .createCalendar(request, authentication);

                // Then: Verify response and service call
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getId()).isEqualTo(calendarId);
                assertThat(response.getBody().getBody().getName()).isEqualTo("Department Schedule");
                assertThat(response.getBody().getBody().getMinutesId()).isNull();

                verify(calendarService, times(1)).createCalendar(eq(user), any());
        }

        /**
         * Tests creation failure when validation fails (required fields missing).
         * 
         * <p>
         * Note: Spring's @Valid validation is not automatically triggered in unit
         * tests.
         * This test verifies that the controller structure is correct, but actual
         * validation
         * should be tested in integration tests with MockMvc.
         * 
         * <p>
         * This test is kept for documentation purposes but does not perform actual
         * validation.
         */
        @Test
        void testCreateCalendar_ValidationFailure() {
                // Given: Invalid request (missing required fields)
                CalendarCreateRequest request = CalendarCreateRequest.builder()
                                .name(null) // Required field missing
                                .dueAt(null) // Required field missing
                                .build();

                // Note: @Valid validation requires integration test with MockMvc
                // This unit test only verifies the request structure is valid Java code
                assertThat(request).isNotNull();
                assertThat(request.getName()).isNull();
                assertThat(request.getDueAt()).isNull();
        }

        /**
         * Tests creation failure when minutes not found or not owned by company.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists and request with non-existent or
         * unauthorized minutesId</li>
         * <li><strong>When</strong>: Create calendar endpoint is called</li>
         * <li><strong>Then</strong>: Service throws ResourceNotFoundException, returns
         * 404 Not Found</li>
         * </ol>
         */
        @Test
        void testCreateCalendar_MinutesNotFound() {
                // Given: User exists and request with non-existent minutesId
                CalendarCreateRequest request = CalendarCreateRequest.builder()
                                .minutesId(999L)
                                .name("Review Q3 Report")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .build();

                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                when(calendarService.createCalendar(eq(user), any()))
                                .thenThrow(new ResourceNotFoundException("Minutes", 999L));

                // When & Then: Should throw ResourceNotFoundException
                assertThrows(ResourceNotFoundException.class, () -> {
                        calendarController.createCalendar(request, authentication);
                });

                verify(calendarService, times(1)).createCalendar(eq(user), any());
        }

        /**
         * 
         * 
         * *
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists and calendar exists</li>
         * <li><strong>When</strong>: Get calendar endpoint is called</li>
         * <li><strong>Then</strong>: Service is called with correct parameters,
         * returns 200 OK with calendar information</li>
         * </ol>
         */
        @Test
        void testGetCalendar_Success() {
                // Given: User exists and calendar exists
                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                when(calendarService.getCalendar(user, calendarId)).thenReturn(calendarDto);

                // When: Get calendar
                ResponseEntity<RestResponse<CalendarResponse>> response = calendarController.getCalendar(
                                calendarId, authentication);

                // Then: Verify response and service call
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getId()).isEqualTo(calendarId);
                assertThat(response.getBody().getBody().getName()).isEqualTo("Review Q3 Report");
                assertThat(response.getBody().getBody().getDueAt()).isEqualTo(LocalDateTime.of(2024, 3, 25, 18, 0));

                verify(calendarService, times(1)).getCalendar(user, calendarId);
        }

        /**
         * Tests calendar retrieval when calendar not found.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists but calendar does not exist</li>
         * <li><strong>When</strong>: Get calendar endpoint is called with non-existent
         * ID</li>
         * <li><strong>Then</strong>: Service throws ResourceNotFoundException</li>
         * </ol>
         */
        @Test
        void testGetCalendar_NotFound() {
                // Given: User exists but calendar does not exist
                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                when(calendarService.getCalendar(user, calendarId))
                                .thenThrow(new ResourceNotFoundException("Calendar", calendarId));

                // When & Then: Verify exception is thrown
                ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                                () -> calendarController.getCalendar(calendarId, authentication));

                assertThat(exception.getMessage()).contains("Calendar");
                assertThat(exception.getMessage()).contains(calendarId.toString());
                verify(calendarService, times(1)).getCalendar(user, calendarId);
        }

        /**
         * Tests successful calendar update.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists and calendar exists</li>
         * <li><strong>When</strong>: Update calendar endpoint is called</li>
         * <li><strong>Then</strong>: Service is called with correct parameters,
         * returns 200 OK with updated calendar information</li>
         * </ol>
         */
        @Test
        void testUpdateCalendar_Success() {
                // Given: User exists and calendar exists
                CalendarUpdateRequest request = CalendarUpdateRequest.builder()
                                .name("Updated Schedule Name")
                                .dueAt(LocalDateTime.of(2024, 4, 1, 12, 0))
                                .assignee("Updated Assignee")
                                .speaker("Updated Speaker")
                                .originText("Updated origin text")
                                .build();

                CalendarDto updatedDto = CalendarDto.builder()
                                .id(calendarId)
                                .minutesId(5L)
                                .minutesTitle("Weekly Meeting")
                                .name("Updated Schedule Name")
                                .assignee("Updated Assignee")
                                .speaker("Updated Speaker")
                                .dueAt(LocalDateTime.of(2024, 4, 1, 12, 0))
                                .originText("Updated origin text")
                                .utteredAt(LocalDateTime.of(2024, 3, 20, 10, 15))
                                .createdAt(LocalDateTime.of(2024, 3, 20, 11, 30))
                                .build();

                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                when(calendarService.updateCalendar(eq(user), eq(calendarId), any()))
                                .thenReturn(updatedDto);

                // When: Update calendar
                ResponseEntity<RestResponse<CalendarResponse>> response = calendarController.updateCalendar(
                                calendarId, request, authentication);

                // Then: Verify response and service call
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getId()).isEqualTo(calendarId);
                assertThat(response.getBody().getBody().getName()).isEqualTo("Updated Schedule Name");
                assertThat(response.getBody().getBody().getDueAt()).isEqualTo(LocalDateTime.of(2024, 4, 1, 12, 0));
                assertThat(response.getBody().getBody().getAssignee()).isEqualTo("Updated Assignee");

                verify(calendarService, times(1)).updateCalendar(eq(user), eq(calendarId), any());
        }

        /**
         * Tests partial calendar update (null fields are ignored).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists and calendar exists</li>
         * <li><strong>When</strong>: Update calendar endpoint is called with partial
         * data (some null fields)</li>
         * <li><strong>Then</strong>: Service is called with partial update, only
         * non-null fields are updated</li>
         * </ol>
         */
        @Test
        void testUpdateCalendar_PartialUpdate() {
                // Given: User exists and calendar exists
                CalendarUpdateRequest request = CalendarUpdateRequest.builder()
                                .name("Updated Schedule Name")
                                .dueAt(null) // Null field should be ignored
                                .assignee(null) // Null field should be ignored
                                .speaker(null) // Null field should be ignored
                                .originText(null) // Null field should be ignored
                                .build();

                CalendarDto updatedDto = CalendarDto.builder()
                                .id(calendarId)
                                .minutesId(5L)
                                .minutesTitle("Weekly Meeting")
                                .name("Updated Schedule Name") // Only name is updated
                                .assignee("John Doe") // Original value preserved
                                .speaker("Jane Smith") // Original value preserved
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0)) // Original value preserved
                                .originText("Please review Q3 report by next week") // Original value preserved
                                .utteredAt(LocalDateTime.of(2024, 3, 20, 10, 15))
                                .createdAt(LocalDateTime.of(2024, 3, 20, 11, 30))
                                .build();

                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                when(calendarService.updateCalendar(eq(user), eq(calendarId), any()))
                                .thenReturn(updatedDto);

                // When: Update calendar with partial data
                ResponseEntity<RestResponse<CalendarResponse>> response = calendarController.updateCalendar(
                                calendarId, request, authentication);

                // Then: Verify response - only name is updated, other fields preserved
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getName()).isEqualTo("Updated Schedule Name");
                assertThat(response.getBody().getBody().getAssignee()).isEqualTo("John Doe"); // Original value
                assertThat(response.getBody().getBody().getDueAt()).isEqualTo(LocalDateTime.of(2024, 3, 25, 18, 0)); // Original
                                                                                                                     // value

                verify(calendarService, times(1)).updateCalendar(eq(user), eq(calendarId), any());
        }

        /**
         * Tests calendar update when calendar not found.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists but calendar does not exist</li>
         * <li><strong>When</strong>: Update calendar endpoint is called with
         * non-existent ID</li>
         * <li><strong>Then</strong>: Service throws ResourceNotFoundException</li>
         * </ol>
         */
        @Test
        void testUpdateCalendar_NotFound() {
                // Given: User exists but calendar does not exist
                CalendarUpdateRequest request = CalendarUpdateRequest.builder()
                                .name("Updated Schedule Name")
                                .build();

                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                when(calendarService.updateCalendar(eq(user), eq(calendarId), any()))
                                .thenThrow(new ResourceNotFoundException("Calendar", calendarId));

                // When & Then: Verify exception is thrown
                ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                                () -> calendarController.updateCalendar(calendarId, request, authentication));

                assertThat(exception.getMessage()).contains("Calendar");
                assertThat(exception.getMessage()).contains(calendarId.toString());
                verify(calendarService, times(1)).updateCalendar(eq(user), eq(calendarId), any());
        }

        /**
         * Tests successful calendar deletion.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists and calendar exists</li>
         * <li><strong>When</strong>: Delete calendar endpoint is called</li>
         * <li><strong>Then</strong>: Service is called with correct parameters,
         * returns 204 NO_CONTENT</li>
         * </ol>
         */
        @Test
        void testDeleteCalendar_Success() {
                // Given: User exists and calendar exists
                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                doNothing().when(calendarService).deleteCalendar(user, calendarId);

                // When: Delete calendar
                ResponseEntity<Void> response = calendarController.deleteCalendar(calendarId, authentication);

                // Then: Verify response and service call
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
                assertThat(response.getBody()).isNull();

                verify(calendarService, times(1)).deleteCalendar(user, calendarId);
        }

        /**
         * Tests calendar deletion when calendar not found.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User exists but calendar does not exist</li>
         * <li><strong>When</strong>: Delete calendar endpoint is called with
         * non-existent ID</li>
         * <li><strong>Then</strong>: Service throws ResourceNotFoundException</li>
         * </ol>
         */
        @Test
        void testDeleteCalendar_NotFound() {
                // Given: User exists but calendar does not exist
                when(userRepository.findById(userId)).thenReturn(Optional.of(user));
                doThrow(new ResourceNotFoundException("Calendar", calendarId))
                                .when(calendarService).deleteCalendar(user, calendarId);

                // When & Then: Verify exception is thrown
                ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                                () -> calendarController.deleteCalendar(calendarId, authentication));

                assertThat(exception.getMessage()).contains("Calendar");
                assertThat(exception.getMessage()).contains(calendarId.toString());
                verify(calendarService, times(1)).deleteCalendar(user, calendarId);
        }

        /**
         * Tests authentication failure when user not found.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User does not exist in repository</li>
         * <li><strong>When</strong>: Any endpoint is called</li>
         * <li><strong>Then</strong>: ResourceNotFoundException is thrown for User</li>
         * </ol>
         */
        @Test
        void testGetAuthenticatedUser_UserNotFound() {
                // Given: User does not exist
                when(userRepository.findById(userId)).thenReturn(Optional.empty());

                // When & Then: Verify exception is thrown
                ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                                () -> calendarController.getCalendar(calendarId, authentication));

                assertThat(exception.getMessage()).contains("User");
                assertThat(exception.getMessage()).contains(userId.toString());
                verify(userRepository, times(1)).findById(userId);
                verify(calendarService, never()).getCalendar(any(), anyLong());
        }
}
