package meetings.wallet.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.global.event.UserSignedUpEvent;
import meetings.wallet.service.WalletService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;

/**
 * Event listener for UserSignedUpEvent.
 * 
 * <p>
 * This listener handles UserSignedUpEvent and grants a welcome bonus to the
 * newly created company's wallet.
 * It uses @TransactionalEventListener to ensure the event is processed after
 * the signup transaction is committed.
 * 
 * <p>
 * Processing flow:
 * <ul>
 * <li>Receives UserSignedUpEvent after signup transaction commits</li>
 * <li>Creates a wallet for the company (if it doesn't exist)</li>
 * <li>Adds 300 credits as a welcome bonus</li>
 * </ul>
 * 
 * <p>
 * Transaction behavior:
 * <ul>
 * <li>Runs in a separate transaction (REQUIRES_NEW) to ensure isolation</li>
 * <li>Executes asynchronously (@Async) to avoid blocking the signup
 * process</li>
 * <li>Processes after the signup transaction commits (AFTER_COMMIT)</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserSignupListener {

    private final WalletService walletService;

    /**
     * Welcome bonus amount granted to new users.
     */
    private static final BigDecimal WELCOME_BONUS_AMOUNT = BigDecimal.valueOf(300);

    /**
     * Handles UserSignedUpEvent and grants a welcome bonus to the company's
     * wallet.
     * 
     * <p>
     * This method is called after the signup transaction is committed.
     * It runs in a separate transaction to ensure consistency.
     * 
     * <p>
     * Processing:
     * <ul>
     * <li>Wallet is automatically created if it doesn't exist (handled by
     * WalletService.addCredit)</li>
     * <li>300 credits are added as a welcome bonus</li>
     * <li>Transaction log is created for audit purposes</li>
     * </ul>
     * 
     * @param event UserSignedUpEvent containing userId and companyId
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Async
    public void handleUserSignedUp(UserSignedUpEvent event) {
        log.info("Processing UserSignedUpEvent for userId: {}, companyId: {}", event.getUserId(),
                event.getCompanyId());

        try {
            // Add welcome bonus to wallet
            // Note: orderId is null for welcome bonus (not from a purchase)
            walletService.addCredit(
                    event.getCompanyId(),
                    WELCOME_BONUS_AMOUNT,
                    null,
                    "Welcome Bonus");

            log.info("Successfully granted {} credits welcome bonus to companyId: {}",
                    WELCOME_BONUS_AMOUNT, event.getCompanyId());
        } catch (Exception e) {
            log.error("Failed to process UserSignedUpEvent for userId: {}, companyId: {}",
                    event.getUserId(), event.getCompanyId(), e);
            // Note: In a production system, you might want to implement retry logic
            // or send a notification to administrators
            throw e;
        }
    }
}
