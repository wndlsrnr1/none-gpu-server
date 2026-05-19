package meetings.minutes.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Department;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Implementation of {@link CalendarService}.
 * 
 * <p>
 * Provides business logic for calendar (MinutesSchedule) management:
 * list, retrieve, update, and delete operations with company ownership
 * validation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CalendarServiceImpl implements CalendarService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "name", "dueAt", "createdAt", "assignee", "speaker");

    private final CalendarRepository calendarRepository;
    private final MembershipRepository membershipRepository;
    private final MinutesRepository minutesRepository;
    private final DepartmentRepository departmentRepository;

    @Override
    @Transactional
    public CalendarDto createCalendar(User user, CalendarCreateRequestDto request) {
        // 1. Get user's active membership and company
        Membership membership = membershipRepository
                .findFirstByUserIdAndStatus(user.getId(), MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                        "User does not have an active membership. userId=%s".formatted(user.getId())));

        Company company = membership.getCompany();
        Long companyId = company.getId();

        // 2. Validate departmentId if provided
        Department department = null;
        if (request.getDepartmentId() != null) {
            department = departmentRepository.findByIdAndCompanyId(request.getDepartmentId(), companyId)
                    .orElseThrow(() -> new ClientException(ErrorCode.BAD_REQUEST,
                            "Department not found or does not belong to the company. departmentId=%s, companyId=%s"
                                    .formatted(request.getDepartmentId(), companyId)));
        }

        // 3. Validate minutesId and get Minutes entity if provided
        Minutes minutes = null;
        if (request.getMinutesId() != null) {
            minutes = minutesRepository.findByIdAndCompanyId(request.getMinutesId(), companyId)
                    .orElseThrow(() -> new ResourceNotFoundException("Minutes", request.getMinutesId()));
        }

        // 4. Create MinutesSchedule entity
        MinutesSchedule schedule = MinutesSchedule.builder()
                .minutes(minutes)
                .company(company)
                .department(department)
                .name(request.getName())
                .dueAt(request.getDueAt())
                .assignee(request.getAssignee())
                .speaker(request.getSpeaker())
                .originText(request.getOriginText())
                .build();

        // 5. Save and return
        MinutesSchedule saved = calendarRepository.save(schedule);
        return CalendarDto.of(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CalendarDto> listCalendars(
            User user,
            Integer year,
            Integer month,
            Integer day,
            Long departmentId,
            Pageable pageable) {

        validateSortFields(pageable);

        Long companyId = getCompanyIdFromUser(user.getId());

        Page<MinutesSchedule> schedulePage = calendarRepository.findAllWithFilters(
                companyId, year, month, day, departmentId, pageable);

        return schedulePage.map(CalendarDto::of);
    }

    @Override
    @Transactional(readOnly = true)
    public CalendarDto getCalendar(User user, Long id) {
        Long companyId = getCompanyIdFromUser(user.getId());

        MinutesSchedule schedule = calendarRepository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Calendar", id));

        return CalendarDto.of(schedule);
    }

    @Override
    @Transactional
    public CalendarDto updateCalendar(User user, Long id, CalendarUpdateRequestDto request) {
        Long companyId = getCompanyIdFromUser(user.getId());

        MinutesSchedule schedule = calendarRepository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Calendar", id));

        // Update fields (null or empty values are ignored)
        if (request.getName() != null && !request.getName().isBlank()) {
            schedule.setName(request.getName());
        }
        if (request.getDueAt() != null) {
            schedule.setDueAt(request.getDueAt());
        }
        if (request.getAssignee() != null && !request.getAssignee().isBlank()) {
            schedule.setAssignee(request.getAssignee());
        }
        if (request.getSpeaker() != null && !request.getSpeaker().isBlank()) {
            schedule.setSpeaker(request.getSpeaker());
        }
        if (request.getOriginText() != null && !request.getOriginText().isBlank()) {
            schedule.setOriginText(request.getOriginText());
        }

        MinutesSchedule saved = calendarRepository.save(schedule);
        return CalendarDto.of(saved);
    }

    @Override
    @Transactional
    public void deleteCalendar(User user, Long id) {
        Long companyId = getCompanyIdFromUser(user.getId());

        MinutesSchedule schedule = calendarRepository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Calendar", id));

        calendarRepository.delete(schedule);
    }

    /**
     * Gets the company ID from the user's active membership.
     * 
     * @param userId User ID (must not be null)
     * @return Company ID from the user's active membership
     * @throws ClientException if the user does not have an active membership
     */
    private Long getCompanyIdFromUser(Long userId) {
        Membership membership = membershipRepository
                .findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                        "User does not have an active membership. userId=%s".formatted(userId)));

        return membership.getCompany().getId();
    }

    /**
     * Validates sort fields in Pageable parameter.
     * 
     * <p>
     * This method ensures that only allowed sort fields are used in the query.
     * If sort is not specified (unsorted), validation is skipped.
     * 
     * @param pageable Pageable object containing sort information (must not be
     *                 null)
     * @throws ClientException if invalid sort field is found
     */
    private void validateSortFields(Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return;
        }

        pageable.getSort().forEach(order -> {
            String field = order.getProperty();
            if (!ALLOWED_SORT_FIELDS.contains(field)) {
                throw new ClientException(ErrorCode.BAD_REQUEST,
                        "Invalid sort field: %s. Allowed fields: %s".formatted(
                                field, ALLOWED_SORT_FIELDS));
            }
        });
    }
}
