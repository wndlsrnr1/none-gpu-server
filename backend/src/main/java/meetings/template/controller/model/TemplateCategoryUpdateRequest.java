package meetings.template.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.template.service.model.TemplateCategoryUpdateRequestDto;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateCategoryUpdateRequest {

    @Schema(description = "수정할 카테고리명", example = "운영 회의", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Category name is required")
    private String name;

    public TemplateCategoryUpdateRequestDto toDto() {
        return TemplateCategoryUpdateRequestDto.builder()
                .name(name)
                .build();
    }
}
