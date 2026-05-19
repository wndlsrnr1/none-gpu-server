package meetings.wallet.validator;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.wallet.policy.WalletCreditPolicy;
import meetings.wallet.policy.model.WalletCreditValidationResult;
import meetings.wallet.service.WalletService;
import meetings.wallet.service.model.WalletDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Test class for validating business logic of {@link WalletCreditValidator}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the wallet credit validator
 * component.
 * It tests the {@link WalletCreditValidator} class which validates wallet credit
 * balance against recording duration.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Uses Mock objects to test without real dependencies</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates both success cases and exception cases</li>
 * </ul>
 */
@DisplayName("Wallet Credit Validator Tests")
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { WalletCreditValidator.class })
class WalletCreditValidatorTest {

    @MockBean
    private WalletService walletService;

    @MockBean
    private WalletCreditPolicy walletCreditPolicy;

    @Autowired
    private WalletCreditValidator walletCreditValidator;

    private Long companyId;
    private WalletDto walletDto;

    @BeforeEach
    void setUp() {
        companyId = 100L;
        walletDto = WalletDto.builder()
                .id(1L)
                .companyId(companyId)
                .creditBalance(10L)
                .storageBytes(1073741824L)
                .build();
    }

    @Test
    @DisplayName("validateAndHandleCredit: Should skip validation for null durationSec")
    void testValidateAndHandleCredit_NullDurationSec() {
        // Given: null durationSec
        Long durationSec = null;

        // When: Validate credit
        walletCreditValidator.validateAndHandleCredit(durationSec, companyId);

        // Then: Should skip validation (no WalletService calls)
        verify(walletService, never()).getWallet(any());
        verify(walletService, never()).useCredit(any(), any());
        verify(walletCreditPolicy, never()).validateCredit(any(), any());
    }

    @Test
    @DisplayName("validateAndHandleCredit: Should skip validation for zero durationSec")
    void testValidateAndHandleCredit_ZeroDurationSec() {
        // Given: 0 seconds
        Long durationSec = 0L;

        // When: Validate credit
        walletCreditValidator.validateAndHandleCredit(durationSec, companyId);

        // Then: Should skip validation (no WalletService calls)
        verify(walletService, never()).getWallet(any());
        verify(walletService, never()).useCredit(any(), any());
        verify(walletCreditPolicy, never()).validateCredit(any(), any());
    }

    @Test
    @DisplayName("validateAndHandleCredit: Should pass for sufficient credit")
    void testValidateAndHandleCredit_SufficientCredit() {
        // Given: Sufficient credit (5 minutes needed, 10 minutes available)
        Long durationSec = 300L; // 5 minutes
        WalletCreditValidationResult validationResult = new WalletCreditValidationResult(false, false);

        when(walletService.getWallet(companyId)).thenReturn(walletDto);
        when(walletCreditPolicy.validateCredit(durationSec, walletDto.getCreditBalance()))
                .thenReturn(validationResult);

        // When: Validate credit
        walletCreditValidator.validateAndHandleCredit(durationSec, companyId);

        // Then: Should pass without exception, no credit deduction
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletCreditPolicy, times(1)).validateCredit(durationSec, walletDto.getCreditBalance());
        verify(walletService, never()).useCredit(any(), any());
    }

    @Test
    @DisplayName("validateAndHandleCredit: Should throw exception for insufficient credit")
    void testValidateAndHandleCredit_InsufficientCredit() {
        // Given: Insufficient credit (20 minutes needed, 10 minutes available)
        Long durationSec = 1200L; // 20 minutes
        WalletCreditValidationResult validationResult = new WalletCreditValidationResult(true, false);

        when(walletService.getWallet(companyId)).thenReturn(walletDto);
        when(walletCreditPolicy.validateCredit(durationSec, walletDto.getCreditBalance()))
                .thenReturn(validationResult);
        when(walletCreditPolicy.convertSecondsToMinutes(durationSec)).thenReturn(20L);

        // When/Then: Should throw INSUFFICIENT_BALANCE exception
        ClientException exception = assertThrows(ClientException.class,
                () -> walletCreditValidator.validateAndHandleCredit(durationSec, companyId));

        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(exception.getMessage()).contains("Insufficient credit balance");
        assertThat(exception.getMessage()).contains("required=20 minutes");
        assertThat(exception.getMessage()).contains("current=10 minutes");

        verify(walletService, times(1)).getWallet(companyId);
        verify(walletCreditPolicy, times(1)).validateCredit(durationSec, walletDto.getCreditBalance());
        verify(walletService, never()).useCredit(any(), any());
    }

    @Test
    @DisplayName("validateAndHandleCredit: Should pass for exception case (10-15 minutes with 10 credits)")
    void testValidateAndHandleCredit_ExceptionCase() {
        // Given: Exception case (10-15 minutes with 10 credits)
        Long durationSec = 600L; // 10 minutes
        WalletCreditValidationResult validationResult = new WalletCreditValidationResult(false, false);

        when(walletService.getWallet(companyId)).thenReturn(walletDto);
        when(walletCreditPolicy.validateCredit(durationSec, walletDto.getCreditBalance()))
                .thenReturn(validationResult);

        // When: Validate credit
        walletCreditValidator.validateAndHandleCredit(durationSec, companyId);

        // Then: Should pass without exception, no credit deduction
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletCreditPolicy, times(1)).validateCredit(durationSec, walletDto.getCreditBalance());
        verify(walletService, never()).useCredit(any(), any());
    }

    @Test
    @DisplayName("validateAndHandleCredit: Should set credit to zero for special case (10 minutes needed, 9 minutes available)")
    void testValidateAndHandleCredit_SpecialCase_SetCreditToZero() {
        // Given: Special case (10 minutes needed, 9 minutes available - within 5 minutes tolerance)
        Long durationSec = 600L; // 10 minutes
        WalletCreditValidationResult validationResult = new WalletCreditValidationResult(false, true);

        when(walletService.getWallet(companyId)).thenReturn(walletDto);
        when(walletCreditPolicy.validateCredit(durationSec, walletDto.getCreditBalance()))
                .thenReturn(validationResult);

        // When: Validate credit
        walletCreditValidator.validateAndHandleCredit(durationSec, companyId);

        // Then: Should set credit to zero
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletCreditPolicy, times(1)).validateCredit(durationSec, walletDto.getCreditBalance());
        verify(walletService, times(1)).useCredit(eq(companyId), eq(BigDecimal.valueOf(10L)));
    }

    @Test
    @DisplayName("validateAndHandleCredit: Should not call useCredit when credit is already zero in special case")
    void testValidateAndHandleCredit_SpecialCase_ZeroCredit() {
        // Given: Special case but credit is already 0
        Long durationSec = 600L; // 10 minutes
        WalletDto zeroWallet = WalletDto.builder()
                .id(1L)
                .companyId(companyId)
                .creditBalance(0L)
                .storageBytes(1073741824L)
                .build();
        WalletCreditValidationResult validationResult = new WalletCreditValidationResult(false, true);

        when(walletService.getWallet(companyId)).thenReturn(zeroWallet);
        when(walletCreditPolicy.validateCredit(durationSec, zeroWallet.getCreditBalance()))
                .thenReturn(validationResult);

        // When: Validate credit
        walletCreditValidator.validateAndHandleCredit(durationSec, companyId);

        // Then: Should not call useCredit (credit is already 0)
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletCreditPolicy, times(1)).validateCredit(durationSec, zeroWallet.getCreditBalance());
        verify(walletService, never()).useCredit(any(), any());
    }

    @Test
    @DisplayName("validateAndHandleCredit: Should handle null creditBalance from wallet")
    void testValidateAndHandleCredit_NullCreditBalance() {
        // Given: Wallet with null creditBalance
        Long durationSec = 300L; // 5 minutes
        WalletDto nullCreditWallet = WalletDto.builder()
                .id(1L)
                .companyId(companyId)
                .creditBalance(null)
                .storageBytes(1073741824L)
                .build();
        WalletCreditValidationResult validationResult = new WalletCreditValidationResult(false, false);

        when(walletService.getWallet(companyId)).thenReturn(nullCreditWallet);
        when(walletCreditPolicy.validateCredit(durationSec, 0L))
                .thenReturn(validationResult);

        // When: Validate credit
        walletCreditValidator.validateAndHandleCredit(durationSec, companyId);

        // Then: Should handle null creditBalance (treated as 0)
        verify(walletService, times(1)).getWallet(companyId);
        verify(walletCreditPolicy, times(1)).validateCredit(durationSec, 0L);
        verify(walletService, never()).useCredit(any(), any());
    }
}
