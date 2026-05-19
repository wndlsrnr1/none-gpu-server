package meetings.accounts.repository;

import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for membership data access.
 * 
 * <p>
 * This interface defines database operations for the Membership entity.
 * Spring Data JPA automatically generates the implementation for standard
 * methods.
 */
public interface MembershipRepository extends JpaRepository<Membership, Long> {

    /**
     * Finds a membership by user ID and company ID.
     * 
     * @param userId    User ID to search for (must not be null)
     * @param companyId Company ID to search for (must not be null)
     * @return Optional containing Membership if exists, empty Optional otherwise
     */
    Optional<Membership> findByUserIdAndCompanyId(Long userId, Long companyId);

    /**
     * Finds all memberships for a user with a specific status.
     * 
     * @param userId User ID to search for (must not be null)
     * @param status Membership status to filter by (must not be null)
     * @return List of memberships matching the criteria
     */
    List<Membership> findByUserIdAndStatus(Long userId, MembershipStatus status);

    /**
     * Finds all memberships for a company with a specific status.
     * 
     * @param companyId Company ID to search for (must not be null)
     * @param status    Membership status to filter by (must not be null)
     * @return List of memberships matching the criteria
     */
    List<Membership> findByCompanyIdAndStatus(Long companyId, MembershipStatus status);

    /**
     * Finds the first active membership for a user.
     * 
     * <p>
     * This method is used to get the user's company information from their active
     * membership.
     * Used when creating templates to extract the company from the authenticated
     * user.
     * 
     * @param userId User ID to search for (must not be null)
     * @param status Membership status to filter by (must not be null, typically
     *               ACTIVE)
     * @return Optional containing the first Membership if found, empty Optional
     *         otherwise
     */
    Optional<Membership> findFirstByUserIdAndStatus(Long userId, MembershipStatus status);
}
