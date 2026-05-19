package meetings.wallet.validator;

import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.wallet.policy.WalletCreditPolicy;
import meetings.wallet.policy.model.WalletCreditValidationResult;
import meetings.wallet.service.WalletService;
import meetings.wallet.service.model.WalletDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Validator component for wallet credit validation.
 * 
 * <p>
 * This class validates wallet credit balance against recording duration and
 * handles special cases.
 * Throws ClientException when validation fails.
 * 
 * <p>
 * Validation items:
 * <ul>
 * <li>Credit balance validation against recording duration</li>
 * <li>Special case handling (10+ minutes within 5 minutes tolerance)</li>
 * <li>Credit deduction for special cases</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class WalletCreditValidator {

    private final WalletService walletService;
    private final WalletCreditPolicy walletCreditPolicy;

    /**
     * Validates wallet credit balance against recording duration and handles
     * special cases.
     * 
     * <p>
     * This method checks if the company has sufficient credit for the recording
     * duration.
     * If credit is insufficient, throws a ClientException with a warning.
     * If special case applies (10+ minutes within 5 minutes tolerance), sets credit
     * to 0.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>If duration is 10-15 minutes and credit is 10: no warning
     * (exception)</li>
     * <li>If duration is 10+ minutes and within 5 minutes tolerance: set credit to
     * 0</li>
     * <li>Otherwise: warn if credit is insufficient</li>
     * </ul>
     * 
     * @param durationSec Recording duration in seconds (may be null)
     * @param companyId   Company ID (must not be null)
     * @throws ClientException if credit is insufficient (except for special cases)
     */
    public void validateAndHandleCredit(Long durationSec, Long companyId) {
        if (durationSec == null || durationSec <= 0) {
            return; // No validation needed for invalid duration
        }

        // Get current wallet balance
        WalletDto wallet = walletService.getWallet(companyId);
        Long creditBalance = wallet.getCreditBalance() != null ? wallet.getCreditBalance() : 0L;

        // Validate credit using policy
        WalletCreditValidationResult result = walletCreditPolicy.validateCredit(
                durationSec, creditBalance);

        // Handle special case: set credit to 0
        if (result.isShouldSetCreditToZero()) {
            Long currentCredit = creditBalance;
            if (currentCredit > 0) {
                walletService.useCredit(companyId, BigDecimal.valueOf(currentCredit));
            }
            return;
        }

        // Warn if credit is insufficient
        if (result.isInsufficientCredit()) {
            Long requiredMinutes = walletCreditPolicy.convertSecondsToMinutes(durationSec);
            throw new ClientException(ErrorCode.INSUFFICIENT_BALANCE,
                    "Insufficient credit balance. required=%d minutes, current=%d minutes"
                            .formatted(requiredMinutes, creditBalance));
        }
    }
}
