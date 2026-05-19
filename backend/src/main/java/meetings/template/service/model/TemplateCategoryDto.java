package meetings.template.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.template.entity.TemplateCategory;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateCategoryDto {

    private Long id;
    private Long companyId;
    private String name;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static TemplateCategoryDto of(TemplateCategory category) {
        return TemplateCategoryDto.builder()
                .id(category.getId())
                .companyId(category.getCompany().getId())
                .name(category.getName())
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();
    }
}
