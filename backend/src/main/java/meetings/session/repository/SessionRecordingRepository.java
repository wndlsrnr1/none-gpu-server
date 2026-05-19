package meetings.session.repository;

import meetings.session.entity.SessionRecording;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 세션 녹음(SessionRecording) 엔티티에 대한 데이터 액세스 리포지토리.
 *
 * <p>
 * 맥락: DB의 session_recordings 테이블과 매핑되어 녹음 시간, 상태, 파일 연관 관계 정보를 조회 및 저장.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>세션 ID를 통한 녹음 정보 조회</li>
 *   <li>N+1 문제 방지를 위한 JOIN FETCH 쿼리 제공 (findBySessionIdWithFile)</li>
 *   <li>기본적인 CRUD 작업 수행</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service -> SessionRecordingRepository -> DB
 *
 * <p>
 * 부작용: DB I/O 발생
 *
 * Repository interface for data access to session recording entities.
 * 
 * <p>
 * This interface provides methods for querying, saving, and deleting session
 * recording data from the database.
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
 * Method naming conventions:
 * <ul>
 * <li>Methods starting with {@code findBy} are automatically converted to
 * queries by Spring Data JPA</li>
 * <li>Field names in method names are case-sensitive and use camelCase</li>
 * <li>Example: {@code findBySessionId} generates a query that searches by the
 * {@code session_id} column</li>
 * </ul>
 * 
 * <p>
 * This repository is only used by the service layer and should not be used
 * directly in controllers.
 */
@Repository
public interface SessionRecordingRepository extends JpaRepository<SessionRecording, Long> {

    /**
     * Finds a session recording by session ID.
     * 
     * @param sessionId Session ID to search for (must not be null)
     * @return Optional containing SessionRecording if exists, empty Optional otherwise
     */
    Optional<SessionRecording> findBySessionId(Long sessionId);

    /**
     * Finds a session recording by session ID with file eagerly loaded.
     * 
     * <p>
     * This method uses JOIN FETCH to avoid N+1 query problems and prevent
     * deadlocks when accessing the file entity within a transaction.
     * 
     * @param sessionId Session ID to search for (must not be null)
     * @return Optional containing SessionRecording with File if exists, empty Optional otherwise
     */
    @Query("SELECT sr FROM SessionRecording sr LEFT JOIN FETCH sr.file WHERE sr.session.id = :sessionId")
    Optional<SessionRecording> findBySessionIdWithFile(@Param("sessionId") Long sessionId);

    @Query("""
            SELECT sr
            FROM SessionRecording sr
            LEFT JOIN FETCH sr.file
            LEFT JOIN FETCH sr.streamFile
            WHERE sr.session.id = :sessionId
            """)
    Optional<SessionRecording> findBySessionIdWithSources(@Param("sessionId") Long sessionId);
}
