package meetings.wallet.policy.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Result of wallet credit validation.
 * 
 * <p>
 * This class represents the result of validating credit balance against
 * recording duration.
 * It contains information about whether credit is insufficient and whether
 * credit should be set to zero due to special cases.
 */
@Getter
@RequiredArgsConstructor
public class WalletCreditValidationResult {

    /**
     * Whether credit is insufficient (should warn user).
     */
    private final boolean insufficientCredit;

    /**
     * Whether credit should be set to 0 (special case: 10+ minutes within 5 minutes
     * tolerance).
     */
    private final boolean shouldSetCreditToZero;
}
