package meetings.stt.repository;

import meetings.stt.entity.SessionStt;
import meetings.session.entity.Session;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository interface for data access to session STT entities.
 * 
 * <p>
 * This interface provides methods for querying, saving, and deleting session
 * STT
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
public interface SessionSttRepository extends JpaRepository<SessionStt, Long> {

    /**
     * Finds a session STT by session ID.
     * 
     * @param sessionId Session ID to search for (must not be null)
     * @return Optional containing SessionStt if exists, empty Optional otherwise
     */
    Optional<SessionStt> findBySessionId(Long sessionId);

    /**
     * Finds a session STT by session ID with segments and speakers loaded.
     * 
     * <p>
     * This method uses {@code @EntityGraph} to eagerly load segments to avoid N+1
     * query problems.
     * Speakers are loaded separately to avoid MultipleBagFetchException.
     * 
     * @param sessionId Session ID to search for (must not be null)
     * @return Optional containing SessionStt with segments and speakers if exists,
     *         empty Optional otherwise
     */
    @EntityGraph(attributePaths = { "segments" })
    Optional<SessionStt> findWithSegmentsAndSpeakersBySessionId(Long sessionId);

    /**
     * Finds a session STT by session entity.
     * 
     * @param session Session entity to search for (must not be null)
     * @return Optional containing SessionStt if exists, empty Optional otherwise
     */
    Optional<SessionStt> findBySession(Session session);
}
