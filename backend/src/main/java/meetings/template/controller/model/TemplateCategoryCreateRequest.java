package meetings.template.controller.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.template.service.model.TemplateCategoryCreateRequestDto;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateCategoryCreateRequest {

    @Schema(description = "카테고리명", example = "마플회의록", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Category name is required")
    private String name;

    public TemplateCategoryCreateRequestDto toDto() {
        return TemplateCategoryCreateRequestDto.builder()
                .name(name)
                .build();
    }
}
