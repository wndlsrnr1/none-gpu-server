package meetings.accounts.repository;

import meetings.accounts.entity.UserAgreement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository interface for user agreement data access.
 * 
 * <p>
 * This interface defines database operations for the UserAgreement entity.
 * Spring Data JPA automatically generates the implementation.
 */
public interface UserAgreementRepository extends JpaRepository<UserAgreement, Long> {

    /**
     * Finds user agreement information by user ID.
     * 
     * @param userId User ID (must not be null)
     * @return Optional containing UserAgreement if found, empty Optional otherwise
     */
    Optional<UserAgreement> findByUserId(Long userId);
}

