package meetings.notice.repository;

import meetings.notice.entity.Notice;
import meetings.notice.entity.NoticeAudience;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Set;

/**
 * Custom notice queries for filtered and paginated notice lists.
 */
public interface CustomNoticeRepository {

    Page<Notice> findAllForPublic(
            String category,
            String keyword,
            Set<NoticeAudience> visibleAudiences,
            Pageable pageable);

    Page<Notice> findAllForAdmin(
            String category,
            NoticeAudience audience,
            String keyword,
            Boolean isPinned,
            Pageable pageable);
}
