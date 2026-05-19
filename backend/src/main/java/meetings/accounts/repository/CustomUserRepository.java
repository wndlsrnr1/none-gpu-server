package meetings.accounts.repository;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;

/**
 * Custom repository interface for User entity with QueryDSL-based queries.
 * 
 * <p>
 * This interface defines custom query methods that cannot be expressed using
 * Spring Data JPA method naming conventions or simple @Query annotations.
 * These methods are implemented using QueryDSL for type-safe dynamic queries.
 * 
 * <p>
 * Implementation class: {@link CustomUserRepositoryImpl}
 */
public interface CustomUserRepository {

    /**
     * Finds all users with filters, search, and pagination.
     * 
     * <p>
     * This method supports filtering by keyword (email/username), type, isActive,
     * and date ranges for createdAt and updatedAt.
     * All filters are optional and combined with AND logic.
     * 
     * <p>
     * Filter behavior:
     * <ul>
     * <li>keyword: Searches in email and username fields using LIKE
     * (case-insensitive, OR condition)</li>
     * <li>type: Exact match filter for UserType enum</li>
     * <li>isActive: Boolean filter for account activation status</li>
     * <li>createdAtFrom/createdAtTo: Date range filter for creation date</li>
     * <li>updatedAtFrom/updatedAtTo: Date range filter for update date</li>
     * </ul>
     * 
     * <p>
     * Sorting and pagination are handled by the Pageable parameter.
     * 
     * @param keyword       Search keyword for email or username (optional, null to
     *                      ignore)
     * @param type          User type filter (optional, null to ignore)
     * @param isActive      Active status filter (optional, null to ignore)
     * @param createdAtFrom Creation date range start (optional, null to ignore)
     * @param createdAtTo   Creation date range end (optional, null to ignore)
     * @param updatedAtFrom Update date range start (optional, null to ignore)
     * @param updatedAtTo   Update date range end (optional, null to ignore)
     * @param pageable      Pageable object for pagination and sorting (must not be
     *                      null)
     * @return Page of User entities matching the filters
     */
    Page<User> findAllWithFilters(
            String keyword,
            UserType type,
            Boolean isActive,
            LocalDateTime createdAtFrom,
            LocalDateTime createdAtTo,
            LocalDateTime updatedAtFrom,
            LocalDateTime updatedAtTo,
            Pageable pageable);

    /**
     * Updates user information.
     * 
     * <p>
     * Updates the user's information if the provided values are not null or empty.
     * 
     * @param id          User ID (must not be null)
     * @param username    New username (optional, null/empty to ignore)
     * @param phoneNumber New phone number (optional, null/empty to ignore)
     */
    void updateInfo(Long id, String username, String phoneNumber);
}
