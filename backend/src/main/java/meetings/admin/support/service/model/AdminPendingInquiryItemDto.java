package meetings.admin.support.service.model;

import java.time.LocalDateTime;

public record AdminPendingInquiryItemDto(
        Long id,
        String title,
        String userEmail,
        LocalDateTime createdAt) {
}
