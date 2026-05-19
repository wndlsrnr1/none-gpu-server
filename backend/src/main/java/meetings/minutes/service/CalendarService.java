package meetings.minutes.service;

import meetings.accounts.entity.User;
import meetings.minutes.service.model.CalendarCreateRequestDto;
import meetings.minutes.service.model.CalendarDto;
import meetings.minutes.service.model.CalendarUpdateRequestDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Service interface for Calendar (MinutesSchedule) management.
 * 
 * <p>
 * This interface defines the contract for calendar business operations.
 * Following Effective Java Item 20 principle, it uses interfaces to separate
 * contract from implementation.
 */
public interface CalendarService {

    /**
     * Creates a new calendar (schedule).
     * 
     * <p>
     * This method creates a new schedule. The schedule can be linked to a minutes
     * document (when minutesId is provided) or created independently (when minutesId
     * is null).
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>User must have an active membership in a company</li>
     * <li>If minutesId is provided, the minutes must belong to the user's company</li>
     * <li>If departmentId is provided, the department must belong to the user's
     * company</li>
     * <li>For independent schedules (minutesId is null), company ownership is
     * validated using the user's active membership</li>
     * </ul>
     * 
     * @param user    Authenticated user (must not be null)
     * @param request Create request DTO (must not be null)
     * @return Created CalendarDto
     * @throws ResourceNotFoundException if minutes not found or not owned by user's
     *                                   company (when minutesId is provided)
     * @throws ClientException           if department not found or not owned by
     *                                   user's company (when departmentId is provided)
     */
    CalendarDto createCalendar(User user, CalendarCreateRequestDto request);

    /**
     * Lists calendars with filters and pagination.
     * 
     * @param user         Authenticated user (must not be null)
     * @param year         Filter year (optional)
     * @param month        Filter month (optional)
     * @param day          Filter day (optional)
     * @param departmentId Filter department ID (optional)
     * @param pageable     Pagination information
     * @return Page of CalendarDto
     */
    Page<CalendarDto> listCalendars(
            User user,
            Integer year,
            Integer month,
            Integer day,
            Long departmentId,
            Pageable pageable);

    /**
     * Gets a calendar by ID.
     * 
     * @param user Authenticated user (must not be null)
     * @param id   Calendar ID
     * @return CalendarDto
     * @throws ResourceNotFoundException if calendar not found or not owned by
     *                                   user's company
     */
    CalendarDto getCalendar(User user, Long id);

    /**
     * Updates a calendar.
     * 
     * @param user    Authenticated user (must not be null)
     * @param id      Calendar ID
     * @param request Update request DTO
     * @return Updated CalendarDto
     * @throws ResourceNotFoundException if calendar not found or not owned by
     *                                   user's company
     */
    CalendarDto updateCalendar(User user, Long id, CalendarUpdateRequestDto request);

    /**
     * Deletes a calendar.
     * 
     * @param user Authenticated user (must not be null)
     * @param id   Calendar ID
     * @throws ResourceNotFoundException if calendar not found or not owned by
     *                                   user's company
     */
    void deleteCalendar(User user, Long id);
}
