package meetings.admin.credit.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.credit.service.model.AdminCreditOverviewDto;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "관리자 크레딧 운영 요약 응답")
public record AdminCreditOverviewResponse(
        LocalDateTime generatedAt,
        long lowCreditWalletCount,
        long storageExpiringWalletCount,
        List<AdminCreditTrendPointResponse> trends,
        List<AdminWalletAlertItemResponse> walletAlerts) {

    public static AdminCreditOverviewResponse of(AdminCreditOverviewDto dto) {
        return new AdminCreditOverviewResponse(
                dto.generatedAt(),
                dto.lowCreditWalletCount(),
                dto.storageExpiringWalletCount(),
                dto.trends().stream().map(AdminCreditTrendPointResponse::of).toList(),
                dto.walletAlerts().stream().map(AdminWalletAlertItemResponse::of).toList());
    }
}
