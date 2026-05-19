package meetings.admin.credit.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.accounts.entity.Membership;
import meetings.accounts.entity.User;
import meetings.wallet.entity.UserWallet;

import java.time.LocalDateTime;

/**
 * Service DTO containing administrator credit account information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCreditAccountDto {

    private Long userId;

    private String email;

    private String username;

    private Long companyId;

    private String companyName;

    private Long creditBalance;

    private Long storageBytes;

    private LocalDateTime storageExpiresAt;

    private LocalDateTime walletUpdatedAt;

    /**
     * Creates a DTO from a user, active membership, and wallet.
     *
     * @param user       User selected in the admin credit domain
     * @param membership Active membership for the user, nullable for list rows
     * @param wallet     Company wallet, nullable when not created yet
     * @return Administrator credit account DTO
     */
    public static AdminCreditAccountDto of(User user, Membership membership, UserWallet wallet) {
        Long companyId = membership != null ? membership.getCompany().getId() : null;
        String companyName = membership != null ? membership.getCompany().getName() : null;

        return AdminCreditAccountDto.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .username(user.getUsername())
                .companyId(companyId)
                .companyName(companyName)
                .creditBalance(wallet != null ? wallet.getCreditBalance() : 0L)
                .storageBytes(wallet != null ? wallet.getStorageBytes() : 0L)
                .storageExpiresAt(wallet != null ? wallet.getStorageExpiresAt() : null)
                .walletUpdatedAt(wallet != null ? wallet.getUpdatedAt() : null)
                .build();
    }
}
