package meetings.notice.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.notice.entity.NoticeCategory;

import java.time.LocalDateTime;

/**
 * Service DTO representing a notice category.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NoticeCategoryDto {

    private Long id;
    private String code;
    private String label;
    private Integer displayOrder;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static NoticeCategoryDto of(NoticeCategory category) {
        return NoticeCategoryDto.builder()
                .id(category.getId())
                .code(category.getCode())
                .label(category.getLabel())
                .displayOrder(category.getDisplayOrder())
                .isActive(category.getIsActive())
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();
    }
}
