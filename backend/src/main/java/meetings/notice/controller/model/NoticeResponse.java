package meetings.notice.controller.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.notice.entity.NoticeAudience;
import meetings.notice.service.model.NoticeDto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Notice response model used by public and admin notice APIs.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NoticeResponse {

    private String id;
    private String title;
    private String summary;
    private List<String> content;
    private String category;
    private Long categoryId;
    private String categoryLabel;
    private NoticeAudience audience;
    private Boolean isPinned;
    private Boolean isNew;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static NoticeResponse of(NoticeDto dto) {
        return NoticeResponse.builder()
                .id(dto.getId())
                .title(dto.getTitle())
                .summary(dto.getSummary())
                .content(dto.getContent())
                .category(dto.getCategory())
                .categoryId(dto.getCategoryId())
                .categoryLabel(dto.getCategoryLabel())
                .audience(dto.getAudience())
                .isPinned(dto.getIsPinned())
                .isNew(dto.getIsNew())
                .publishedAt(dto.getPublishedAt())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
    }
}
