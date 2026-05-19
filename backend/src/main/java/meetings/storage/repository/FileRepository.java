package meetings.storage.repository;

import meetings.storage.entity.File;
import meetings.storage.entity.FileStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for data access to file entities.
 * 
 * <p>
 * This interface provides methods for querying, saving, and deleting file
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
public interface FileRepository extends JpaRepository<File, Long>, CustomFileRepository {

    /**
     * Finds a file by its file path.
     * 
     * <p>
     * This method receives a file path and retrieves the file with that path.
     * This method is primarily used for internal validation purposes.
     * 
     * <p>
     * Query behavior:
     * <ul>
     * <li>Queries records where the {@code file_path} column matches the given
     * path</li>
     * <li>Returns result as a {@link File} entity object</li>
     * </ul>
     * 
     * <p>
     * Return value:
     * <ul>
     * <li>Returns an {@link Optional} containing the file if it exists</li>
     * <li>Returns an empty {@link Optional} if the file does not exist</li>
     * </ul>
     * 
     * <p>
     * Reasons for using {@link Optional}:
     * <ul>
     * <li>Explicitly expresses absence of value instead of null</li>
     * <li>Enables safe null checking</li>
     * <li>Improves code readability</li>
     * </ul>
     * 
     * @param filePath File path to search for (must not be null)
     * @return {@link Optional} containing the file if exists, empty
     *         {@link Optional} otherwise (not null)
     */
    Optional<File> findByFilePath(String filePath);

    Optional<File> findByIdAndStatus(Long id, FileStatus status);

    boolean existsByIdAndStatus(Long id, FileStatus status);

    List<File> findByFilePathStartingWithAndStatus(String filePathPrefix, FileStatus status);

    Page<File> findByStatusAndCreatedAtBeforeAndFilePathStartingWithOrderByCreatedAtAsc(
            FileStatus status,
            LocalDateTime createdAt,
            String filePathPrefix,
            Pageable pageable
    );

    Page<File> findByStatusAndDeletedAtBeforeAndPhysicalDeletedAtIsNullOrderByDeletedAtAsc(
            FileStatus status,
            LocalDateTime deletedAt,
            Pageable pageable
    );
}
