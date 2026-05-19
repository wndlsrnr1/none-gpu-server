package meetings.admin.credit.service;

import meetings.admin.credit.service.model.AdminCreditAccountDto;
import meetings.admin.credit.service.model.AdminCreditLogDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Service contract for administrator credit operations.
 */
public interface AdminCreditService {

    /**
     * Lists user credit accounts for administrator management.
     *
     * @param keyword  Email or username search keyword
     * @param pageable Pagination information
     * @return Page of administrator credit account DTOs
     */
    Page<AdminCreditAccountDto> listCreditAccounts(String keyword, Pageable pageable);

    /**
     * Retrieves the selected user's company credit account.
     *
     * @param userId Selected user ID
     * @return Administrator credit account DTO
     */
    AdminCreditAccountDto getCreditAccount(Long userId);

    /**
     * Retrieves credit and storage logs for the selected user's company wallet.
     *
     * @param userId   Selected user ID
     * @param pageable Pagination information
     * @return Page of administrator credit log DTOs
     */
    Page<AdminCreditLogDto> getCreditLogs(Long userId, Pageable pageable);

    /**
     * Adjusts company credit through the selected user's active membership.
     *
     * @param userId      Selected user ID
     * @param amount      Signed credit amount
     * @param description Administrator adjustment reason
     */
    void adjustCredit(Long userId, BigDecimal amount, String description);

    /**
     * Adjusts company storage through the selected user's active membership.
     *
     * @param userId      Selected user ID
     * @param amountBytes Signed storage amount in bytes
     * @param expiresAt   Storage expiration date to set, nullable
     * @param description Administrator adjustment reason
     */
    void adjustStorage(Long userId, BigDecimal amountBytes, LocalDateTime expiresAt, String description);
}
