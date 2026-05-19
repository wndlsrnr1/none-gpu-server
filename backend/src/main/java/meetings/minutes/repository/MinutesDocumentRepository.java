package meetings.minutes.repository;

import meetings.minutes.entity.MinutesDocument;
import meetings.minutes.entity.MinutesDocumentFormat;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 세션 문서 메타데이터 영속 조회를 담당하는 리포지토리다.
 *
 * <p>호출자/맥락: {@code MinutesDocumentServiceImpl}과 {@code MinutesServiceImpl.delete}에서
 * 생성 문서 조회/정리 시 사용한다.
 *
 * <p>책임:
 * <ul>
 *   <li>세션+포맷 유니크 키 기반 단건 조회</li>
 *   <li>특정 minutes에 연결된 생성 문서 목록 조회</li>
 * </ul>
 *
 * <p>데이터 흐름: 서비스 계층 -> 리포지토리 메서드 -> minutes_documents 조회 결과 반환
 *
 * <p>부작용: 조회 메서드 자체는 부작용 없음
 *
 * <p>반환값: Optional/List로 조회 결과를 전달
 *
 * <p>아주 친절한 설명: 이 리포지토리는 "문서 파일 자체"를 다루지 않고 문서 메타데이터만 다룬다.
 * 실제 파일 바이트 정리/교체는 storage 도메인 서비스가 담당하고, 여기서는 어떤 파일 ID가 연결됐는지
 * 찾는 역할에 집중한다.
 */
@Repository
public interface MinutesDocumentRepository extends JpaRepository<MinutesDocument, Long> {

    interface SessionDocumentSizeProjection {
        Long getSessionId();

        Long getSizeBytes();
    }

    /**
     * 세션 ID와 포맷으로 생성 문서 메타데이터를 조회한다.
     *
     * <p>호출자/맥락: 재생성 시 덮어쓰기 대상 확인, 조회 API 결과 반환 시 사용한다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 존재하면 문서 메타데이터, 없으면 빈 Optional
     *
     * <p>아주 친절한 설명: 이 조회는 세션+포맷 유일성 제약을 전제로 한다.
     * 따라서 결과가 있다면 최대 한 건이며, 없을 수 있으므로 Optional로 감싼다.
     *
     * @param sessionId 조회 대상 세션 ID (null 불가)
     * @param format 조회 대상 문서 포맷 (null 불가)
     * @return 세션+포맷에 대응하는 문서 메타데이터 Optional
     */
    Optional<MinutesDocument> findBySessionIdAndFormat(Long sessionId, MinutesDocumentFormat format);

    @Query("""
            select md
            from MinutesDocument md
            join fetch md.file f
            where md.sessionId = :sessionId
              and md.format = :format
              and f.status = meetings.storage.entity.FileStatus.AVAILABLE
            """)
    Optional<MinutesDocument> findAvailableBySessionIdAndFormat(
            @Param("sessionId") Long sessionId,
            @Param("format") MinutesDocumentFormat format
    );

    @Query("""
            select md.sessionId as sessionId, coalesce(sum(md.file.sizeBytes), 0) as sizeBytes
            from MinutesDocument md
            where md.sessionId in :sessionIds
              and md.file.status = meetings.storage.entity.FileStatus.AVAILABLE
            group by md.sessionId
            """)
    List<SessionDocumentSizeProjection> sumAvailableSizeBytesBySessionIds(
            @Param("sessionIds") Collection<Long> sessionIds
    );

    /**
     * 세션+포맷 문서를 배타 잠금으로 조회한다.
     *
     * <p>호출자/맥락: 동일 문서 슬롯에 대한 동시 재생성 충돌을 줄이기 위해
     * 문서 저장 직전 경로에서 사용한다.
     *
     * @param sessionId 세션 ID
     * @param format 문서 포맷
     * @return 잠금 조회 결과
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select md from MinutesDocument md where md.sessionId = :sessionId and md.format = :format")
    Optional<MinutesDocument> findBySessionIdAndFormatForUpdate(
            @Param("sessionId") Long sessionId,
            @Param("format") MinutesDocumentFormat format
    );

    /**
     * 특정 회의록 ID에 연결된 생성 문서 메타데이터 목록을 조회한다.
     *
     * <p>호출자/맥락: {@code MinutesServiceImpl.delete}에서 회의록 삭제 전 연관 문서 정리에 사용한다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 조건에 맞는 문서 목록, 없으면 빈 목록
     *
     * <p>아주 친절한 설명: 세션은 같아도 minutes 버전이 달라질 수 있어서,
     * 삭제 시점에는 minutesId 기준으로 연결 문서를 다시 찾는 절차가 필요하다.
     *
     * @param minutesId 생성 문서가 참조하는 회의록 ID
     * @return 해당 회의록에 연결된 문서 메타데이터 목록
     */
    List<MinutesDocument> findAllByMinutesId(Long minutesId);
}
