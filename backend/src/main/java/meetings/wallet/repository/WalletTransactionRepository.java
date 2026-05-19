package meetings.wallet.repository;

import meetings.wallet.entity.WalletTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository interface for WalletTransaction entity.
 * 
 * <p>
 * This interface defines database operations for the WalletTransaction entity.
 * Spring Data JPA automatically generates the implementation for standard
 * methods.
 */
@Repository
public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {

    /**
     * Finds all transactions for a specific wallet with pagination support.
     * 
     * <p>
     * Transactions are ordered by creation date in descending order (newest first).
     * 
     * @param userWalletId UserWallet ID (must not be null)
     * @param pageable     Pagination and sorting information (must not be null)
     * @return Page of transactions for the wallet
     */
    Page<WalletTransaction> findByUserWalletIdOrderByCreatedAtDesc(Long userWalletId, Pageable pageable);

    List<WalletTransaction> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(LocalDateTime start, LocalDateTime end);

    /**
     * Sums the absolute amount of USAGE_CREDIT transactions (CREDIT resource type) for a company.
     * Used to compute total used credit minutes (1 credit = 1 minute).
     *
     * @param companyId Company ID (must not be null)
     * @return Sum of ABS(amount), or null if no matching transactions
     */
    @Query("SELECT SUM(ABS(t.amount)) FROM WalletTransaction t WHERE t.userWallet.company.id = :companyId "
            + "AND t.transactionType = meetings.wallet.enums.WalletTransactionType.USAGE_CREDIT "
            + "AND t.resourceType = meetings.global.enums.ResourceType.CREDIT")
    BigDecimal sumUsedCreditMinutesByCompanyId(@Param("companyId") Long companyId);
}
