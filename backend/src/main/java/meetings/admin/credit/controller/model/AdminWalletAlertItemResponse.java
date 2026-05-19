package meetings.admin.credit.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.credit.service.model.AdminWalletAlertItemDto;

import java.time.LocalDateTime;

@Schema(description = "관리자 지갑 경고 항목 응답")
public record AdminWalletAlertItemResponse(
        Long companyId,
        String companyName,
        Long creditBalance,
        Long storageBytes,
        LocalDateTime storageExpiresAt,
        String reason) {

    public static AdminWalletAlertItemResponse of(AdminWalletAlertItemDto dto) {
        return new AdminWalletAlertItemResponse(
                dto.companyId(),
                dto.companyName(),
                dto.creditBalance(),
                dto.storageBytes(),
                dto.storageExpiresAt(),
                dto.reason());
    }
}
