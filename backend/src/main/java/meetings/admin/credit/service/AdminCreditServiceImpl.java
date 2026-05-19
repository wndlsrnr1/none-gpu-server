package meetings.admin.credit.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.MembershipStatus;
import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.CompanyRepository;
import meetings.accounts.repository.MembershipRepository;
import meetings.accounts.repository.UserRepository;
import meetings.admin.credit.service.model.AdminCreditAccountDto;
import meetings.admin.credit.service.model.AdminCreditLogDto;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.enums.ResourceType;
import meetings.wallet.entity.UserWallet;
import meetings.wallet.entity.WalletTransaction;
import meetings.wallet.enums.WalletTransactionType;
import meetings.wallet.repository.UserWalletRepository;
import meetings.wallet.repository.WalletTransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service implementation for administrator credit operations.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AdminCreditServiceImpl implements AdminCreditService {

    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final CompanyRepository companyRepository;
    private final UserWalletRepository userWalletRepository;
    private final WalletTransactionRepository walletTransactionRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<AdminCreditAccountDto> listCreditAccounts(String keyword, Pageable pageable) {
        Page<User> users = userRepository.findAllWithFilters(
                keyword,
                UserType.USER,
                null,
                null,
                null,
                null,
                null,
                pageable);

        return users.map(this::toListAccountDto);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminCreditAccountDto getCreditAccount(Long userId) {
        User user = getUser(userId);
        Membership membership = getActiveMembership(userId);
        UserWallet wallet = findWallet(membership.getCompany().getId()).orElse(null);
        return AdminCreditAccountDto.of(user, membership, wallet);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdminCreditLogDto> getCreditLogs(Long userId, Pageable pageable) {
        getUser(userId);
        Membership membership = getActiveMembership(userId);
        Optional<UserWallet> wallet = findWallet(membership.getCompany().getId());

        if (wallet.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, 0);
        }

        Page<WalletTransaction> transactions = walletTransactionRepository
                .findByUserWalletIdOrderByCreatedAtDesc(wallet.get().getId(), pageable);
        return transactions.map(AdminCreditLogDto::of);
    }

    @Override
    public void adjustCredit(Long userId, BigDecimal amount, String description) {
        validateNonZeroAmount(amount, "Credit adjustment amount");
        getUser(userId);

        Membership membership = getActiveMembership(userId);
        UserWallet wallet = getOrCreateWallet(membership.getCompany().getId());
        WalletTransactionType transactionType = applyCreditAdjustment(wallet, amount);

        UserWallet savedWallet = userWalletRepository.save(wallet);
        createTransactionLog(savedWallet, transactionType, ResourceType.CREDIT, amount, description);
    }

    @Override
    public void adjustStorage(Long userId, BigDecimal amountBytes, LocalDateTime expiresAt, String description) {
        validateNonZeroAmount(amountBytes, "Storage adjustment amount");
        getUser(userId);

        Membership membership = getActiveMembership(userId);
        UserWallet wallet = getOrCreateWallet(membership.getCompany().getId());
        WalletTransactionType transactionType = applyStorageAdjustment(wallet, amountBytes);

        if (expiresAt != null) {
            wallet.setStorageExpiresAt(expiresAt);
        }

        UserWallet savedWallet = userWalletRepository.save(wallet);
        createTransactionLog(savedWallet, transactionType, ResourceType.STORAGE_BYTE, amountBytes, description);
    }

    private AdminCreditAccountDto toListAccountDto(User user) {
        Optional<Membership> membership = membershipRepository.findFirstByUserIdAndStatus(
                user.getId(),
                MembershipStatus.ACTIVE);

        if (membership.isEmpty()) {
            return AdminCreditAccountDto.of(user, null, null);
        }

        UserWallet wallet = findWallet(membership.get().getCompany().getId()).orElse(null);
        return AdminCreditAccountDto.of(user, membership.get(), wallet);
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ClientException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "User not found. userId=%s".formatted(userId)));
    }

    private Membership getActiveMembership(Long userId) {
        return membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ClientException(ErrorCode.UNAUTHORIZED,
                        "User does not have an active membership. userId=%s".formatted(userId)));
    }

    private Optional<UserWallet> findWallet(Long companyId) {
        return userWalletRepository.findByCompanyId(companyId);
    }

    private UserWallet getOrCreateWallet(Long companyId) {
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

    private WalletTransactionType applyCreditAdjustment(UserWallet wallet, BigDecimal amount) {
        Long currentBalance = wallet.getCreditBalance() != null ? wallet.getCreditBalance() : 0L;
        Long adjustmentAmount = amount.longValue();

        if (amount.compareTo(BigDecimal.ZERO) > 0) {
            wallet.setCreditBalance(currentBalance + adjustmentAmount);
            return WalletTransactionType.ADMIN_CREDIT;
        }

        Long deductionAmount = amount.abs().longValue();
        if (currentBalance < deductionAmount) {
            throw new ClientException(ErrorCode.INSUFFICIENT_BALANCE,
                    "Insufficient credit balance. current=%d, required=%d"
                            .formatted(currentBalance, deductionAmount));
        }

        wallet.setCreditBalance(currentBalance - deductionAmount);
        return WalletTransactionType.ADMIN_DEBIT;
    }

    private WalletTransactionType applyStorageAdjustment(UserWallet wallet, BigDecimal amountBytes) {
        Long currentStorage = wallet.getStorageBytes() != null ? wallet.getStorageBytes() : 0L;
        Long adjustmentBytes = amountBytes.longValue();

        if (amountBytes.compareTo(BigDecimal.ZERO) > 0) {
            wallet.setStorageBytes(currentStorage + adjustmentBytes);
            return WalletTransactionType.ADMIN_CREDIT;
        }

        Long deductionBytes = amountBytes.abs().longValue();
        if (currentStorage < deductionBytes) {
            throw new ClientException(ErrorCode.INSUFFICIENT_BALANCE,
                    "Insufficient storage capacity. current=%d, required=%d"
                            .formatted(currentStorage, deductionBytes));
        }

        wallet.setStorageBytes(currentStorage - deductionBytes);
        return WalletTransactionType.ADMIN_DEBIT;
    }

    private void validateNonZeroAmount(BigDecimal amount, String fieldName) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) == 0) {
            throw new ClientException(ErrorCode.BAD_REQUEST,
                    "%s must not be zero. amount=%s".formatted(fieldName, amount));
        }
    }

    private void createTransactionLog(
            UserWallet wallet,
            WalletTransactionType transactionType,
            ResourceType resourceType,
            BigDecimal amount,
            String description) {
        WalletTransaction transaction = WalletTransaction.builder()
                .userWallet(wallet)
                .transactionType(transactionType)
                .resourceType(resourceType)
                .amount(amount)
                .orderId(null)
                .description(StringUtils.hasText(description) ? description : "관리자 크레딧 도메인 조정")
                .build();
        walletTransactionRepository.save(transaction);
    }
}
