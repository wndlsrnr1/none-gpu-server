package meetings.admin.notice.controller.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.notice.service.model.NoticeCategoryCreateRequestDto;

/**
 * Admin request model for notice category creation.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminNoticeCategoryCreateRequest {

    @NotBlank
    @Size(max = 30)
    private String code;

    @NotBlank
    @Size(max = 100)
    private String label;

    private Integer displayOrder;

    private Boolean isActive;

    public NoticeCategoryCreateRequestDto toDto() {
        return NoticeCategoryCreateRequestDto.builder()
                .code(code)
                .label(label)
                .displayOrder(displayOrder)
                .isActive(isActive)
                .build();
    }
}
