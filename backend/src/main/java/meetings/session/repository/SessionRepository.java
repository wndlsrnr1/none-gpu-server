package meetings.session.repository;

import meetings.session.entity.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 세션(Session) 엔티티에 대한 데이터 액세스 리포지토리.
 *
 * <p>
 * 맥락: DB의 sessions 테이블과 매핑되어 세션의 마스터 데이터를 관리.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>세션 식별자(ID) 기반 단건 조회</li>
 *   <li>회사별 세션 개수 카운트</li>
 *   <li>세션 생성, 수정, 삭제를 위한 영속성 계층 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> SessionRepository -> DB
 *
 * <p>
 * 부작용: DB I/O 발생
 *
 * Repository interface for data access to session entities.
 * 
 * <p>
 * This interface provides methods for querying, saving, and deleting session
 * data from the database.
 * 
 * <p>
 * Repository layer responsibilities:
 * <ul>
 * <li>Executing database queries</li>
 * <li>Converting between entity objects and database records</li>
 * <li>Providing basic CRUD (Create, Read, Update, Delete) operations</li>
 * </ul>
 * 
 * <p>
 * Inheriting from {@code JpaRepository} automatically provides basic database
 * operation methods:
 * <ul>
 * <li>{@code save()}: Save or update entity</li>
 * <li>{@code findById()}: Find entity by ID</li>
 * <li>{@code delete()}: Delete entity</li>
 * <li>{@code findAll()}: Find all entities</li>
 * </ul>
 * 
 * <p>
 * This repository is only used by the service layer and should not be used
 * directly in controllers.
 */
@Repository
public interface SessionRepository extends JpaRepository<Session, Long> {

    /**
     * Finds a session by ID.
     * 
     * @param id Session ID to search for (must not be null)
     * @return Optional containing Session if exists, empty Optional otherwise
     */
    Optional<Session> findById(Long id);

    boolean existsByIdAndCompany_Id(Long id, Long companyId);

    List<Session> findByCreatedByIdOrderByCreatedAtDescIdDesc(Long createdById);

    List<Session> findByCompanyIdOrderByCreatedAtDescIdDesc(Long companyId);

    @Query("""
            select distinct session
            from Session session
            join fetch session.createdBy createdBy
            join fetch session.company company
            where session.id in :sessionIds
            """)
    List<Session> findByIdInWithCreatedByAndCompany(@Param("sessionIds") List<Long> sessionIds);

    /**
     * Counts sessions for a company.
     *
     * @param companyId Company ID (must not be null)
     * @return Number of sessions
     */
    long countByCompanyId(Long companyId);
}
