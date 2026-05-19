package meetings.admin.credit.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.admin.credit.service.model.AdminCreditAccountDto;

import java.time.LocalDateTime;

/**
 * Response model for administrator credit account information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "관리자 크레딧 계정 응답")
public class AdminCreditAccountResponse {

    @Schema(description = "사용자 ID", example = "21")
    private Long userId;

    @Schema(description = "사용자 이메일", example = "user@example.com")
    private String email;

    @Schema(description = "사용자명", example = "홍길동")
    private String username;

    @Schema(description = "회사 ID", example = "100")
    private Long companyId;

    @Schema(description = "회사명", example = "IDEA 회의록")
    private String companyName;

    @Schema(description = "현재 크레딧 잔액", example = "500")
    private Long creditBalance;

    @Schema(description = "현재 저장 용량 잔액입니다. 바이트 단위입니다.", example = "1073741824")
    private Long storageBytes;

    @Schema(description = "저장 용량 만료 일시", example = "2026-07-01T00:00:00")
    private LocalDateTime storageExpiresAt;

    @Schema(description = "지갑 최종 갱신 일시", example = "2026-05-11T09:00:00")
    private LocalDateTime walletUpdatedAt;

    /**
     * Creates a response model from a service DTO.
     *
     * @param dto Administrator credit account DTO
     * @return Administrator credit account response
     */
    public static AdminCreditAccountResponse of(AdminCreditAccountDto dto) {
        return AdminCreditAccountResponse.builder()
                .userId(dto.getUserId())
                .email(dto.getEmail())
                .username(dto.getUsername())
                .companyId(dto.getCompanyId())
                .companyName(dto.getCompanyName())
                .creditBalance(dto.getCreditBalance())
                .storageBytes(dto.getStorageBytes())
                .storageExpiresAt(dto.getStorageExpiresAt())
                .walletUpdatedAt(dto.getWalletUpdatedAt())
                .build();
    }
}
