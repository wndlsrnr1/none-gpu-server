package meetings.template.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.template.service.model.TemplateCategoryDto;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateCategoryResponse {

    @Schema(description = "카테고리 ID", example = "1")
    private Long id;

    @Schema(description = "회사 ID", example = "1")
    private Long companyId;

    @Schema(description = "카테고리명", example = "마플회의록")
    private String name;

    @Schema(description = "생성 일시", example = "2026-04-22T10:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "수정 일시", example = "2026-04-22T10:30:00")
    private LocalDateTime updatedAt;

    public static TemplateCategoryResponse of(TemplateCategoryDto dto) {
        return TemplateCategoryResponse.builder()
                .id(dto.getId())
                .companyId(dto.getCompanyId())
                .name(dto.getName())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
    }
}
