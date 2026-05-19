package meetings.support.repository;

import meetings.support.entity.SupportInquiry;
import meetings.support.entity.SupportInquiryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 1:1 문의 데이터 접근 리포지토리.
 *
 * <p>
 * 호출자/맥락: support 서비스 계층만 호출하며, 컨트롤러에서는 직접 접근하지 않는다.
 *
 * <p>
 * 아주 친절한 설명: Repository는 데이터베이스 조회와 저장을 맡는다. 사용자 ID 조건을 포함한 메서드는
 * 다른 사용자의 문의가 섞이지 않게 막는다. 정렬과 페이지 크기는 Pageable로 전달된다.
 */
@Repository
public interface SupportInquiryRepository extends JpaRepository<SupportInquiry, Long> {

    Page<SupportInquiry> findByUserId(Long userId, Pageable pageable);

    Optional<SupportInquiry> findByIdAndUserId(Long id, Long userId);

    long countByStatus(SupportInquiryStatus status);

    List<SupportInquiry> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(LocalDateTime start, LocalDateTime end);

    List<SupportInquiry> findByAnsweredAtGreaterThanEqualAndAnsweredAtLessThan(LocalDateTime start, LocalDateTime end);

    @EntityGraph(attributePaths = { "user" })
    List<SupportInquiry> findTop5ByStatusOrderByCreatedAtAsc(SupportInquiryStatus status);

    @EntityGraph(attributePaths = { "user" })
    List<SupportInquiry> findTop5ByOrderByCreatedAtDesc();
}
