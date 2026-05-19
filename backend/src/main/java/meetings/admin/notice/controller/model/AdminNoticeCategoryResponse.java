package meetings.admin.notice.controller.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.notice.service.model.NoticeCategoryDto;

import java.time.LocalDateTime;

/**
 * Admin response model for notice categories.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminNoticeCategoryResponse {

    private Long id;
    private String code;
    private String label;
    private Integer displayOrder;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static AdminNoticeCategoryResponse of(NoticeCategoryDto dto) {
        return AdminNoticeCategoryResponse.builder()
                .id(dto.getId())
                .code(dto.getCode())
                .label(dto.getLabel())
                .displayOrder(dto.getDisplayOrder())
                .isActive(dto.getIsActive())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
    }
}
