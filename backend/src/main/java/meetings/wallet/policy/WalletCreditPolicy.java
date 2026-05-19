package meetings.wallet.policy;

import meetings.wallet.policy.model.WalletCreditValidationResult;

/**
 * Policy interface for wallet credit validation and deduction calculations.
 * 
 * <p>
 * This interface defines the contract for:
 * <ul>
 * <li>Converting duration in seconds to minutes (with floor rounding)</li>
 * <li>Validating credit balance against recording duration</li>
 * <li>Calculating credit amount to deduct</li>
 * </ul>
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
 * 
 * <p>
 * Following Effective Java Item 20 principle, this interface separates
 * contract from implementation.
 */
public interface WalletCreditPolicy {

    /**
     * Converts duration in seconds to minutes using floor rounding.
     * 
     * <p>
     * Examples:
     * <ul>
     * <li>110 seconds (1 minute 50 seconds) = 1 minute</li>
     * <li>50 seconds = 0 minutes</li>
     * <li>600 seconds (10 minutes) = 10 minutes</li>
     * </ul>
     * 
     * @param durationSec Duration in seconds (may be null)
     * @return Duration in minutes (0 if durationSec is null or 0)
     */
    Long convertSecondsToMinutes(Long durationSec);

    /**
     * Validates credit balance against recording duration.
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
     * @param durationSec   Recording duration in seconds (may be null)
     * @param creditBalance Current credit balance in minutes (may be null, treated
     *                      as 0)
     * @return WalletCreditValidationResult indicating whether credit is
     *         insufficient and
     *         whether to set credit to 0
     */
    WalletCreditValidationResult validateCredit(Long durationSec, Long creditBalance);

    /**
     * Calculates credit amount to deduct from wallet.
     * 
     * <p>
     * This method converts duration in seconds to minutes using floor rounding.
     * Examples:
     * <ul>
     * <li>110 seconds (1 minute 50 seconds) = 1 minute</li>
     * <li>50 seconds = 0 minutes (no deduction)</li>
     * <li>600 seconds (10 minutes) = 10 minutes</li>
     * </ul>
     * 
     * @param durationSec Recording duration in seconds (may be null)
     * @return Credit amount to deduct in minutes (0 if durationSec is null or less
     *         than 60 seconds)
     */
    Long calculateCreditToDeduct(Long durationSec);
}
