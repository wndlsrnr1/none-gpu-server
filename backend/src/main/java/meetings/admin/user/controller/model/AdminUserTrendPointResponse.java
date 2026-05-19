package meetings.admin.user.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.user.service.model.AdminUserTrendPointDto;

import java.time.LocalDate;

@Schema(description = "관리자 사용자 일별 추이 응답")
public record AdminUserTrendPointResponse(
        LocalDate date,
        long newUserCount) {

    public static AdminUserTrendPointResponse of(AdminUserTrendPointDto dto) {
        return new AdminUserTrendPointResponse(dto.date(), dto.newUserCount());
    }
}
