package meetings.notice.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Service DTO for creating notice categories.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NoticeCategoryCreateRequestDto {

    private String code;
    private String label;
    private Integer displayOrder;
    private Boolean isActive;
}
