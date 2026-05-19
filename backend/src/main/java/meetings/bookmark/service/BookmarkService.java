package meetings.bookmark.service;

import meetings.bookmark.service.models.BookmarkDto;
import meetings.common.exception.ClientException;

import java.util.List;

/**
 * 북마크 관련 비즈니스 로직 처리를 위한 서비스 인터페이스 / Service interface for handling bookmark-related business logic.
 * 
 * <p>
 * 맥락: 컨트롤러 계층의 요청을 받아 북마크 등록, 조회, 삭제 등의 비즈니스 로직을 수행합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>비즈니스 규칙 검증 (예: 중복 북마크 방지)</li>
 *   <li>트랜잭션 관리</li>
 *   <li>리포지토리를 통한 데이터 접근</li>
 *   <li>도메인 객체를 DTO로 변환</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> BookmarkService -> Repository -> Database
 *
 * <p>
 * 부작용: 데이터베이스 상태 변경 및 트랜잭션 관리
 * 
 * <p>
 * This interface defines the contract for bookmark business logic such as
 * creation, retrieval, and deletion.
 * Uses interfaces to separate implementation from contract, following Effective
 * Java Item 20 principle.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Business rule validation (e.g., preventing duplicate bookmarks)</li>
 * <li>Transaction management (ensuring data consistency)</li>
 * <li>Data access through repositories</li>
 * <li>Converting domain objects to DTOs</li>
 * </ul>
 * 
 * <p>
 * This interface is used in the controller layer, and implementation classes
 * access the database
 * through repositories. Implementation classes are automatically injected
 * through Spring's dependency injection.
 * 
 * <p>
 * Implementation classes use {@code @Service} and {@code @Transactional}
 * annotations
 * to perform transaction management.
 */
public interface BookmarkService {

    /**
     * Registers a new bookmark.
     * 
     * <p>
     * This method receives a user ID and product ID and creates a new bookmark.
     * 
     * <p>
     * Business rules:
     * <ul>
     * <li>The same user cannot bookmark the same product twice</li>
     * <li>{@link ClientException} is thrown on duplicate</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>If an error occurs, all changes are automatically rolled back</li>
     * <li>On success, the bookmark is saved to the database</li>
     * </ul>
     * 
     * @param userId    ID of the user registering the bookmark (must not be null)
     * @param productId ID of the product to bookmark (must not be null)
     * @return DTO object containing created bookmark information
     * @throws ClientException if the same user has already bookmarked the same
     *                         product
     */
    BookmarkDto registerBookmark(Long userId, Long productId);

    /**
     * Deletes an existing bookmark.
     * 
     * <p>
     * This method receives a user ID and product ID and deletes the corresponding
     * bookmark.
     * 
     * <p>
     * Deletion strategy:
     * <ul>
     * <li>First checks if the bookmark exists</li>
     * <li>Throws an exception if it does not exist</li>
     * <li>Deletes the bookmark if it exists</li>
     * </ul>
     * 
     * <p>
     * Reasons for using this check-then-delete approach:
     * <ul>
     * <li>To verify that the deletion target actually exists</li>
     * <li>To provide clear error messages for attempts to delete non-existent
     * bookmarks</li>
     * <li>To ensure data integrity</li>
     * </ul>
     * 
     * <p>
     * Transaction behavior:
     * <ul>
     * <li>This method runs within a transaction</li>
     * <li>If deletion fails, all changes are automatically rolled back</li>
     * </ul>
     * 
     * @param userId    ID of the user deleting the bookmark (must not be null)
     * @param productId Product ID of the bookmark to delete (must not be null)
     * @throws ClientException if no bookmark exists for the given user and product
     */
    void removeBookmark(Long userId, Long productId);

    /**
     * Retrieves all bookmarks for a specific user.
     * 
     * <p>
     * This method receives a user ID and retrieves all bookmarks saved by that
     * user.
     * 
     * <p>
     * Retrieval behavior:
     * <ul>
     * <li>Runs in a read-only transaction ({@code readOnly = true})</li>
     * <li>Read-only transactions help with performance optimization</li>
     * <li>Converts entities retrieved from the database to DTOs and returns
     * them</li>
     * </ul>
     * 
     * <p>
     * Return value:
     * <ul>
     * <li>Returns an empty list if no bookmarks exist</li>
     * <li>Returns a list of bookmarks converted to DTOs if bookmarks exist</li>
     * </ul>
     * 
     * @param userId ID of the user to retrieve (must not be null)
     * @return List of bookmarks for the user (empty list if none)
     */
    List<BookmarkDto> getBookmarks(Long userId);
}
