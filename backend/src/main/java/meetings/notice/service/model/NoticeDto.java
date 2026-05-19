package meetings.notice.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.notice.entity.Notice;
import meetings.notice.entity.NoticeAudience;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Service DTO representing a notice.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NoticeDto {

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

    public static NoticeDto of(Notice notice) {
        List<String> paragraphs = Arrays.stream(notice.getContent().split("\\R\\s*\\R"))
                .map(String::trim)
                .filter(paragraph -> !paragraph.isBlank())
                .toList();

        return NoticeDto.builder()
                .id(notice.getPublicId())
                .title(notice.getTitle())
                .summary(notice.getSummary())
                .content(paragraphs)
                .category(notice.getCategory().getCode())
                .categoryId(notice.getCategory().getId())
                .categoryLabel(notice.getCategory().getLabel())
                .audience(notice.getAudience())
                .isPinned(notice.getIsPinned())
                .isNew(notice.getIsNew())
                .publishedAt(notice.getPublishedAt())
                .createdAt(notice.getCreatedAt())
                .updatedAt(notice.getUpdatedAt())
                .build();
    }
}
