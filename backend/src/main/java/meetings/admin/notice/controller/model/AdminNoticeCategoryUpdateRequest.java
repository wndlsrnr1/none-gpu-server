package meetings.admin.notice.controller.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.notice.service.model.NoticeCategoryUpdateRequestDto;

/**
 * Admin request model for notice category updates.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminNoticeCategoryUpdateRequest {

    @NotBlank
    @Size(max = 100)
    private String label;

    private Integer displayOrder;

    @NotNull
    private Boolean isActive;

    public NoticeCategoryUpdateRequestDto toDto() {
        return NoticeCategoryUpdateRequestDto.builder()
                .label(label)
                .displayOrder(displayOrder)
                .isActive(isActive)
                .build();
    }
}
