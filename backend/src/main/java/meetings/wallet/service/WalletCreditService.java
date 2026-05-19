package meetings.wallet.service;

/**
 * Service interface for wallet credit deduction operations.
 * 
 * <p>
 * This interface defines the contract for wallet credit deduction business
 * logic.
 * Following Effective Java Item 20 principle, it uses interfaces to separate
 * contract from implementation.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Credit deduction for session audio files</li>
 * <li>Transaction management (ensuring data consistency)</li>
 * </ul>
 * 
 * <p>
 * This interface is used by other domain services (e.g., MinutesService).
 * Implementation classes access the database through repositories.
 */
public interface WalletCreditService {

    /**
     * Deducts wallet credit for a session's audio file.
     * 
     * <p>
     * This method is called after minutes generation is completed successfully.
     * It retrieves the session's audio file and deducts credit based on the file's
     * duration.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>Credit is deducted in minutes (1 credit = 1 minute)</li>
     * <li>Duration is converted from seconds to minutes using floor rounding</li>
     * <li>If file or duration is not available, no deduction is performed</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>If an error occurs, the transaction is rolled back</li>
     * </ul>
     * 
     * @param sessionId Session ID (must not be null)
     * @param companyId Company ID (must not be null)
     * @throws meetings.common.exception.ClientException if session recording or
     *                                                   file
     *                                                   not found
     */
    void deductCreditForSession(Long sessionId, Long companyId);
}
