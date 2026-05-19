package meetings.wallet.service;

import lombok.extern.slf4j.Slf4j;
import meetings.accounts.entity.Company;
import meetings.accounts.repository.CompanyRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.enums.ResourceType;
import meetings.wallet.entity.UserWallet;
import meetings.wallet.entity.WalletTransaction;
import meetings.wallet.enums.WalletTransactionType;
import meetings.wallet.repository.UserWalletRepository;
import meetings.wallet.repository.WalletTransactionRepository;
import meetings.wallet.service.model.WalletDto;
import meetings.wallet.service.model.WalletTransactionDto;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Service implementation class for handling wallet-related business logic.
 * 
 * <p>
 * This class is an implementation of the {@link WalletService} interface,
 * implementing business logic such as adding credits/storage, using resources,
 * and retrieving wallet information.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Wallet balance management (credit and storage)</li>
 * <li>Resource usage tracking</li>
 * <li>Transaction log management</li>
 * <li>Transaction management (ensuring data consistency)</li>
 * </ul>
 */
@Service
@Slf4j
@Transactional
public class WalletServiceImpl implements WalletService {

    private final UserWalletRepository userWalletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final CompanyRepository companyRepository;
    private final WalletStorageService walletStorageService;

    public WalletServiceImpl(UserWalletRepository userWalletRepository,
            WalletTransactionRepository walletTransactionRepository,
            CompanyRepository companyRepository,
            @Lazy WalletStorageService walletStorageService) {
        this.userWalletRepository = userWalletRepository;
        this.walletTransactionRepository = walletTransactionRepository;
        this.companyRepository = companyRepository;
        this.walletStorageService = walletStorageService;
    }

    @Override
    @Transactional
    public void addCredit(Long companyId, BigDecimal amount, Long orderId, String description) {
        validatePositiveAmount(amount, "Credit amount");

        UserWallet wallet = getWalletForMutation(companyId);
        Long creditAmount = amount.longValue();

        Long currentBalance = wallet.getCreditBalance() != null ? wallet.getCreditBalance() : 0L;
        wallet.setCreditBalance(currentBalance + creditAmount);
        UserWallet savedWallet = userWalletRepository.save(wallet);

        createTransactionLog(savedWallet, WalletTransactionType.PURCHASE, ResourceType.CREDIT, amount,
                orderId, description != null ? description : "Credit added");
    }

    @Override
    @Transactional
    public void addStorage(Long companyId, BigDecimal amountBytes, LocalDateTime expiresAt, Long orderId,
            String description) {
        validatePositiveAmount(amountBytes, "Storage amount");

        UserWallet wallet = getWalletForMutation(companyId);
        Long storageBytes = amountBytes.longValue();

        Long currentStorage = wallet.getStorageBytes() != null ? wallet.getStorageBytes() : 0L;
        wallet.setStorageBytes(currentStorage + storageBytes);

        // Update expiration date if provided
        if (expiresAt != null) {
            wallet.setStorageExpiresAt(expiresAt);
        }

        UserWallet savedWallet = userWalletRepository.save(wallet);

        createTransactionLog(savedWallet, WalletTransactionType.PURCHASE, ResourceType.STORAGE_BYTE, amountBytes,
                orderId, description != null ? description : "Storage added");

        // Recalculate and deduct storage after subscription payment
        // This ensures that existing files are accounted for in the storage balance
        recalculateStorageAfterPayment(companyId);
    }

    /**
     * Recalculates and deducts storage after subscription payment.
     * 
     * <p>
     * This method ensures that existing files are accounted for in the storage
     * balance
     * after a new subscription is purchased. If recalculation fails, it logs the
     * error
     * but does not fail the payment transaction.
     * 
     * <p>
     * Business decision: Payment should succeed even if storage recalculation
     * fails.
     * Storage will be corrected in the next scheduled task (daily at 3 AM).
     * 
     * @param companyId Company ID (must not be null)
     */
    private void recalculateStorageAfterPayment(Long companyId) {
        try {
            walletStorageService.recalculateAndDeductStorage(companyId);
            log.debug("Recalculated storage after payment for company. companyId={}", companyId);
        } catch (ClientException e) {
            log.warn("Failed to recalculate storage after payment for company {}. companyId={}, error={}",
                    companyId, companyId, e.getMessage());
            // Don't fail payment - recalculation will be corrected in next scheduled task
        } catch (Exception e) {
            log.error("Unexpected error while recalculating storage after payment for company {}. companyId={}",
                    companyId, companyId, e);
            // Don't fail payment - recalculation will be corrected in next scheduled task
        }
    }

    @Override
    @Transactional
    public void useCredit(Long companyId, BigDecimal amount) {
        validatePositiveAmount(amount, "Credit amount");

        UserWallet wallet = getWalletForMutation(companyId);
        Long creditAmount = amount.longValue();

        Long currentBalance = wallet.getCreditBalance() != null ? wallet.getCreditBalance() : 0L;

        // Check balance
        if (currentBalance < creditAmount) {
            throw new ClientException(ErrorCode.INSUFFICIENT_BALANCE,
                    "Insufficient credit balance. current=%d, required=%d"
                            .formatted(currentBalance, creditAmount));
        }

        wallet.setCreditBalance(currentBalance - creditAmount);
        UserWallet savedWallet = userWalletRepository.save(wallet);

        createTransactionLog(savedWallet, WalletTransactionType.USAGE_CREDIT, ResourceType.CREDIT,
                amount.negate(), null, "Credit used");
    }

    @Override
    @Transactional
    public void useStorage(Long companyId, Long bytes) {
        validatePositiveLong(bytes, "Storage bytes");

        UserWallet wallet = getWalletForMutation(companyId);

        Long currentStorage = wallet.getStorageBytes() != null ? wallet.getStorageBytes() : 0L;

        // Check balance
        if (currentStorage < bytes) {
            throw new ClientException(ErrorCode.INSUFFICIENT_BALANCE,
                    "Insufficient storage capacity. current=%d, required=%d"
                            .formatted(currentStorage, bytes));
        }

        wallet.setStorageBytes(currentStorage - bytes);
        UserWallet savedWallet = userWalletRepository.save(wallet);

        createTransactionLog(savedWallet, WalletTransactionType.USAGE_STORAGE, ResourceType.STORAGE_BYTE,
                BigDecimal.valueOf(-bytes), null, "Storage used");
    }

    @Override
    @Transactional(readOnly = true)
    public WalletDto getWallet(Long companyId) {
        UserWallet wallet = getOrCreateWalletByCompany(companyId);
        return WalletDto.of(wallet);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<WalletTransactionDto> getTransactionHistory(Long companyId, Pageable pageable) {
        UserWallet wallet = getOrCreateWalletByCompany(companyId);
        Page<WalletTransaction> transactions = walletTransactionRepository
                .findByUserWalletIdOrderByCreatedAtDesc(wallet.getId(), pageable);
        return transactions.map(WalletTransactionDto::of);
    }

    @Override
    @Transactional(readOnly = true)
    public long getTotalUsedCreditMinutes(Long companyId) {
        BigDecimal sum = walletTransactionRepository.sumUsedCreditMinutesByCompanyId(companyId);
        return sum != null ? sum.longValue() : 0L;
    }

    /**
     * Gets or creates a wallet for a company.
     * 
     * <p>
     * This method retrieves the company's wallet if it exists, or creates a new one
     * with zero balance if it doesn't exist.
     * 
     * @param companyId ID of the company (must not be null)
     * @return UserWallet entity (never null)
     */
    private UserWallet getOrCreateWalletByCompany(Long companyId) {
        return userWalletRepository.findByCompanyId(companyId)
                .orElseGet(() -> userWalletRepository.save(newWallet(companyId)));
    }

    private UserWallet getWalletForMutation(Long companyId) {
        return userWalletRepository.findByCompanyId(companyId)
                .orElseGet(() -> newWallet(companyId));
    }

    private UserWallet newWallet(Long companyId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND,
                        "Company not found. companyId=%s".formatted(companyId)));

        return UserWallet.builder()
                .company(company)
                .creditBalance(0L)
                .storageBytes(0L)
                .storageExpiresAt(null)
                .build();
    }

    /**
     * Validates that a BigDecimal amount is positive.
     * 
     * @param amount    Amount to validate (must not be null, must be positive)
     * @param fieldName Name of the field for error message
     * @throws ClientException if amount is null or not positive
     */
    private void validatePositiveAmount(BigDecimal amount, String fieldName) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "%s must be positive. amount=%s".formatted(fieldName, amount));
        }
    }

    /**
     * Validates that a Long value is positive.
     * 
     * @param value     Value to validate (must not be null, must be positive)
     * @param fieldName Name of the field for error message
     * @throws ClientException if value is null or not positive
     */
    private void validatePositiveLong(Long value, String fieldName) {
        if (value == null || value <= 0) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "%s must be positive. value=%s".formatted(fieldName, value));
        }
    }

    /**
     * Creates and saves a wallet transaction log.
     * 
     * @param wallet          Wallet that the transaction belongs to
     * @param transactionType Type of transaction
     * @param resourceType    Type of resource affected
     * @param amount          Amount of change (positive for increases, negative for
     *                        decreases)
     * @param orderId         ID of the order that triggered this transaction
     *                        (nullable)
     * @param description     Human-readable description of the transaction
     */
    private void createTransactionLog(UserWallet wallet, WalletTransactionType transactionType,
            ResourceType resourceType, BigDecimal amount, Long orderId, String description) {
        WalletTransaction transaction = WalletTransaction.builder()
                .userWallet(wallet)
                .transactionType(transactionType)
                .resourceType(resourceType)
                .amount(amount)
                .orderId(orderId)
                .description(description)
                .build();
        walletTransactionRepository.save(transaction);
    }
}
