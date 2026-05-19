package meetings.admin.credit.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Request model for administrator storage adjustments.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "관리자 저장 용량 조정 요청")
public class AdminStorageAdjustmentRequest {

    @NotNull(message = "Amount bytes must not be null")
    @Schema(description = "조정할 저장 용량입니다. 바이트 단위이며 양수는 증가, 음수는 차감입니다.", example = "1073741824", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal amountBytes;

    @Schema(description = "저장 용량 만료 일시입니다. 값을 보내지 않으면 기존 만료일을 유지합니다.", example = "2026-07-01T00:00:00")
    private LocalDateTime expiresAt;

    @NotBlank(message = "Description must not be blank")
    @Schema(description = "조정 사유입니다.", example = "프로모션 지급", requiredMode = Schema.RequiredMode.REQUIRED)
    private String description;
}
