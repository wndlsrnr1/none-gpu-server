package meetings.admin.notice.controller.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Admin request model for deleting multiple notices.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminNoticeBulkDeleteRequest {

    @NotEmpty
    private List<@NotBlank String> ids;
}
