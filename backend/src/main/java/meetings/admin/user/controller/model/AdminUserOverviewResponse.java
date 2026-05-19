package meetings.admin.user.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.user.service.model.AdminUserOverviewDto;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "관리자 사용자 운영 요약 응답")
public record AdminUserOverviewResponse(
        LocalDateTime generatedAt,
        long newUserCount,
        long suspendedUserCount,
        List<AdminUserTrendPointResponse> trends) {

    public static AdminUserOverviewResponse of(AdminUserOverviewDto dto) {
        return new AdminUserOverviewResponse(
                dto.generatedAt(),
                dto.newUserCount(),
                dto.suspendedUserCount(),
                dto.trends().stream().map(AdminUserTrendPointResponse::of).toList());
    }
}
