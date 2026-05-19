package meetings.wallet.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import meetings.global.enums.ResourceType;
import meetings.global.event.OrderFulfilledEvent;
import meetings.wallet.service.WalletService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Event listener for OrderFulfilledEvent.
 * 
 * <p>
 * This listener handles OrderFulfilledEvent and grants resources to the
 * company's
 * wallet.
 * It uses @TransactionalEventListener to ensure the event is processed after
 * the order transaction is committed.
 * 
 * <p>
 * Processing flow:
 * <ul>
 * <li>Receives OrderFulfilledEvent after order transaction commits</li>
 * <li>Iterates through resources in the event</li>
 * <li>Calls WalletService to add credits or storage based on resource type</li>
 * <li>For STORAGE_BYTE, calculates expiration date (current time + 30
 * days)</li>
 * </ul>
 * 
 * <p>
 * Transaction behavior:
 * <ul>
 * <li>Runs in a separate transaction (REQUIRES_NEW) to ensure isolation</li>
 * <li>Executes asynchronously (@Async) to avoid blocking the order
 * processing</li>
 * <li>Processes after the order transaction commits (AFTER_COMMIT)</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WalletFulfillmentListener {

    private final WalletService walletService;

    /**
     * Handles OrderFulfilledEvent and grants resources to the company's wallet.
     * 
     * <p>
     * This method is called after the order transaction is committed.
     * It runs in a separate transaction to ensure consistency.
     * 
     * <p>
     * Resource processing:
     * <ul>
     * <li>CREDIT: Adds credit to wallet using addCredit</li>
     * <li>STORAGE_BYTE: Adds storage to wallet using addStorage with expiration
     * date</li>
     * </ul>
     * 
     * @param event OrderFulfilledEvent containing orderId, companyId, and resources
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Async
    public void handleOrderFulfilled(OrderFulfilledEvent event) {
        log.info("Processing OrderFulfilledEvent for orderId: {}, companyId: {}", event.getOrderId(),
                event.getCompanyId());

        try {
            for (OrderFulfilledEvent.OrderResource resource : event.getResources()) {
                if (resource.getResourceType() == ResourceType.CREDIT) {
                    // Add credit to wallet
                    walletService.addCredit(
                            event.getCompanyId(),
                            resource.getAmount(),
                            event.getOrderId(),
                            "Purchased %s credits".formatted(resource.getAmount()));
                    log.info("Added {} credits to wallet for companyId: {}", resource.getAmount(),
                            event.getCompanyId());
                } else if (resource.getResourceType() == ResourceType.STORAGE_BYTE) {
                    // Add storage to wallet with expiration date (30 days from now)
                    LocalDateTime expiresAt = LocalDateTime.now().plusDays(30);
                    walletService.addStorage(
                            event.getCompanyId(),
                            resource.getAmount(),
                            expiresAt,
                            event.getOrderId(),
                            "Purchased %s bytes storage (expires: %s)".formatted(resource.getAmount(), expiresAt));
                    log.info("Added {} bytes storage to wallet for companyId: {}, expiresAt: {}",
                            resource.getAmount(), event.getCompanyId(), expiresAt);
                }
            }

            log.info("Successfully processed OrderFulfilledEvent for orderId: {}", event.getOrderId());
        } catch (Exception e) {
            log.error("Failed to process OrderFulfilledEvent for orderId: {}", event.getOrderId(), e);
            // Note: In a production system, you might want to implement retry logic
            // or send a notification to administrators
            throw e;
        }
    }
}
