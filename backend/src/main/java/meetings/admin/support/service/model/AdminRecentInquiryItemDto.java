package meetings.admin.support.service.model;

import meetings.support.entity.SupportInquiryStatus;

import java.time.LocalDateTime;

public record AdminRecentInquiryItemDto(
        Long id,
        String title,
        String userEmail,
        SupportInquiryStatus status,
        LocalDateTime createdAt) {
}
