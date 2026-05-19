package meetings.admin.notice.controller.model;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Admin request model for notice category display order updates.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminNoticeCategoryDisplayOrderRequest {

    @NotEmpty
    private List<Long> categoryIds;
}
