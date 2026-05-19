package meetings.notice.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.notice.entity.NoticeAudience;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service DTO for creating notices.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NoticeCreateRequestDto {

    private String publicId;
    private String title;
    private String summary;
    private List<String> content;
    private Long categoryId;
    private String category;
    private NoticeAudience audience;
    private Boolean isPinned;
    private Boolean isNew;
    private LocalDateTime publishedAt;
}
