package meetings.admin.credit.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.admin.credit.service.model.AdminCreditLogDto;
import meetings.global.enums.ResourceType;
import meetings.wallet.enums.WalletTransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response model for administrator credit log information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "관리자 크레딧 로그 응답")
public class AdminCreditLogResponse {

    @Schema(description = "거래 로그 ID", example = "1")
    private Long id;

    @Schema(description = "거래 유형", example = "ADMIN_CREDIT")
    private WalletTransactionType transactionType;

    @Schema(description = "리소스 유형", example = "CREDIT")
    private ResourceType resourceType;

    @Schema(description = "변경 수량", example = "300")
    private BigDecimal amount;

    @Schema(description = "관련 주문 ID", example = "101")
    private Long orderId;

    @Schema(description = "거래 설명", example = "운영 보정")
    private String description;

    @Schema(description = "생성 일시", example = "2026-05-11T09:00:00")
    private LocalDateTime createdAt;

    /**
     * Creates a response model from a service DTO.
     *
     * @param dto Administrator credit log DTO
     * @return Administrator credit log response
     */
    public static AdminCreditLogResponse of(AdminCreditLogDto dto) {
        return AdminCreditLogResponse.builder()
                .id(dto.getId())
                .transactionType(dto.getTransactionType())
                .resourceType(dto.getResourceType())
                .amount(dto.getAmount())
                .orderId(dto.getOrderId())
                .description(dto.getDescription())
                .createdAt(dto.getCreatedAt())
                .build();
    }
}
