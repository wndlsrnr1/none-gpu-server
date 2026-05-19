package meetings.accounts.repository;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.entity.MembershipStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for user data access.
 * 
 * <p>
 * This interface defines database operations for the User entity.
 * Spring Data JPA automatically generates the implementation for standard
 * methods.
 * Custom query methods are implemented in {@link CustomUserRepositoryImpl}
 * using QueryDSL.
 */
public interface UserRepository extends JpaRepository<User, Long>, CustomUserRepository {

    /**
     * Finds a user by email.
     * 
     * @param email Email of the user to find (must not be null)
     * @return Optional containing User if exists, empty Optional otherwise
     */
    Optional<User> findByEmail(String email);

    /**
     * Finds a user by email ignoring case.
     *
     * @param email Email of the user to find (must not be null)
     * @return Optional containing User if exists, empty Optional otherwise
     */
    Optional<User> findByEmailIgnoreCase(String email);

    /**
     * Finds users by system user type.
     *
     * @param type User type to search for (must not be null)
     * @return Users matching the type
     */
    List<User> findByType(UserType type);

    /**
     * Finds users with a system type and no membership in the given status.
     *
     * @param type   User type to search for (must not be null)
     * @param status Membership status that must be absent (must not be null)
     * @return Users matching the type without a membership in the given status
     */
    @Query("""
            SELECT user
            FROM User user
            WHERE user.type = :type
              AND NOT EXISTS (
                  SELECT membership.id
                  FROM Membership membership
                  WHERE membership.user = user
                    AND membership.status = :status
              )
            """)
    List<User> findByTypeAndWithoutMembershipStatus(
            @Param("type") UserType type,
            @Param("status") MembershipStatus status);

    /**
     * Checks if a user exists with the given email.
     * 
     * @param email Email to check (must not be null)
     * @return true if user exists, false otherwise
     */
    Boolean existsByEmail(String email);

    /**
     * Counts users by system user type and active status.
     *
     * @param type     User type to count (must not be null)
     * @param isActive Active status to count (must not be null)
     * @return Number of users matching the type and active status
     */
    long countByTypeAndIsActive(UserType type, Boolean isActive);

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(LocalDateTime start, LocalDateTime end);

    long countByIsActiveFalse();

    List<User> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(LocalDateTime start, LocalDateTime end);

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
