package meetings.stt.repository;

import meetings.stt.entity.SttSpeaker;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for data access to STT speaker entities.
 * 
 * <p>
 * This interface provides methods for querying, saving, and deleting STT speaker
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
 * <li>Example: {@code findBySessionSttId} generates a query that searches by the
 * {@code session_stt_id} column</li>
 * </ul>
 * 
 * <p>
 * This repository is only used by the service layer and should not be used
 * directly in controllers.
 */
@Repository
public interface SttSpeakerRepository extends JpaRepository<SttSpeaker, Long> {

    /**
     * Finds all speakers by session STT ID.
     * 
     * @param sessionSttId Session STT ID to search for (must not be null)
     * @return List of SttSpeaker entities (empty list if no speakers exist)
     */
    List<SttSpeaker> findBySessionSttId(Long sessionSttId);

    /**
     * Deletes all speakers by session STT ID.
     * 
     * <p>
     * This method is used when updating STT data to remove existing speakers
     * before creating new ones.
     * 
     * @param sessionSttId Session STT ID to delete speakers for (must not be null)
     */
    void deleteBySessionSttId(Long sessionSttId);
}
