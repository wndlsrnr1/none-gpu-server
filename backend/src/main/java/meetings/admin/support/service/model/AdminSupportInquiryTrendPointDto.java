package meetings.admin.support.service.model;

import java.time.LocalDate;

public record AdminSupportInquiryTrendPointDto(
        LocalDate date,
        long createdCount,
        long answeredCount) {
}
