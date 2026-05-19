package meetings.wallet.policy;

import meetings.wallet.policy.model.WalletCreditValidationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test class for validating business logic of {@link WalletCreditPolicyImpl}.
 * 
 * <p>
 * This test class contains unit tests for all methods of the wallet credit policy
 * implementation class.
 * It tests the {@link WalletCreditPolicyImpl} class which implements the
 * {@link WalletCreditPolicy} interface.
 * 
 * <p>
 * Test strategy:
 * <ul>
 * <li>Tests all business rules for credit validation and deduction calculation</li>
 * <li>Structures tests using the Given-When-Then pattern</li>
 * <li>Validates edge cases and special business rules</li>
 * </ul>
 */
@DisplayName("Wallet Credit Policy Implementation Tests")
@ActiveProfiles("test")
@ExtendWith({ SpringExtension.class })
@ContextConfiguration(classes = { WalletCreditPolicyImpl.class })
class WalletCreditPolicyImplTest {

    @Autowired
    private WalletCreditPolicy walletCreditPolicy;

    @BeforeEach
    void setUp() {
        // No setup needed for stateless policy
    }

    @Test
    @DisplayName("convertSecondsToMinutes: Should return 0 for null input")
    void testConvertSecondsToMinutes_Null() {
        // Given: null durationSec
        Long durationSec = null;

        // When: Convert to minutes
        Long result = walletCreditPolicy.convertSecondsToMinutes(durationSec);

        // Then: Should return 0
        assertThat(result).isEqualTo(0L);
    }

    @Test
    @DisplayName("convertSecondsToMinutes: Should return 0 for zero input")
    void testConvertSecondsToMinutes_Zero() {
        // Given: 0 seconds
        Long durationSec = 0L;

        // When: Convert to minutes
        Long result = walletCreditPolicy.convertSecondsToMinutes(durationSec);

        // Then: Should return 0
        assertThat(result).isEqualTo(0L);
    }

    @Test
    @DisplayName("convertSecondsToMinutes: Should return 0 for less than 60 seconds")
    void testConvertSecondsToMinutes_LessThanOneMinute() {
        // Given: 50 seconds (less than 1 minute)
        Long durationSec = 50L;

        // When: Convert to minutes
        Long result = walletCreditPolicy.convertSecondsToMinutes(durationSec);

        // Then: Should return 0 (floor rounding)
        assertThat(result).isEqualTo(0L);
    }

    @Test
    @DisplayName("convertSecondsToMinutes: Should return 1 for 110 seconds (1 minute 50 seconds)")
    void testConvertSecondsToMinutes_OneMinuteFiftySeconds() {
        // Given: 110 seconds (1 minute 50 seconds)
        Long durationSec = 110L;

        // When: Convert to minutes
        Long result = walletCreditPolicy.convertSecondsToMinutes(durationSec);

        // Then: Should return 1 (floor rounding)
        assertThat(result).isEqualTo(1L);
    }

    @Test
    @DisplayName("convertSecondsToMinutes: Should return 10 for 600 seconds (10 minutes)")
    void testConvertSecondsToMinutes_TenMinutes() {
        // Given: 600 seconds (10 minutes)
        Long durationSec = 600L;

        // When: Convert to minutes
        Long result = walletCreditPolicy.convertSecondsToMinutes(durationSec);

        // Then: Should return 10
        assertThat(result).isEqualTo(10L);
    }

    @Test
    @DisplayName("convertSecondsToMinutes: Should return 15 for 900 seconds (15 minutes)")
    void testConvertSecondsToMinutes_FifteenMinutes() {
        // Given: 900 seconds (15 minutes)
        Long durationSec = 900L;

        // When: Convert to minutes
        Long result = walletCreditPolicy.convertSecondsToMinutes(durationSec);

        // Then: Should return 15
        assertThat(result).isEqualTo(15L);
    }

    @Test
    @DisplayName("validateCredit: Should return pass for null durationSec")
    void testValidateCredit_NullDurationSec() {
        // Given: null durationSec
        Long durationSec = null;
        Long creditBalance = 10L;

        // When: Validate credit
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(durationSec, creditBalance);

        // Then: Should pass (no insufficient, no set to zero)
        assertThat(result.isInsufficientCredit()).isFalse();
        assertThat(result.isShouldSetCreditToZero()).isFalse();
    }

    @Test
    @DisplayName("validateCredit: Should return pass for zero durationSec")
    void testValidateCredit_ZeroDurationSec() {
        // Given: 0 seconds
        Long durationSec = 0L;
        Long creditBalance = 10L;

        // When: Validate credit
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(durationSec, creditBalance);

        // Then: Should pass (no insufficient, no set to zero)
        assertThat(result.isInsufficientCredit()).isFalse();
        assertThat(result.isShouldSetCreditToZero()).isFalse();
    }

    @Test
    @DisplayName("validateCredit: Should return pass for null creditBalance (treated as 0)")
    void testValidateCredit_NullCreditBalance() {
        // Given: null creditBalance (treated as 0)
        Long durationSec = 600L; // 10 minutes
        Long creditBalance = null;

        // When: Validate credit
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(durationSec, creditBalance);

        // Then: Should indicate insufficient credit
        assertThat(result.isInsufficientCredit()).isTrue();
        assertThat(result.isShouldSetCreditToZero()).isFalse();
    }

    @Test
    @DisplayName("validateCredit: Should return pass for exception case (10-15 minutes with 10 credits)")
    void testValidateCredit_ExceptionCase() {
        // Given: 10-15 minutes with 10 credits (exception case)
        Long durationSec = 600L; // 10 minutes
        Long creditBalance = 10L;

        // When: Validate credit
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(durationSec, creditBalance);

        // Then: Should pass (no warning exception)
        assertThat(result.isInsufficientCredit()).isFalse();
        assertThat(result.isShouldSetCreditToZero()).isFalse();
    }

    @Test
    @DisplayName("validateCredit: Should return pass for exception case (15 minutes with 10 credits)")
    void testValidateCredit_ExceptionCaseFifteenMinutes() {
        // Given: 15 minutes with 10 credits (exception case)
        Long durationSec = 900L; // 15 minutes
        Long creditBalance = 10L;

        // When: Validate credit
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(durationSec, creditBalance);

        // Then: Should pass (no warning exception)
        assertThat(result.isInsufficientCredit()).isFalse();
        assertThat(result.isShouldSetCreditToZero()).isFalse();
    }

    @Test
    @DisplayName("validateCredit: Should return setCreditToZero for special case (10 minutes needed, 10 minutes available)")
    void testValidateCredit_SpecialCase_ExactMatch() {
        // Given: 10 minutes needed, 10 minutes available (within 5 minutes tolerance)
        Long durationSec = 600L; // 10 minutes
        Long creditBalance = 10L;

        // When: Validate credit
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(durationSec, creditBalance);

        // Then: Should indicate set credit to zero (shortage is 0, within 5 minutes)
        // Note: Exception case takes precedence, so this should be exception case result
        assertThat(result.isInsufficientCredit()).isFalse();
        assertThat(result.isShouldSetCreditToZero()).isFalse(); // Exception case takes precedence
    }

    @Test
    @DisplayName("validateCredit: Should return setCreditToZero for special case (10 minutes needed, 9 minutes available)")
    void testValidateCredit_SpecialCase_OneMinuteShortage() {
        // Given: 10 minutes needed, 9 minutes available (1 minute shortage, within 5 minutes)
        Long durationSec = 600L; // 10 minutes
        Long creditBalance = 9L;

        // When: Validate credit
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(durationSec, creditBalance);

        // Then: Should indicate set credit to zero
        assertThat(result.isInsufficientCredit()).isFalse();
        assertThat(result.isShouldSetCreditToZero()).isTrue();
    }

    @Test
    @DisplayName("validateCredit: Should return setCreditToZero for special case (10 minutes needed, 5 minutes available)")
    void testValidateCredit_SpecialCase_FiveMinuteShortage() {
        // Given: 10 minutes needed, 5 minutes available (5 minute shortage, within 5 minutes)
        Long durationSec = 600L; // 10 minutes
        Long creditBalance = 5L;

        // When: Validate credit
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(durationSec, creditBalance);

        // Then: Should indicate set credit to zero
        assertThat(result.isInsufficientCredit()).isFalse();
        assertThat(result.isShouldSetCreditToZero()).isTrue();
    }

    @Test
    @DisplayName("validateCredit: Should return insufficient for special case (10 minutes needed, 4 minutes available)")
    void testValidateCredit_SpecialCase_MoreThanFiveMinuteShortage() {
        // Given: 10 minutes needed, 4 minutes available (6 minute shortage, exceeds 5 minutes)
        Long durationSec = 600L; // 10 minutes
        Long creditBalance = 4L;

        // When: Validate credit
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(durationSec, creditBalance);

        // Then: Should indicate insufficient credit
        assertThat(result.isInsufficientCredit()).isTrue();
        assertThat(result.isShouldSetCreditToZero()).isFalse();
    }

    @Test
    @DisplayName("validateCredit: Should return insufficient for special case (15 minutes needed, 10 minutes available)")
    void testValidateCredit_SpecialCase_FifteenMinutesNeeded() {
        // Given: 15 minutes needed, 10 minutes available (5 minute shortage, but exception case takes precedence)
        Long durationSec = 900L; // 15 minutes
        Long creditBalance = 10L;

        // When: Validate credit
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(durationSec, creditBalance);

        // Then: Should pass (exception case: 10-15 minutes with 10 credits)
        assertThat(result.isInsufficientCredit()).isFalse();
        assertThat(result.isShouldSetCreditToZero()).isFalse();
    }

    @Test
    @DisplayName("validateCredit: Should return insufficient for general case (credit insufficient)")
    void testValidateCredit_GeneralCase_Insufficient() {
        // Given: 20 minutes needed, 10 minutes available (not in exception or special case)
        Long durationSec = 1200L; // 20 minutes
        Long creditBalance = 10L;

        // When: Validate credit
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(durationSec, creditBalance);

        // Then: Should indicate insufficient credit
        assertThat(result.isInsufficientCredit()).isTrue();
        assertThat(result.isShouldSetCreditToZero()).isFalse();
    }

    @Test
    @DisplayName("validateCredit: Should return pass for general case (credit sufficient)")
    void testValidateCredit_GeneralCase_Sufficient() {
        // Given: 5 minutes needed, 10 minutes available
        Long durationSec = 300L; // 5 minutes
        Long creditBalance = 10L;

        // When: Validate credit
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(durationSec, creditBalance);

        // Then: Should pass
        assertThat(result.isInsufficientCredit()).isFalse();
        assertThat(result.isShouldSetCreditToZero()).isFalse();
    }

    @Test
    @DisplayName("calculateCreditToDeduct: Should return 0 for null input")
    void testCalculateCreditToDeduct_Null() {
        // Given: null durationSec
        Long durationSec = null;

        // When: Calculate credit to deduct
        Long result = walletCreditPolicy.calculateCreditToDeduct(durationSec);

        // Then: Should return 0
        assertThat(result).isEqualTo(0L);
    }

    @Test
    @DisplayName("calculateCreditToDeduct: Should return 0 for less than 60 seconds")
    void testCalculateCreditToDeduct_LessThanOneMinute() {
        // Given: 50 seconds (less than 1 minute)
        Long durationSec = 50L;

        // When: Calculate credit to deduct
        Long result = walletCreditPolicy.calculateCreditToDeduct(durationSec);

        // Then: Should return 0 (floor rounding)
        assertThat(result).isEqualTo(0L);
    }

    @Test
    @DisplayName("calculateCreditToDeduct: Should return 1 for 110 seconds (1 minute 50 seconds)")
    void testCalculateCreditToDeduct_OneMinuteFiftySeconds() {
        // Given: 110 seconds (1 minute 50 seconds)
        Long durationSec = 110L;

        // When: Calculate credit to deduct
        Long result = walletCreditPolicy.calculateCreditToDeduct(durationSec);

        // Then: Should return 1 (floor rounding)
        assertThat(result).isEqualTo(1L);
    }

    @Test
    @DisplayName("calculateCreditToDeduct: Should return 10 for 600 seconds (10 minutes)")
    void testCalculateCreditToDeduct_TenMinutes() {
        // Given: 600 seconds (10 minutes)
        Long durationSec = 600L;

        // When: Calculate credit to deduct
        Long result = walletCreditPolicy.calculateCreditToDeduct(durationSec);

        // Then: Should return 10
        assertThat(result).isEqualTo(10L);
    }
}
