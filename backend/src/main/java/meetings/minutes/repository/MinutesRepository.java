package meetings.minutes.repository;

import meetings.minutes.entity.Minutes;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 회의록 본문(minutes) 영속 계층의 조회/저장 계약을 제공한다.
 *
 * <p>호출자/맥락: {@code MinutesServiceImpl}, {@code MinutesDocumentContextAssembler} 등에서
 * 회의록 조회와 삭제/수정 저장 시 사용한다.
 *
 * <p>책임:
 * <ul>
 *   <li>Spring Data JPA 기본 CRUD 기능 제공</li>
 *   <li>작성자/세션 기준 조회 제공</li>
 *   <li>문서 생성용 최신 minutes 선택 쿼리 제공</li>
 * </ul>
 *
 * <p>데이터 흐름: 서비스 계층 -> MinutesRepository -> minutes 테이블
 *
 * <p>부작용: 조회 메서드는 부작용이 없고, save/delete 계열은 DB 상태를 변경한다.
 *
 * <p>반환값: 조회 조건에 따라 List 또는 Optional로 결과 전달
 *
 * <p>아주 친절한 설명: 문서 생성은 세션 하나에 여러 minutes가 있을 수 있다는 전제를 가진다.
 * 그래서 "최신 minutes 1건"을 뽑는 전용 메서드가 필요하며, 이 규칙이 렌더링 일관성을 결정한다.
 */
@Repository
public interface MinutesRepository extends JpaRepository<Minutes, Long>, CustomMinutesRepository {

    /**
     * 특정 사용자가 작성한 모든 회의록을 조회한다.
     *
     * <p>호출자/맥락: 마이페이지/목록 화면에서 작성자 기준 필터에 사용된다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 작성자가 일치하는 회의록 목록, 없으면 빈 목록
     *
     * <p>아주 친절한 설명: 이 메서드는 권한 검증을 대신하지 않는다.
     * 서비스 계층에서 권한을 확인한 뒤, 조회 조건으로 userId를 넘기는 구조다.
     *
     * @param userId 작성자 사용자 ID
     * @return 작성자 기준 회의록 목록
     */
    List<Minutes> findByCreatedById(Long userId);

    /**
     * 특정 세션에 연결된 모든 회의록을 조회한다.
     *
     * <p>호출자/맥락: 세션 상세나 버전 비교 등에서 세션별 회의록 집합을 확인할 때 사용한다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 세션에 속한 회의록 목록, 없으면 빈 목록
     *
     * <p>아주 친절한 설명: 세션은 회의 단위이고 minutes는 생성 시점마다 늘어날 수 있다.
     * 따라서 sessionId 조회 결과는 보통 0건 또는 여러 건이 될 수 있다.
     *
     * @param sessionId 조회 대상 세션 ID
     * @return 세션에 연결된 회의록 목록
     */
    List<Minutes> findBySessionId(Long sessionId);

    /**
     * 세션에 속한 회의록 중 최신 1건을 조회한다.
     *
     * <p>호출자/맥락: 문서 생성 컨텍스트 조립기에서 렌더 기준 minutes를 선택할 때 사용한다.
     *
     * <p>데이터 흐름: sessionId 입력 -> updatedAt DESC, id DESC 정렬 -> 첫 번째 레코드 반환
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 최신 회의록이 있으면 Optional 값, 없으면 빈 Optional
     *
     * <p>아주 친절한 설명: updatedAt만으로 정렬하면 동률이 생길 수 있어 id를 2차 키로 사용한다.
     * 이 규칙을 고정해 두면 문서 생성 결과가 환경마다 달라지는 문제를 줄일 수 있다.
     *
     * @param sessionId 최신 회의록을 찾을 세션 ID
     * @return 최신 회의록 Optional
     */
    Optional<Minutes> findTopBySessionIdOrderByUpdatedAtDescIdDesc(Long sessionId);
}
