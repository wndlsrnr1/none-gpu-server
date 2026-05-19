package meetings.admin.credit.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Request model for administrator credit adjustments.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "관리자 크레딧 조정 요청")
public class AdminCreditAdjustmentRequest {

    @NotNull(message = "Amount must not be null")
    @Schema(description = "조정할 크레딧 수량입니다. 양수는 증가, 음수는 차감입니다.", example = "300", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal amount;

    @NotBlank(message = "Description must not be blank")
    @Schema(description = "조정 사유입니다.", example = "운영 보정", requiredMode = Schema.RequiredMode.REQUIRED)
    private String description;
}
