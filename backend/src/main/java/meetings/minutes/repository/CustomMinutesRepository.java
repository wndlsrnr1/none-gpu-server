package meetings.minutes.repository;

import meetings.minutes.entity.Minutes;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 동적 쿼리를 지원하는 Minutes 엔티티용 커스텀 리포지토리 인터페이스.
 * 
 * <p>
 * 맥락: Spring Data JPA의 메서드 명명 규칙이나 단순 @Query 어노테이션으로 표현하기 어려운 복잡한 필터링 및 검색 기능을 제공한다.
 * 서비스 계층에서 다양한 검색 조건(키워드, 날짜 범위 등)을 가진 목록 조회 시 호출된다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>다양한 필터 조건(회사 ID, 키워드, 기간, 부서 등)을 조합한 회의록 검색</li>
 *   <li>회사 소유권 검증을 포함한 ID 기반 회의록 조회</li>
 *   <li>특정 회사의 총 회의록 수 집계</li>
 * </ul>
 * 
 * <p>
 * 데이터 흐름: Service -> CustomMinutesRepository -> CustomMinutesRepositoryImpl -> DB
 * 
 * <p>
 * 구현 클래스: {@link CustomMinutesRepositoryImpl}
 */
public interface CustomMinutesRepository {

    /**
     * 필터, 검색어 및 페이지네이션을 적용하여 모든 회의록을 조회한다.
     * 
     * <p>
     * 맥락: 회의록 목록 화면에서 사용자가 설정한 다양한 필터 조건에 맞는 데이터를 조회할 때 사용된다.
     * 
     * <p>
     * 데이터 흐름: Controller -> Service -> Repository (CriteriaBuilder 동적 쿼리 생성) -> DB
     * 
     * <p>
     * 필터 동작:
     * <ul>
     * <li>companyId: 회사 소유권 검증을 위한 필수 필터</li>
     * <li>keyword: 제목, 요약, 전체 본문에서 대소문자 구분 없이 LIKE 검색 (OR 조건)</li>
     * <li>meetingAtFrom/To: 회의 일시 범위 필터</li>
     * <li>createdAtFrom/To: 생성 일시 범위 필터</li>
     * <li>updatedAtFrom/To: 수정 일시 범위 필터</li>
     * <li>departmentName: 부서명 정확히 일치 필터</li>
     * <li>templateName: 템플릿명 정확히 일치 필터</li>
     * <li>createdById: 작성자 ID 필터</li>
     * <li>categoryId: 현재 회사 템플릿의 카테고리 ID와 회의록 템플릿명 매칭 필터</li>
     * </ul>
     * 
     * @param companyId       회사 ID (필수, 소유권 검증용)
     * @param keyword         검색어 (제목/요약/본문 포함 여부 확인, 선택)
     * @param meetingAtFrom   회의 시작 일시 범위 (선택)
     * @param meetingAtTo     회의 종료 일시 범위 (선택)
     * @param createdAtFrom   생성 시작 일시 범위 (선택)
     * @param createdAtTo     생성 종료 일시 범위 (선택)
     * @param updatedAtFrom   수정 시작 일시 범위 (선택)
     * @param updatedAtTo     수정 종료 일시 범위 (선택)
     * @param departmentName  부서명 (선택)
     * @param templateName    템플릿명 (선택)
     * @param createdById     작성자 ID (선택)
     * @param categoryId      템플릿 카테고리 ID (선택)
     * @param pageable        페이지네이션 및 정렬 정보 (필수)
     * @return 필터 조건에 부합하는 회의록 페이지 객체
     */
    Page<Minutes> findAllWithFilters(
            Long companyId,
            String keyword,
            LocalDateTime meetingAtFrom,
            LocalDateTime meetingAtTo,
            LocalDateTime createdAtFrom,
            LocalDateTime createdAtTo,
            LocalDateTime updatedAtFrom,
            LocalDateTime updatedAtTo,
            String departmentName,
            String templateName,
            Long createdById,
            Long categoryId,
            Pageable pageable);

    /**
     * ID와 회사 ID로 회의록을 조회한다 (소유권 검증 포함).
     * 
     * <p>
     * 맥락: 회의록 상세 조회 시 요청한 회의록이 해당 회사 소속인지 검증하며 조회한다.
     * 
     * @param id        회의록 ID
     * @param companyId 회사 ID
     * @return 해당 회사의 회의록 정보 (Optional)
     */
    Optional<Minutes> findByIdAndCompanyId(Long id, Long companyId);

    /**
     * 특정 회사의 총 회의록 수를 집계한다.
     *
     * @param companyId 회사 ID
     * @return 회의록 총 개수
     */
    long countByCompanyId(Long companyId);
}
