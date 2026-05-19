package meetings.admin.user.service.model;

import java.time.LocalDate;

public record AdminUserTrendPointDto(
        LocalDate date,
        long newUserCount) {
}
