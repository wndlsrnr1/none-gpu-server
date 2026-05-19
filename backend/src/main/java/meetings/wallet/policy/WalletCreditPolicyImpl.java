package meetings.wallet.policy;

import meetings.wallet.policy.model.WalletCreditValidationResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Implementation of {@link WalletCreditPolicy}.
 * 
 * <p>
 * This class provides the actual implementation of wallet credit validation
 * and deduction calculation logic.
 * 
 * <p>
 * Business rules:
 * <ul>
 * <li>1 credit = 1 minute of recording</li>
 * <li>Duration conversion: 1 minute 50 seconds = 1 minute, 50 seconds = 0
 * minutes (floor)</li>
 * <li>Exception: 10-15 minutes with 10 credits = no warning</li>
 * <li>Special case: 10+ minutes within 5 minutes tolerance = set credit to
 * 0</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class WalletCreditPolicyImpl implements WalletCreditPolicy {

    private static final long SECONDS_PER_MINUTE = 60L;
    private static final long MIN_DURATION_FOR_SPECIAL_CASE = 10L * SECONDS_PER_MINUTE; // 10 minutes
    private static final long MAX_DURATION_FOR_EXCEPTION = 15L * SECONDS_PER_MINUTE; // 15 minutes
    private static final long TOLERANCE_SECONDS = 5L * SECONDS_PER_MINUTE; // 5 minutes
    private static final long EXCEPTION_CREDIT_AMOUNT = 10L;

    @Override
    public Long convertSecondsToMinutes(Long durationSec) {
        if (durationSec == null || durationSec <= 0) {
            return 0L;
        }
        return durationSec / SECONDS_PER_MINUTE;
    }

    @Override
    public WalletCreditValidationResult validateCredit(Long durationSec, Long creditBalance) {
        if (durationSec == null || durationSec <= 0) {
            return new WalletCreditValidationResult(false, false);
        }

        Long credit = creditBalance != null ? creditBalance : 0L;
        Long durationMinutes = convertSecondsToMinutes(durationSec);

        // Exception: 10-15 minutes with 10 credits = no warning
        if (durationSec >= MIN_DURATION_FOR_SPECIAL_CASE
                && durationSec <= MAX_DURATION_FOR_EXCEPTION
                && credit == EXCEPTION_CREDIT_AMOUNT) {
            return new WalletCreditValidationResult(false, false);
        }

        // Special case: 10+ minutes within 5 minutes tolerance = set credit to 0
        // If duration is 10+ minutes and credit shortage is within 5 minutes, set
        // credit to 0
        if (durationSec >= MIN_DURATION_FOR_SPECIAL_CASE) {
            Long requiredMinutes = durationMinutes;
            Long actualMinutes = credit;
            Long shortage = requiredMinutes - actualMinutes;

            // If shortage is within 5 minutes (0 <= shortage <= 5 minutes)
            if (shortage >= 0 && shortage <= convertSecondsToMinutes(TOLERANCE_SECONDS)) {
                return new WalletCreditValidationResult(false, true);
            }
        }

        // Default: warn if credit is insufficient
        boolean insufficient = durationMinutes > credit;
        return new WalletCreditValidationResult(insufficient, false);
    }

    @Override
    public Long calculateCreditToDeduct(Long durationSec) {
        return convertSecondsToMinutes(durationSec);
    }
}
