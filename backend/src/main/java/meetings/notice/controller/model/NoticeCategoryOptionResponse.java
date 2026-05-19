package meetings.notice.controller.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.notice.service.model.NoticeCategoryDto;

/**
 * Public response model for notice category filter options.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NoticeCategoryOptionResponse {

    private String code;
    private String label;
    private Integer displayOrder;
    private Boolean isActive;

    public static NoticeCategoryOptionResponse of(NoticeCategoryDto dto) {
        return NoticeCategoryOptionResponse.builder()
                .code(dto.getCode())
                .label(dto.getLabel())
                .displayOrder(dto.getDisplayOrder())
                .isActive(dto.getIsActive())
                .build();
    }
}
