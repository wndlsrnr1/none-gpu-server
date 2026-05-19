package meetings.admin.credit.service.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AdminCreditTrendPointDto(
        LocalDate date,
        BigDecimal purchasedCredit,
        BigDecimal usedCredit,
        BigDecimal adminAdjustedCredit) {
}
