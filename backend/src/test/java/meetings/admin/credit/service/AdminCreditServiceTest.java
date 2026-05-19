package meetings.admin.credit.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test class for validating administrator credit domain use cases.
 *
 * <p>
 * This test verifies that admin credit operations are separated from the user-facing wallet service.
 * It focuses on company resolution through the selected user's active membership, current balance reads,
 * adjustment side effects, and audit log retrieval.
 */
@DisplayName("Admin Credit Service Tests")
@ActiveProfiles("test")
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = { AdminCreditServiceImpl.class })
class AdminCreditServiceTest {

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private MembershipRepository membershipRepository;

    @MockBean
    private CompanyRepository companyRepository;

    @MockBean
    private UserWalletRepository userWalletRepository;

    @MockBean
    private WalletTransactionRepository walletTransactionRepository;

    @Autowired
    private AdminCreditService adminCreditService;

    private Long userId;
    private Long companyId;
    private User user;
    private Company company;
    private Membership membership;
    private UserWallet wallet;

    @BeforeEach
    void setUp() {
        userId = 21L;
        companyId = 100L;

        user = User.builder()
                .email("user@example.com")
                .username("홍길동")
                .password("encodedPassword")
                .type(UserType.USER)
                .isActive(true)
                .build();
        user.setId(userId);

        company = Company.builder()
                .name("IDEA 회의록")
                .build();
        company.setId(companyId);

        membership = Membership.builder()
                .user(user)
                .company(company)
                .status(MembershipStatus.ACTIVE)
                .build();

        wallet = UserWallet.builder()
                .company(company)
                .creditBalance(500L)
                .storageBytes(1073741824L)
                .storageExpiresAt(LocalDateTime.of(2026, 6, 1, 0, 0))
                .build();
    }

    @Test
    @DisplayName("listCreditAccounts: Should show user company wallet balance")
    void listCreditAccountsShowsCompanyWalletBalance() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<User> userPage = new PageImpl<>(List.of(user), pageable, 1);

        when(userRepository.findAllWithFilters("user", UserType.USER, null, null, null, null, null, pageable))
                .thenReturn(userPage);
        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.of(wallet));

        Page<AdminCreditAccountDto> result = adminCreditService.listCreditAccounts("user", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        AdminCreditAccountDto account = result.getContent().get(0);
        assertThat(account.getUserId()).isEqualTo(userId);
        assertThat(account.getCompanyId()).isEqualTo(companyId);
        assertThat(account.getCompanyName()).isEqualTo("IDEA 회의록");
        assertThat(account.getCreditBalance()).isEqualTo(500L);
        assertThat(account.getStorageBytes()).isEqualTo(1073741824L);
    }

    @Test
    @DisplayName("adjustCredit: Should update company credit and write admin log")
    void adjustCreditUpdatesCompanyCreditAndWritesAdminLog() {
        BigDecimal amount = new BigDecimal("300");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.of(wallet));
        when(userWalletRepository.save(wallet)).thenReturn(wallet);
        when(walletTransactionRepository.save(any(WalletTransaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        adminCreditService.adjustCredit(userId, amount, "운영 보정");

        assertThat(wallet.getCreditBalance()).isEqualTo(800L);
        verify(walletTransactionRepository, times(1)).save(any(WalletTransaction.class));
    }

    @Test
    @DisplayName("adjustStorage: Should update company storage and expiration")
    void adjustStorageUpdatesCompanyStorageAndExpiration() {
        BigDecimal amountBytes = new BigDecimal("1073741824");
        LocalDateTime expiresAt = LocalDateTime.of(2026, 7, 1, 0, 0);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.of(wallet));
        when(userWalletRepository.save(wallet)).thenReturn(wallet);
        when(walletTransactionRepository.save(any(WalletTransaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        adminCreditService.adjustStorage(userId, amountBytes, expiresAt, "프로모션 지급");

        assertThat(wallet.getStorageBytes()).isEqualTo(2147483648L);
        assertThat(wallet.getStorageExpiresAt()).isEqualTo(expiresAt);
        verify(walletTransactionRepository, times(1)).save(any(WalletTransaction.class));
    }

    @Test
    @DisplayName("getCreditLogs: Should return company wallet transaction logs")
    void getCreditLogsReturnsCompanyWalletTransactionLogs() {
        Pageable pageable = PageRequest.of(0, 10);
        WalletTransaction transaction = WalletTransaction.builder()
                .userWallet(wallet)
                .transactionType(WalletTransactionType.ADMIN_CREDIT)
                .resourceType(ResourceType.CREDIT)
                .amount(new BigDecimal("300"))
                .orderId(null)
                .description("운영 보정")
                .build();
        Page<WalletTransaction> transactionPage = new PageImpl<>(List.of(transaction), pageable, 1);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(membership));
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.of(wallet));
        when(walletTransactionRepository.findByUserWalletIdOrderByCreatedAtDesc(any(), eq(pageable)))
                .thenReturn(transactionPage);

        Page<AdminCreditLogDto> result = adminCreditService.getCreditLogs(userId, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getTransactionType()).isEqualTo(WalletTransactionType.ADMIN_CREDIT);
        assertThat(result.getContent().get(0).getResourceType()).isEqualTo(ResourceType.CREDIT);
    }

    @Test
    @DisplayName("adjustCredit: Should reject users without active company membership")
    void adjustCreditRejectsUserWithoutActiveCompanyMembership() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(membershipRepository.findFirstByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.empty());

        ClientException exception = assertThrows(ClientException.class,
                () -> adminCreditService.adjustCredit(userId, new BigDecimal("300"), "운영 보정"));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
        verify(userWalletRepository, never()).save(any());
        verify(walletTransactionRepository, never()).save(any());
    }
}
