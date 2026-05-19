package meetings.stt.repository;

import meetings.stt.entity.SttProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository interface for data access to STT provider entities.
 * 
 * <p>
 * This interface provides methods for querying, saving, and deleting STT provider
 * configuration data from the database.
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
 * <li>Example: {@code findBySttProviderAndIsActive} generates a query that searches
 * by the {@code stt_provider} and {@code is_active} columns</li>
 * </ul>
 * 
 * <p>
 * This repository is only used by the service layer and should not be used
 * directly in controllers.
 */
@Repository
public interface SttProviderRepository extends JpaRepository<SttProvider, Long> {

    /**
     * Finds an active STT provider by provider type.
     * 
     * <p>
     * This method finds a provider that matches the given provider type and is active.
     * Only one active provider should exist for each provider type.
     * 
     * @param sttProvider Provider type identifier (e.g., "weble", "google", "azure")
     *                    (must not be null)
     * @return Optional containing SttProvider if exists and is active, empty Optional otherwise
     */
    Optional<SttProvider> findBySttProviderAndIsActiveTrue(String sttProvider);
}
