package meetings.wallet.repository;

import meetings.wallet.entity.UserWallet;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for UserWallet entity.
 * 
 * <p>
 * This interface defines database operations for the UserWallet entity.
 * Spring Data JPA automatically generates the implementation for standard
 * methods.
 */
@Repository
public interface UserWalletRepository extends JpaRepository<UserWallet, Long> {

    /**
     * Finds a wallet by company ID.
     * 
     * @param companyId Company ID (must not be null)
     * @return Optional containing UserWallet if exists, empty Optional otherwise
     */
    Optional<UserWallet> findByCompanyId(Long companyId);

    long countByCreditBalanceLessThanEqual(Long creditBalance);

    long countByStorageBytesGreaterThanAndStorageExpiresAtGreaterThanEqualAndStorageExpiresAtLessThanEqual(
            Long storageBytes,
            LocalDateTime start,
            LocalDateTime end);

    @EntityGraph(attributePaths = { "company" })
    List<UserWallet> findTop5ByCreditBalanceLessThanEqualOrderByUpdatedAtAsc(Long creditBalance);

    @EntityGraph(attributePaths = { "company" })
    List<UserWallet> findTop5ByStorageBytesGreaterThanAndStorageExpiresAtGreaterThanEqualAndStorageExpiresAtLessThanEqualOrderByStorageExpiresAtAsc(
            Long storageBytes,
            LocalDateTime start,
            LocalDateTime end);
}
