package meetings.notice.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Service DTO for updating notice categories.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NoticeCategoryUpdateRequestDto {

    private String label;
    private Integer displayOrder;
    private Boolean isActive;
}
