package meetings.bookmark.repository;

import meetings.bookmark.repository.models.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 북마크 엔티티 데이터 접근을 위한 리포지토리 인터페이스 / Repository interface for data access to bookmark entities.
 * 
 * <p>
 * 맥락: 서비스 계층에서 호출되어 데이터베이스의 북마크 데이터를 조회, 저장, 삭제할 때 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>데이터베이스 쿼리 실행</li>
 *   <li>엔티티 객체와 데이터베이스 레코드 간 변환</li>
 *   <li>기본적인 CRUD(생성, 조회, 수정, 삭제) 기능 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Service Layer -> BookmarkRepository -> Database
 *
 * <p>
 * 부작용: 데이터베이스에 북마크 정보가 영구적으로 기록되거나 삭제됨
 * 
 * <p>
 * This interface provides methods for querying, saving, and deleting bookmark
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
 * <li>Example: {@code findByUserId} generates a query that searches by the
 * {@code userId} field</li>
 * </ul>
 * 
 * <p>
 * This repository is only used by the service layer and should not be used
 * directly in controllers.
 */
@Repository
public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {

    /**
     * Finds all bookmarks for a specific user.
     * 
     * <p>
     * This method receives a user ID and retrieves all bookmarks saved by that
     * user.
     * 
     * <p>
     * Query behavior:
     * <ul>
     * <li>Queries all records where the {@code user_id} column matches the given
     * user ID</li>
     * <li>Returns results as a list of {@link Bookmark} entity objects</li>
     * </ul>
     * 
     * <p>
     * Return value:
     * <ul>
     * <li>Returns an empty list if no bookmarks exist</li>
     * <li>Returns a list containing the bookmarks if they exist</li>
     * </ul>
     * 
     * @param userId ID of the user to retrieve (must not be null)
     * @return List of bookmarks for the user (empty list if none, not null)
     */
    List<Bookmark> findByUserId(Long userId);

    /**
     * Finds a bookmark for a specific user and product.
     * 
     * <p>
     * This method receives a user ID and product ID and retrieves the bookmark for
     * that combination.
     * 
     * <p>
     * Query behavior:
     * <ul>
     * <li>Queries records where both {@code user_id} and {@code product_id} columns
     * match</li>
     * <li>Returns result as a {@link Bookmark} entity object</li>
     * </ul>
     * 
     * <p>
     * Return value:
     * <ul>
     * <li>Returns an {@link Optional} containing the bookmark if it exists</li>
     * <li>Returns an empty {@link Optional} if the bookmark does not exist</li>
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
     * @param userId    ID of the user to retrieve (must not be null)
     * @param productId ID of the product to retrieve (must not be null)
     * @return {@link Optional} containing the bookmark if exists, empty
     *         {@link Optional} otherwise (not null)
     */
    Optional<Bookmark> findByUserIdAndProductId(Long userId, Long productId);
}
