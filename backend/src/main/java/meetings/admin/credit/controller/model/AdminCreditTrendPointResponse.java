package meetings.admin.credit.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import meetings.admin.credit.service.model.AdminCreditTrendPointDto;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "관리자 크레딧 일별 추이 응답")
public record AdminCreditTrendPointResponse(
        LocalDate date,
        BigDecimal purchasedCredit,
        BigDecimal usedCredit,
        BigDecimal adminAdjustedCredit) {

    public static AdminCreditTrendPointResponse of(AdminCreditTrendPointDto dto) {
        return new AdminCreditTrendPointResponse(
                dto.date(),
                dto.purchasedCredit(),
                dto.usedCredit(),
                dto.adminAdjustedCredit());
    }
}
