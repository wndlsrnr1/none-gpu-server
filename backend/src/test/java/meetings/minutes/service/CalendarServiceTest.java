package meetings.minutes.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.DepartmentRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ResourceNotFoundException;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.MinutesSchedule;
import meetings.minutes.repository.CalendarRepository;
import meetings.minutes.repository.MinutesRepository;
import meetings.minutes.service.model.CalendarCreateRequestDto;
import meetings.minutes.service.model.CalendarDto;
import meetings.minutes.service.model.CalendarUpdateRequestDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Test class for validating business logic of {@link CalendarServiceImpl}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the calendar service
 * implementation class. It tests the {@link CalendarServiceImpl} class which
 * implements the {@link CalendarService} interface.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without a real database</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates both success cases and exception cases</li>
 * </ul>
 * 
 * <p>
 * Test environment:
 * <ul>
 * <li>{@code @ActiveProfiles("test")}: Uses test profile</li>
 * <li>{@code @MockBean}: Replaces repository with Mock object</li>
 * <li>{@code @Autowired}: Injects actual service implementation object
 * (dependencies are replaced with Mocks)</li>
 * <li>{@code @ContextConfiguration}: Registers {@link CalendarServiceImpl}
 * implementation class in test context</li>
 * </ul>
 */
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { CalendarServiceImpl.class })
class CalendarServiceTest {

        @MockBean
        private CalendarRepository calendarRepository;

        @MockBean
        private MembershipRepository membershipRepository;

        @MockBean
        private MinutesRepository minutesRepository;

        @MockBean
        private DepartmentRepository departmentRepository;

        @Autowired
        private CalendarService calendarService;

        private Long userId;
        private Long companyId;
        private Long calendarId;
        private User user;
        private Company company;
        private Membership membership;
        private Minutes minutes;
        private MinutesSchedule schedule;

        @BeforeEach
        void setUp() {
                userId = 1L;
                companyId = 10L;
                calendarId = 100L;

                user = User.builder()
                                .email("test@example.com")
                                .username("Test User")
                                .password("encodedPassword")
                                .type(UserType.USER)
                                .isActive(true)
                                .build();
                user.setId(userId);

                company = Company.builder()
                                .name("Test Company")
                                .build();
                company.setId(companyId);

                membership = Membership.builder()
                                .user(user)
                                .company(company)
                                .status(MembershipStatus.ACTIVE)
                                .build();

                minutes = Minutes.builder()
                                .title("Weekly Meeting")
                                .meetingAt(LocalDateTime.now())
                                .build();
                minutes.setId(5L);

                schedule = MinutesSchedule.builder()
                                .minutes(minutes)
                                .company(company)
                                .name("Review Q3 Report")
                                .assignee("John Doe")
                                .speaker("Jane Smith")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .originText("Please review Q3 report by next week")
                                .utteredAt(LocalDateTime.of(2024, 3, 20, 10, 15))
                                .build();
                schedule.setId(calendarId);
                schedule.setCreatedAt(LocalDateTime.of(2024, 3, 20, 11, 30));

                // Ensure minutes relationship is properly set for CalendarDto.of() to work
                schedule.setMinutes(minutes);
                schedule.setCompany(company);
        }

        /**
         * Tests successful creation of calendar with minutesId.
         * 
         * <p>
         *
         * 
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership, minutes exists, and
         * valid request</li>
         * <li><strong>When</strong>:
         * 
         * Call createCalendar() method</li>
         * <li><strong>Then</strong>: Calendar is created and returned</li>
         * </ol>
         */

        @Test
        void testCreateCalendar_Success_WithMinutesId() {
                // Given: User has active membership, minutes exists, and valid request
                Long minutesId = 5L;
                CalendarCreateRequestDto request = CalendarCreateRequestDto.builder()
                                .minutesId(minutesId)
                                .name("Review Q3 Report")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .assignee("John Doe")
                                .speaker("Jane Smith")
                                .originText("Please review Q3 report by next week")
                                .build();

                MinutesSchedule newSchedule = MinutesSchedule.builder()
                                .minutes(minutes)
                                .company(company)
                                .name("Review Q3 Report")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .assignee("John Doe")
                                .speaker("Jane Smith")
                                .originText("Please review Q3 report by next week")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(minutesRepository.findByIdAndCompanyId(minutesId, companyId))
                                .thenReturn(Optional.of(minutes));
                when(calendarRepository.save(any(MinutesSchedule.class))).thenReturn(newSchedule);

                // When: Create calendar
                CalendarDto result = calendarService.createCalendar(user, request);

                // Then: Verify result and repository calls
                assertThat(result).isNotNull();
                assertThat(result.getName()).isEqualTo("Review Q3 Report");
                verify(minutesRepository, times(1)).findByIdAndCompanyId(minutesId, companyId);
                verify(calendarRepository, times(1)).save(any(MinutesSchedule.class));
        }

        /**
         * Tests successful creation of independent calendar (minutesId is null).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and valid request
         * without minutesId</li>
         * <li><strong>When</strong>: Call createCalendar() method</li>
         * <li><strong>Then</strong>: Independent calendar is created and returned</li>
         * </ol>
         */
        @Test
        void testCreateCalendar_Success_IndependentSchedule() {
                // Given: User has active membership and valid request without minutesId
                CalendarCreateRequestDto request = CalendarCreateRequestDto.builder()
                                .minutesId(null)
                                .name("Manual Schedule")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .assignee("John Doe")
                                .build();

                MinutesSchedule newSchedule = MinutesSchedule.builder()
                                .minutes(null)
                                .company(company)
                                .name("Manual Schedule")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .assignee("John Doe")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.save(any(MinutesSchedule.class))).thenReturn(newSchedule);

                // When: Create independent calendar
                CalendarDto result = calendarService.createCalendar(user, request);

                // Then: Verify result and repository calls
                assertThat(result).isNotNull();
                assertThat(result.getName()).isEqualTo("Manual Schedule");
                verify(minutesRepository, never()).findByIdAndCompanyId(any(), any());
                verify(calendarRepository, times(1)).save(any(MinutesSchedule.class));
        }

        /**
         * Tests successful creation of independent calendar with departmentId.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership, department exists,
         * and
         * valid request without minutesId but with departmentId</li>
         * <li><strong>When</strong>: Call createCalendar() method</li>
         * <li><strong>Then</strong>: Independent calendar with department is created
         * and
         * returned</li>
         * </ol>
         */
        @Test
        void testCreateCalendar_Success_IndependentSchedule_WithDepartmentId() {
                // Given: User has active membership, department exists, and valid request
                Long departmentId = 1L;
                Department department = Department.builder()
                                .company(company)
                                .name("Development")
                                .isActive(true)
                                .build();
                department.setId(departmentId);

                CalendarCreateRequestDto request = CalendarCreateRequestDto.builder()
                                .minutesId(null)
                                .departmentId(departmentId)
                                .name("Department Schedule")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .assignee("John Doe")
                                .build();

                MinutesSchedule newSchedule = MinutesSchedule.builder()
                                .minutes(null)
                                .company(company)
                                .department(department)
                                .name("Department Schedule")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .assignee("John Doe")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(departmentRepository.findByIdAndCompanyId(departmentId, companyId))
                                .thenReturn(Optional.of(department));
                when(calendarRepository.save(any(MinutesSchedule.class))).thenReturn(newSchedule);

                // When: Create independent calendar with department
                CalendarDto result = calendarService.createCalendar(user, request);

                // Then: Verify result and repository calls
                assertThat(result).isNotNull();
                assertThat(result.getName()).isEqualTo("Department Schedule");
                verify(departmentRepository, times(1)).findByIdAndCompanyId(departmentId, companyId);
                verify(minutesRepository, never()).findByIdAndCompanyId(any(), any());
                verify(calendarRepository, times(1)).save(any(MinutesSchedule.class));
        }

        /**
         * Tests creation failure when department does not belong to company.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and request with
         * departmentId from different company</li>
         * <li><strong>When</strong>: Call createCalendar() method</li>
         * <li><strong>Then</strong>: ClientException (BAD_REQUEST) is thrown</li>
         * </ol>
         */
        @Test
        void testCreateCalendar_DepartmentOwnershipFailure() {
                // Given: User has active membership and request with departmentId from
                // different company
                Long departmentId = 1L;
                CalendarCreateRequestDto request = CalendarCreateRequestDto.builder()
                                .minutesId(null)
                                .departmentId(departmentId)
                                .name("Department Schedule")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(departmentRepository.findByIdAndCompanyId(departmentId, companyId))
                                .thenReturn(Optional.empty()); // Department not found or different company

                // When & Then: Should throw ClientException
                ClientException exception = assertThrows(ClientException.class,
                                () -> calendarService.createCalendar(user, request));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                assertThat(exception.getMessage()).contains("Department not found or does not belong to the company");
                verify(departmentRepository, times(1)).findByIdAndCompanyId(departmentId, companyId);
                verify(calendarRepository, never()).save(any());
        }

        /**
         * Tests creation failure when minutes not found or not owned by company.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and request with
         * non-existent or unauthorized minutesId</li>
         * <li><strong>When</strong>: Call createCalendar() method</li>
         * <li><strong>Then</strong>: ResourceNotFoundException is thrown</li>
         * </ol>
         */
        @Test
        void testCreateCalendar_MinutesOwnershipFailure() {
                // Given: User has active membership and request with non-existent minutesId
                Long minutesId = 999L;
                CalendarCreateRequestDto request = CalendarCreateRequestDto.builder()
                                .minutesId(minutesId)
                                .name("Review Q3 Report")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(minutesRepository.findByIdAndCompanyId(minutesId, companyId))
                                .thenReturn(Optional.empty()); // Minutes not found or different company

                // When & Then: Should throw ResourceNotFoundException
                ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                                () -> calendarService.createCalendar(user, request));

                assertThat(exception.getMessage()).contains("Minutes");
                assertThat(exception.getMessage()).contains("999");
                verify(minutesRepository, times(1)).findByIdAndCompanyId(minutesId, companyId);
                verify(calendarRepository, never()).save(any());
        }

        /**
         * Tests creation failure when user has no active membership.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has no active membership</li>
         * <li><strong>When</strong>: Call createCalendar() method</li>
         * <li><strong>Then</strong>: ClientException (UNAUTHORIZED) is thrown</li>
         * </ol>
         */
        @Test
        void testCreateCalendar_NoActiveMembership() {
                // Given: User has no active membership
                CalendarCreateRequestDto request = CalendarCreateRequestDto.builder()
                                .minutesId(null)
                                .name("Manual Schedule")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.empty());

                // When & Then: Should throw ClientException
                ClientException exception = assertThrows(ClientException.class,
                                () -> calendarService.createCalendar(user, request));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                assertThat(exception.getMessage()).contains("User does not have an active membership");
                verify(calendarRepository, never()).save(any());
        }

        /**
         * Tests successful retrieval of calendar list.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and calendars
         * exist</li>
         * <li><strong>When</strong>: Call listCalendars() method</li>
         * <li><strong>Then</strong>: Returns paginated calendar list</li>
         * </ol>
         */
        @Test
        void testListCalendars_Success() {
                // Given: User has active membership and calendars exist
                Pageable pageable = PageRequest.of(0, 20);
                Page<MinutesSchedule> schedulePage = new PageImpl<>(List.of(schedule), pageable, 1);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findAllWithFilters(
                                companyId, null, null, null, null, pageable))
                                .thenReturn(schedulePage);

                // When: List calendars
                Page<CalendarDto> result = calendarService.listCalendars(
                                user, null, null, null, null, pageable);

                // Then: Verify result
                assertThat(result).isNotNull();
                assertThat(result.getTotalElements()).isEqualTo(1);
                assertThat(result.getContent()).hasSize(1);
                assertThat(result.getContent().get(0).getId()).isEqualTo(calendarId);

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(calendarRepository, times(1)).findAllWithFilters(
                                companyId, null, null, null, null, pageable);
        }

        /**
         * Tests calendar list retrieval with filters (year, month, day, department).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and filters are
         * provided</li>
         * <li><strong>When</strong>: Call listCalendars() method with filters</li>
         * <li><strong>Then</strong>: Returns filtered calendar list</li>
         * </ol>
         */
        @Test
        void testListCalendars_WithFilters() {
                // Given: User has active membership and filters are provided
                Integer year = 2024;
                Integer month = 3;
                Integer day = 25;
                Long departmentId = 1L;
                Pageable pageable = PageRequest.of(0, 20);
                Page<MinutesSchedule> schedulePage = new PageImpl<>(List.of(schedule), pageable, 1);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findAllWithFilters(
                                companyId, year, month, day, departmentId, pageable))
                                .thenReturn(schedulePage);

                // When: List calendars with filters
                Page<CalendarDto> result = calendarService.listCalendars(
                                user, year, month, day, departmentId, pageable);

                // Then: Verify result and filters are applied
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(calendarRepository, times(1)).findAllWithFilters(
                                companyId, year, month, day, departmentId, pageable);
        }

        /**
         * Tests sort field validation with valid sort field.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and valid sort
         * field</li>
         * <li><strong>When</strong>: Call listCalendars() method with valid sort
         * field</li>
         * <li><strong>Then</strong>: Returns calendar list without exception</li>
         * </ol>
         */
        @Test
        void testListCalendars_WithValidSortField() {
                // Given: User has active membership and valid sort field
                Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "dueAt"));
                Page<MinutesSchedule> schedulePage = new PageImpl<>(List.of(schedule), pageable, 1);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findAllWithFilters(
                                companyId, null, null, null, null, pageable))
                                .thenReturn(schedulePage);

                // When: List calendars with valid sort field
                Page<CalendarDto> result = calendarService.listCalendars(
                                user, null, null, null, null, pageable);

                // Then: Verify no exception is thrown and result is correct
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                verify(calendarRepository, times(1)).findAllWithFilters(
                                companyId, null, null, null, null, pageable);
        }

        /**
         * Tests sort field validation with invalid sort field.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and invalid sort
         * field</li>
         * <li><strong>When</strong>: Call listCalendars() method with invalid sort
         * field</li>
         * <li><strong>Then</strong>: Throws ClientException with BAD_REQUEST error</li>
         * </ol>
         */
        @Test
        void testListCalendars_WithInvalidSortField() {
                // Given: User has active membership and invalid sort field
                Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "invalidField"));

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));

                // When & Then: Verify exception is thrown
                ClientException exception = assertThrows(ClientException.class,
                                () -> calendarService.listCalendars(user, null, null, null, null, pageable));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                assertThat(exception.getMessage()).contains("Invalid sort field");
                verify(calendarRepository, never()).findAllWithFilters(any(), any(), any(), any(), any(), any());
        }

        /**
         * Tests sort field validation when no sort is specified.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and no sort is
         * specified</li>
         * <li><strong>When</strong>: Call listCalendars() method without sort</li>
         * <li><strong>Then</strong>: Returns calendar list without validation
         * error</li>
         * </ol>
         */
        @Test
        void testListCalendars_NoSort() {
                // Given: User has active membership and no sort is specified
                Pageable pageable = PageRequest.of(0, 20);
                Page<MinutesSchedule> schedulePage = new PageImpl<>(List.of(schedule), pageable, 1);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findAllWithFilters(
                                companyId, null, null, null, null, pageable))
                                .thenReturn(schedulePage);

                // When: List calendars without sort
                Page<CalendarDto> result = calendarService.listCalendars(
                                user, null, null, null, null, pageable);

                // Then: Verify no validation error
                assertThat(result).isNotNull();
                assertThat(result.getContent()).hasSize(1);
                verify(calendarRepository, times(1)).findAllWithFilters(
                                companyId, null, null, null, null, pageable);
        }

        /**
         * Tests calendar list retrieval when user has no active membership.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has no active membership</li>
         * <li><strong>When</strong>: Call listCalendars() method</li>
         * <li><strong>Then</strong>: Throws ClientException with UNAUTHORIZED
         * error</li>
         * </ol>
         */
        @Test
        void testListCalendars_NoActiveMembership() {
                // Given: User has no active membership
                Pageable pageable = PageRequest.of(0, 20);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.empty());

                // When & Then: Verify exception is thrown
                ClientException exception = assertThrows(ClientException.class,
                                () -> calendarService.listCalendars(user, null, null, null, null, pageable));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                assertThat(exception.getMessage()).contains("User does not have an active membership");
                verify(calendarRepository, never()).findAllWithFilters(any(), any(), any(), any(), any(), any());
        }

        /**
         * Tests successful retrieval of calendar by ID.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and calendar
         * exists</li>
         * <li><strong>When</strong>: Call getCalendar() method</li>
         * <li><strong>Then</strong>: Returns calendar details</li>
         * </ol>
         */
        @Test
        void testGetCalendar_Success() {
                // Given: User has active membership and calendar exists
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findByIdAndCompanyId(calendarId, companyId))
                                .thenReturn(Optional.of(schedule));

                // When: Get calendar
                CalendarDto result = calendarService.getCalendar(user, calendarId);

                // Then: Verify result
                assertThat(result).isNotNull();
                assertThat(result.getId()).isEqualTo(calendarId);
                assertThat(result.getMinutesId()).isEqualTo(5L);

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(calendarRepository, times(1)).findByIdAndCompanyId(calendarId, companyId);
        }

        /**
         * Tests calendar retrieval when calendar not found.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership but calendar does not
         * exist</li>
         * <li><strong>When</strong>: Call getCalendar() method</li>
         * <li><strong>Then</strong>: Throws ResourceNotFoundException</li>
         * </ol>
         */
        @Test
        void testGetCalendar_NotFound() {
                // Given: User has active membership but calendar does not exist
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findByIdAndCompanyId(calendarId, companyId))
                                .thenReturn(Optional.empty());

                // When & Then: Verify exception is thrown
                ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                                () -> calendarService.getCalendar(user, calendarId));

                assertThat(exception.getMessage()).contains("Calendar");
                assertThat(exception.getMessage()).contains(String.valueOf(calendarId));

                verify(calendarRepository, times(1)).findByIdAndCompanyId(calendarId, companyId);
        }

        /**
         * Tests calendar retrieval when calendar belongs to different company.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership but calendar belongs
         * to different company</li>
         * <li><strong>When</strong>: Call getCalendar() method</li>
         * <li><strong>Then</strong>: Throws ResourceNotFoundException</li>
         * </ol>
         */
        @Test
        void testGetCalendar_DifferentCompany() {
                // Given: User has active membership but calendar belongs to different company
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                // Calendar belongs to different company
                when(calendarRepository.findByIdAndCompanyId(calendarId, companyId))
                                .thenReturn(Optional.empty());

                // When & Then: Verify exception is thrown
                ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                                () -> calendarService.getCalendar(user, calendarId));

                assertThat(exception.getMessage()).contains("Calendar");

                verify(calendarRepository, times(1)).findByIdAndCompanyId(calendarId, companyId);
        }

        /**
         * Tests successful retrieval of independent schedule (minutes is null).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and independent
         * schedule exists</li>
         * <li><strong>When</strong>: Call getCalendar() method</li>
         * <li><strong>Then</strong>: Returns calendar information (QueryDSL handles
         * minutes null case)</li>
         * </ol>
         */
        @Test
        void testGetCalendar_Success_IndependentSchedule() {
                // Given: User has active membership and independent schedule exists (minutes is
                // null)
                MinutesSchedule independentSchedule = MinutesSchedule.builder()
                                .minutes(null)
                                .company(company)
                                .name("Independent Schedule")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .assignee("John Doe")
                                .build();
                independentSchedule.setId(calendarId);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findByIdAndCompanyId(calendarId, companyId))
                                .thenReturn(Optional.of(independentSchedule));

                // When: Get calendar
                CalendarDto result = calendarService.getCalendar(user, calendarId);

                // Then: Verify result (minutesId should be null for independent schedule)
                assertThat(result).isNotNull();
                assertThat(result.getId()).isEqualTo(calendarId);
                assertThat(result.getMinutesId()).isNull(); // Independent schedule has no minutes

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(calendarRepository, times(1)).findByIdAndCompanyId(calendarId, companyId);
        }

        /**
         * Tests successful calendar update with all fields.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and calendar
         * exists</li>
         * <li><strong>When</strong>: Call updateCalendar() method with all fields</li>
         * <li><strong>Then</strong>: All fields are updated successfully</li>
         * </ol>
         */
        @Test
        void testUpdateCalendar_Success() {
                // Given: User has active membership and calendar exists
                CalendarUpdateRequestDto request = CalendarUpdateRequestDto.builder()
                                .name("Updated Schedule Name")
                                .dueAt(LocalDateTime.of(2024, 4, 1, 12, 0))
                                .assignee("Updated Assignee")
                                .speaker("Updated Speaker")
                                .originText("Updated origin text")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findByIdAndCompanyId(calendarId, companyId))
                                .thenReturn(Optional.of(schedule));
                when(calendarRepository.save(schedule)).thenReturn(schedule);

                // When: Update calendar with all fields
                CalendarDto result = calendarService.updateCalendar(user, calendarId, request);

                // Then: Verify all fields are updated
                assertThat(result).isNotNull();
                assertThat(result.getId()).isEqualTo(calendarId);
                assertThat(schedule.getName()).isEqualTo("Updated Schedule Name");
                assertThat(schedule.getDueAt()).isEqualTo(LocalDateTime.of(2024, 4, 1, 12, 0));
                assertThat(schedule.getAssignee()).isEqualTo("Updated Assignee");
                assertThat(schedule.getSpeaker()).isEqualTo("Updated Speaker");
                assertThat(schedule.getOriginText()).isEqualTo("Updated origin text");

                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(calendarRepository, times(1)).findByIdAndCompanyId(calendarId, companyId);
                verify(calendarRepository, times(1)).save(schedule);
        }

        /**
         * Tests calendar update with partial data (null fields should be ignored).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and calendar
         * 
         * exists</li>
         * <li><strong>When</strong>: Call updateCalendar() method with partial
         * data</li>
         * <li><strong>Then</strong>: Only non-null fields are updated</li>
         * </ol>
         */
        @Test
        void testUpdateCalendar_PartialUpdate() {
                // Given: User has active membership and calendar exists
                CalendarUpdateRequestDto request = CalendarUpdateRequestDto.builder()
                                .name("Updated Name Only")
                                .dueAt(null)
                                .assignee(null)
                                .speaker(null) // Null field should be ignored
                                .originText(null) // Null field should be ignored
                                .build();

                String originalAssignee = schedule.getAssignee();
                LocalDateTime originalDueAt = schedule.getDueAt();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findByIdAndCompanyId(calendarId, companyId))
                                .thenReturn(Optional.of(schedule));
                when(calendarRepository.save(schedule)).thenReturn(schedule);

                // When: Update calendar with partial data
                CalendarDto result = calendarService.updateCalendar(user, calendarId, request);

                // Then: Verify only name is updated, other fields remain unchanged
                assertThat(result).isNotNull();
                assertThat(schedule.getName()).isEqualTo("Updated Name Only");
                assertThat(schedule.getDueAt()).isEqualTo(originalDueAt);
                assertThat(schedule.getAssignee()).isEqualTo(originalAssignee); // Original value preserved

                verify(calendarRepository, times(1)).findByIdAndCompanyId(calendarId, companyId);
                verify(calendarRepository, times(1)).save(schedule);
        }

        /**
         * Tests calendar update when calendar not found.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership but calendar does not
         * exist</li>
         * <li><strong>When</strong>: Call updateCalendar() method</li>
         * <li><strong>Then</strong>: Throws ResourceNotFoundException</li>
         * </ol>
         */
        @Test
        void testUpdateCalendar_NotFound() {
                // Given: User has active membership but calendar does not exist
                CalendarUpdateRequestDto request = CalendarUpdateRequestDto.builder()
                                .name("Updated Name")
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findByIdAndCompanyId(calendarId, companyId))
                                .thenReturn(Optional.empty());

                // When & Then: Verify exception is thrown
                ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                                () -> calendarService.updateCalendar(user, calendarId, request));

                assertThat(exception.getMessage()).contains("Calendar");
                assertThat(exception.getMessage()).contains(String.valueOf(calendarId));

                verify(calendarRepository, never()).save(any());
        }

        /**
         * Tests calendar update with empty strings (empty strings should be ignored).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and calendar exists</li>
         * <li><strong>When</strong>: Call updateCalendar() method with empty strings</li>
         * <li><strong>Then</strong>: Empty strings are ignored, existing values are preserved</li>
         * </ol>
         */
        @Test
        void testUpdateCalendar_EmptyStringIgnored() {
                // Given: User has active membership and calendar exists
                String originalName = schedule.getName();
                String originalAssignee = schedule.getAssignee();
                String originalSpeaker = schedule.getSpeaker();
                String originalOriginText = schedule.getOriginText();

                CalendarUpdateRequestDto request = CalendarUpdateRequestDto.builder()
                                .name("") // Empty string should be ignored
                                .assignee("   ") // Whitespace-only string should be ignored
                                .speaker("") // Empty string should be ignored
                                .originText(null) // Null should be ignored
                                .build();

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findByIdAndCompanyId(calendarId, companyId))
                                .thenReturn(Optional.of(schedule));
                when(calendarRepository.save(schedule)).thenReturn(schedule);

                // When: Update calendar with empty strings
                CalendarDto result = calendarService.updateCalendar(user, calendarId, request);

                // Then: Verify empty strings are ignored, original values preserved
                assertThat(result).isNotNull();
                assertThat(schedule.getName()).isEqualTo(originalName); // Original value preserved
                assertThat(schedule.getAssignee()).isEqualTo(originalAssignee); // Original value preserved
                assertThat(schedule.getSpeaker()).isEqualTo(originalSpeaker); // Original value preserved
                assertThat(schedule.getOriginText()).isEqualTo(originalOriginText); // Original value preserved

                verify(calendarRepository, times(1)).findByIdAndCompanyId(calendarId, companyId);
                verify(calendarRepository, times(1)).save(schedule);
        }

        /**
         * Tests successful calendar deletion.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and calendar
         * exists</li>
         * <li><strong>When</strong>: Call deleteCalendar() method</li>
         * <li><strong>Then</strong>: Calendar is deleted</li>
         * </ol>
         */
        @Test
        void testDeleteCalendar_Success() {
                // Given: User has active membership and calendar exists
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findByIdAndCompanyId(calendarId, companyId))
                                .thenReturn(Optional.of(schedule));
                doNothing().when(calendarRepository).delete(schedule);

                // When: Delete calendar
                calendarService.deleteCalendar(user, calendarId);

                // Then: Verify deletion
                verify(calendarRepository, times(1)).findByIdAndCompanyId(calendarId, companyId);
                verify(calendarRepository, times(1)).delete(schedule);
        }

        /**
         * Tests calendar deletion when calendar not found.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership but calendar does not
         * exist</li>
         * <li><strong>When</strong>: Call deleteCalendar() method</li>
         * <li><strong>Then</strong>: Throws ResourceNotFoundException</li>
         * </ol>
         */
        @Test
        void testDeleteCalendar_NotFound() {
                // Given: User has active membership but calendar does not exist
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findByIdAndCompanyId(calendarId, companyId))
                                .thenReturn(Optional.empty());

                // When & Then: Verify exception is thrown
                ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                                () -> calendarService.deleteCalendar(user, calendarId));

                assertThat(exception.getMessage()).contains("Calendar");
                assertThat(exception.getMessage()).contains(String.valueOf(calendarId));

                verify(calendarRepository, never()).delete(any());
        }

        /**
         * Tests calendar deletion when calendar belongs to different company.
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership but calendar belongs
         * to different company</li>
         * <li><strong>When</strong>: Call deleteCalendar() method</li>
         * <li><strong>Then</strong>: Throws ResourceNotFoundException</li>
         * </ol>
         */
        @Test
        void testDeleteCalendar_DifferentCompany() {
                // Given: User has active membership but calendar belongs to different company
                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findByIdAndCompanyId(calendarId, companyId))
                                .thenReturn(Optional.empty());

                // When & Then: Verify exception is thrown
                ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                                () -> calendarService.deleteCalendar(user, calendarId));

                assertThat(exception.getMessage()).contains("Calendar");

                verify(calendarRepository, never()).delete(any());
        }

        /**
         * Tests successful deletion of independent schedule (minutes is null).
         * 
         * <p>
         * Test scenario (Given-When-Then):
         * <ol>
         * <li><strong>Given</strong>: User has active membership and independent
         * schedule exists</li>
         * <li><strong>When</strong>: Call deleteCalendar() method</li>
         * <li><strong>Then</strong>: Calendar is deleted (QueryDSL handles minutes null
         * case)</li>
         * </ol>
         */
        @Test
        void testDeleteCalendar_Success_IndependentSchedule() {
                // Given: User has active membership and independent schedule exists (minutes is
                // null)
                MinutesSchedule independentSchedule = MinutesSchedule.builder()
                                .minutes(null)
                                .company(company)
                                .name("Independent Schedule")
                                .dueAt(LocalDateTime.of(2024, 3, 25, 18, 0))
                                .assignee("John Doe")
                                .build();
                independentSchedule.setId(calendarId);

                when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                                .thenReturn(Optional.of(membership));
                when(calendarRepository.findByIdAndCompanyId(calendarId, companyId))
                                .thenReturn(Optional.of(independentSchedule));
                doNothing().when(calendarRepository).delete(independentSchedule);

                // When: Delete calendar
                calendarService.deleteCalendar(user, calendarId);

                // Then: Verify deletion (QueryDSL should handle minutes null case correctly)
                verify(membershipRepository, times(1)).findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE);
                verify(calendarRepository, times(1)).findByIdAndCompanyId(calendarId, companyId);
                verify(calendarRepository, times(1)).delete(independentSchedule);
        }
}
