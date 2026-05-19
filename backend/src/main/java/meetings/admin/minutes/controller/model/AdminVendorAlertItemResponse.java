package meetings.admin.minutes.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.minutes.service.model.AdminVendorAlertItemDto;

import java.time.LocalDateTime;

@Schema(description = "관리자 벤더 경고 항목 응답")
public record AdminVendorAlertItemResponse(
        Long id,
        String vendorName,
        String configAlias,
        boolean active,
        LocalDateTime updatedAt) {

    public static AdminVendorAlertItemResponse of(AdminVendorAlertItemDto dto) {
        return new AdminVendorAlertItemResponse(
                dto.id(),
                dto.vendorName(),
                dto.configAlias(),
                dto.active(),
                dto.updatedAt());
    }
}
