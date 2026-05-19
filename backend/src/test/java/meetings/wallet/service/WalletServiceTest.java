package meetings.wallet.service;

import meetings.accounts.entity.Company;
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
import static org.mockito.Mockito.*;

@DisplayName("Wallet Service Tests")
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { WalletServiceImpl.class })
class WalletServiceTest {

    @MockBean
    private UserWalletRepository userWalletRepository;

    @MockBean
    private WalletTransactionRepository walletTransactionRepository;

    @MockBean
    private meetings.accounts.repository.CompanyRepository companyRepository;

    @Autowired
    private WalletService walletService;

    private static final Long ORDER_ID = 1L;
    private Long companyId;
    private Company company;
    private UserWallet existingWallet;
    private BigDecimal creditAmount;
    private BigDecimal storageAmount;
    private Long storageBytes;

    @BeforeEach
    void setUp() {
        companyId = 100L;
        company = Company.builder()
                .name("Test Company")
                .build();
        company.setId(companyId);

        existingWallet = UserWallet.builder()
                .company(company)
                .creditBalance(5000L)
                .storageBytes(1073741824L) // 1GB
                .storageExpiresAt(null)
                .build();
        // Note: UserWallet does not have setId, setCreatedAt, setUpdatedAt methods
        // These fields are managed by JPA Auditing and will be set automatically when
        // saved

        creditAmount = new BigDecimal("1000.00");
        storageAmount = new BigDecimal("1073741824.00"); // 1GB
        storageBytes = 1073741824L;
    }

    @Test
    @DisplayName("addCredit: Should add credit to existing wallet")
    void testAddCredit_ExistingWallet() {
        // Given
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.of(existingWallet));
        when(userWalletRepository.save(any(UserWallet.class))).thenReturn(existingWallet);
        when(walletTransactionRepository.save(any(WalletTransaction.class))).thenAnswer(invocation -> {
            // Return the transaction as-is (JPA Auditing will handle createdAt in real scenario)
            return invocation.getArgument(0);
        });

        // When
        walletService.addCredit(companyId, creditAmount, ORDER_ID, "Test credit addition");

        // Then
        assertThat(existingWallet.getCreditBalance()).isEqualTo(6000L); // 5000 + 1000
        verify(userWalletRepository, times(1)).findByCompanyId(companyId);
        verify(userWalletRepository, times(1)).save(existingWallet);
        verify(walletTransactionRepository, times(1)).save(any(WalletTransaction.class));
    }

    @Test
    @DisplayName("addCredit: Should create wallet if not exists")
    void testAddCredit_CreateWallet() {
        // Given
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.empty());
        when(companyRepository.findById(companyId)).thenReturn(Optional.of(company));
        when(userWalletRepository.save(any(UserWallet.class))).thenAnswer(invocation -> {
            // Return the wallet as-is (JPA Auditing will handle createdAt/updatedAt in real
            // scenario)
            return invocation.getArgument(0);
        });
        when(walletTransactionRepository.save(any(WalletTransaction.class))).thenAnswer(invocation -> {
            // Return the transaction as-is (JPA Auditing will handle createdAt in real scenario)
            return invocation.getArgument(0);
        });

        // When
        walletService.addCredit(companyId, creditAmount, ORDER_ID, "Test credit addition");

        // Then
        verify(companyRepository, times(1)).findById(companyId);
        verify(userWalletRepository, times(1)).save(any(UserWallet.class));
        verify(walletTransactionRepository, times(1)).save(any(WalletTransaction.class));
    }

    @Test
    @DisplayName("addCredit: Should throw exception when amount is zero or negative")
    void testAddCredit_InvalidAmount() {
        // Given
        BigDecimal zeroAmount = BigDecimal.ZERO;
        BigDecimal negativeAmount = new BigDecimal("-100.00");

        // When & Then
        ClientException exception1 = assertThrows(ClientException.class,
                () -> walletService.addCredit(companyId, zeroAmount, null, null));
        assertThat(exception1.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);

        ClientException exception2 = assertThrows(ClientException.class,
                () -> walletService.addCredit(companyId, negativeAmount, null, null));
        assertThat(exception2.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);

        verify(userWalletRepository, never()).save(any());
    }

    @Test
    @DisplayName("addStorage: Should add storage to existing wallet")
    void testAddStorage_ExistingWallet() {
        // Given
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(30);
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.of(existingWallet));
        when(userWalletRepository.save(any(UserWallet.class))).thenReturn(existingWallet);
        when(walletTransactionRepository.save(any(WalletTransaction.class))).thenAnswer(invocation -> {
            // Return the transaction as-is (JPA Auditing will handle createdAt in real scenario)
            return invocation.getArgument(0);
        });

        // When
        walletService.addStorage(companyId, storageAmount, expiresAt, ORDER_ID, "Test storage addition");

        // Then
        assertThat(existingWallet.getStorageBytes()).isEqualTo(2147483648L); // 1GB + 1GB
        assertThat(existingWallet.getStorageExpiresAt()).isEqualTo(expiresAt);
        verify(userWalletRepository, times(1)).findByCompanyId(companyId);
        verify(userWalletRepository, times(1)).save(existingWallet);
        verify(walletTransactionRepository, times(1)).save(any(WalletTransaction.class));
    }

    @Test
    @DisplayName("addStorage: Should create wallet if not exists")
    void testAddStorage_CreateWallet() {
        // Given
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(30);
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.empty());
        when(companyRepository.findById(companyId)).thenReturn(Optional.of(company));
        when(userWalletRepository.save(any(UserWallet.class))).thenAnswer(invocation -> {
            // Return the wallet as-is (JPA Auditing will handle createdAt/updatedAt in real
            // scenario)
            return invocation.getArgument(0);
        });
        when(walletTransactionRepository.save(any(WalletTransaction.class))).thenAnswer(invocation -> {
            // Return the transaction as-is (JPA Auditing will handle createdAt in real scenario)
            return invocation.getArgument(0);
        });

        // When
        walletService.addStorage(companyId, storageAmount, expiresAt, ORDER_ID, "Test storage addition");

        // Then
        verify(companyRepository, times(1)).findById(companyId);
        verify(userWalletRepository, times(1)).save(any(UserWallet.class));
        verify(walletTransactionRepository, times(1)).save(any(WalletTransaction.class));
    }

    @Test
    @DisplayName("useCredit: Should deduct credit from wallet")
    void testUseCredit_Success() {
        // Given
        BigDecimal useAmount = new BigDecimal("500.00");
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.of(existingWallet));
        when(userWalletRepository.save(any(UserWallet.class))).thenReturn(existingWallet);
        when(walletTransactionRepository.save(any(WalletTransaction.class))).thenAnswer(invocation -> {
            // Return the transaction as-is (JPA Auditing will handle createdAt in real scenario)
            return invocation.getArgument(0);
        });

        // When
        walletService.useCredit(companyId, useAmount);

        // Then
        assertThat(existingWallet.getCreditBalance()).isEqualTo(4500L); // 5000 - 500
        verify(userWalletRepository, times(1)).findByCompanyId(companyId);
        verify(userWalletRepository, times(1)).save(existingWallet);
        verify(walletTransactionRepository, times(1)).save(any(WalletTransaction.class));
    }

    @Test
    @DisplayName("useCredit: Should throw exception when insufficient balance")
    void testUseCredit_InsufficientBalance() {
        // Given
        BigDecimal useAmount = new BigDecimal("10000.00"); // More than balance
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.of(existingWallet));

        // When & Then
        ClientException exception = assertThrows(ClientException.class,
                () -> walletService.useCredit(companyId, useAmount));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(exception.getMessage()).contains("Insufficient credit balance");
        verify(userWalletRepository, never()).save(any());
    }

    @Test
    @DisplayName("useStorage: Should deduct storage from wallet")
    void testUseStorage_Success() {
        // Given
        Long useBytes = 536870912L; // 512MB
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.of(existingWallet));
        when(userWalletRepository.save(any(UserWallet.class))).thenReturn(existingWallet);
        when(walletTransactionRepository.save(any(WalletTransaction.class))).thenAnswer(invocation -> {
            // Return the transaction as-is (JPA Auditing will handle createdAt in real scenario)
            return invocation.getArgument(0);
        });

        // When
        walletService.useStorage(companyId, useBytes);

        // Then
        assertThat(existingWallet.getStorageBytes()).isEqualTo(536870912L); // 1GB - 512MB
        verify(userWalletRepository, times(1)).findByCompanyId(companyId);
        verify(userWalletRepository, times(1)).save(existingWallet);
        verify(walletTransactionRepository, times(1)).save(any(WalletTransaction.class));
    }

    @Test
    @DisplayName("useStorage: Should throw exception when insufficient capacity")
    void testUseStorage_InsufficientCapacity() {
        // Given
        Long useBytes = 2147483648L; // 2GB, more than available
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.of(existingWallet));

        // When & Then
        ClientException exception = assertThrows(ClientException.class,
                () -> walletService.useStorage(companyId, useBytes));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(exception.getMessage()).contains("Insufficient storage capacity");
        verify(userWalletRepository, never()).save(any());
    }

    @Test
    @DisplayName("getWallet: Should return existing wallet")
    void testGetWallet_ExistingWallet() {
        // Given
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.of(existingWallet));

        // When
        WalletDto result = walletService.getWallet(companyId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getCompanyId()).isEqualTo(companyId);
        assertThat(result.getCreditBalance()).isEqualTo(5000L);
        assertThat(result.getStorageBytes()).isEqualTo(1073741824L);
        verify(userWalletRepository, times(1)).findByCompanyId(companyId);
    }

    @Test
    @DisplayName("getWallet: Should create wallet if not exists")
    void testGetWallet_CreateWallet() {
        // Given
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.empty());
        when(companyRepository.findById(companyId)).thenReturn(Optional.of(company));
        when(userWalletRepository.save(any(UserWallet.class))).thenAnswer(invocation -> {
            // Return the wallet as-is (JPA Auditing will handle createdAt/updatedAt in real
            // scenario)
            return invocation.getArgument(0);
        });

        // When
        WalletDto result = walletService.getWallet(companyId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getCompanyId()).isEqualTo(companyId);
        assertThat(result.getCreditBalance()).isEqualTo(0L);
        assertThat(result.getStorageBytes()).isEqualTo(0L);
        verify(companyRepository, times(1)).findById(companyId);
        verify(userWalletRepository, times(1)).save(any(UserWallet.class));
    }

    @Test
    @DisplayName("getTransactionHistory: Should return paginated transaction history")
    void testGetTransactionHistory_Success() {
        // Given
        Pageable pageable = PageRequest.of(0, 20);
        WalletTransaction transaction = WalletTransaction.builder()
                .userWallet(existingWallet)
                .transactionType(WalletTransactionType.PURCHASE)
                .resourceType(ResourceType.CREDIT)
                .amount(creditAmount)
                .orderId(ORDER_ID)
                .description("Test transaction")
                .build();
        // Note: WalletTransaction does not have setId, setCreatedAt methods
        // These fields are managed by JPA Auditing and will be set automatically when
        // saved

        Page<WalletTransaction> transactionPage = new PageImpl<>(List.of(transaction), pageable, 1);
        when(userWalletRepository.findByCompanyId(companyId)).thenReturn(Optional.of(existingWallet));
        // Note: existingWallet.getId() will be null, so the test accepts a nullable ID.
        // In real scenario, the wallet would have an ID after being saved
        when(walletTransactionRepository.findByUserWalletIdOrderByCreatedAtDesc(any(), eq(pageable)))
                .thenReturn(transactionPage);

        // When
        Page<WalletTransactionDto> result = walletService.getTransactionHistory(companyId, pageable);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getTransactionType()).isEqualTo(WalletTransactionType.PURCHASE);
        assertThat(result.getContent().get(0).getResourceType()).isEqualTo(ResourceType.CREDIT);
        verify(walletTransactionRepository, times(1))
                .findByUserWalletIdOrderByCreatedAtDesc(any(), eq(pageable));
    }
}
