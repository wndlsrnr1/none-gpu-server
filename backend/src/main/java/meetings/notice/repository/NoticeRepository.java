package meetings.notice.repository;

import meetings.notice.entity.Notice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repository for notice persistence.
 */
@Repository
public interface NoticeRepository extends JpaRepository<Notice, Long>, CustomNoticeRepository {

    Optional<Notice> findByPublicId(String publicId);

    boolean existsByPublicId(String publicId);

    List<Notice> findAllByPublicIdIn(Collection<String> publicIds);
}
