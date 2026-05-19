package meetings.admin.user.service.model;

import java.time.LocalDateTime;
import java.util.List;

public record AdminUserOverviewDto(
        LocalDateTime generatedAt,
        long newUserCount,
        long suspendedUserCount,
        List<AdminUserTrendPointDto> trends) {
}
