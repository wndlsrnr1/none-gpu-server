package meetings.admin.minutes.service.model;

import java.time.LocalDateTime;

public record AdminVendorAlertItemDto(
        Long id,
        String vendorName,
        String configAlias,
        boolean active,
        LocalDateTime updatedAt) {
}
