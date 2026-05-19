package meetings.admin.notice.controller.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.notice.entity.NoticeAudience;
import meetings.notice.service.model.NoticeUpdateRequestDto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Admin request model for notice updates.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminNoticeUpdateRequest {

    @NotBlank
    @Size(max = 255)
    private String title;

    @NotBlank
    @Size(max = 500)
    private String summary;

    @NotEmpty
    private List<@NotBlank String> content;

    private Long categoryId;

    @Size(max = 30)
    private String category;

    @NotNull
    private NoticeAudience audience;

    @NotNull
    private Boolean isPinned;

    @NotNull
    private Boolean isNew;

    private LocalDateTime publishedAt;

    public NoticeUpdateRequestDto toDto() {
        return NoticeUpdateRequestDto.builder()
                .title(title)
                .summary(summary)
                .content(content)
                .categoryId(categoryId)
                .category(category)
                .audience(audience)
                .isPinned(isPinned)
                .isNew(isNew)
                .publishedAt(publishedAt)
                .build();
    }
}
