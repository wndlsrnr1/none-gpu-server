package meetings.admin.minutes.service.model;

import java.time.LocalDate;

public record AdminProcessingTrendPointDto(
        LocalDate date,
        long succeededCount,
        long failedCount) {
}
