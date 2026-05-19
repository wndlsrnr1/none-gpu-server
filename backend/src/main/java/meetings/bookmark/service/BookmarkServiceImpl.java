package meetings.bookmark.service;

import meetings.bookmark.config.BookmarkPolicyConfig;
import meetings.bookmark.repository.models.Bookmark;
import meetings.bookmark.repository.BookmarkRepository;
import meetings.bookmark.service.models.BookmarkDto;
import meetings.bookmark.utils.BookmarkUtils;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 북마크 관련 비즈니스 로직 처리를 위한 서비스 구현 클래스 / Service implementation class for handling bookmark-related business logic.
 * 
 * <p>
 * 맥락: {@link BookmarkService} 인터페이스의 실제 구현체로, 트랜잭션 경계 내에서 비즈니스 로직을 실행합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>비즈니스 규칙 검증 (중복 확인, 최대 개수 제한 등)</li>
 *   <li>트랜잭션 관리 및 데이터 일관성 보장</li>
 *   <li>리포지토리 주입 및 호출</li>
 *   <li>정책 기반 로직 처리 (Config에서 주입된 정책 활용)</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> BookmarkServiceImpl -> BookmarkRepository -> Database
 *
 * <p>
 * 부작용: 트랜잭션 결과에 따라 데이터베이스에 상태가 반영됨
 * 
 * <p>
 * This class is an implementation of the {@link BookmarkService} interface,
 * implementing business logic such as bookmark creation, retrieval, and
 * deletion.
 * 
 * <p>
 * Service layer responsibilities:
 * <ul>
 * <li>Business rule validation (e.g., preventing duplicate bookmarks, maximum
 * count limits)</li>
 * <li>Transaction management (ensuring data consistency)</li>
 * <li>Data access through repositories</li>
 * <li>Converting domain objects to DTOs</li>
 * <li>Policy-based logic processing (utilizing policies injected from
 * Config)</li>
 * </ul>
 * 
 * <p>
 * The {@code @Service} annotation registers this class as a Spring service
 * bean.
 * The {@code @Transactional} annotation ensures all methods of this class
 * run within a transaction. Transactions bundle multiple database operations
 * into a single unit of work, rolling back all changes if an error occurs.
 * 
 * <p>
 * This service is called from controllers and accesses the database through
 * repositories.
 * The following components are automatically injected through Spring's
 * dependency injection:
 * <ul>
 * <li>{@link BookmarkRepository}: Data access</li>
 * <li>{@link BookmarkPolicyConfig}: Bookmark policy settings</li>
 * </ul>
 * 
 * <p>
 * The Utils layer's {@link BookmarkUtils} is provided as pure functions,
 * used for policy validation and message formatting.
 */
@Service
@RequiredArgsConstructor
public class BookmarkServiceImpl implements BookmarkService {

    /**
     * Repository for accessing bookmark data (automatically injected by Spring).
     */
    private final BookmarkRepository bookmarkRepository;

    /** Bookmark policy configuration (automatically injected by Spring). */
    private final BookmarkPolicyConfig bookmarkPolicyConfig;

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
     * <li>Maximum bookmark count per user limit (according to Config policy)</li>
     * <li>{@link ClientException} is thrown when maximum count is exceeded</li>
     * </ul>
     * 
     * <p>
     * Policy-based validation:
     * <ul>
     * <li>Retrieves maximum bookmark count policy from
     * {@link BookmarkPolicyConfig}</li>
     * <li>Validates current bookmark count using {@link BookmarkUtils}</li>
     * <li>Throws appropriate exception on policy violation</li>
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
     * @throws ClientException if maximum bookmark count per user is exceeded
     */
    @Override
    @Transactional
    public BookmarkDto registerBookmark(Long userId, Long productId) {
        // Check for duplicate bookmark
        bookmarkRepository.findByUserIdAndProductId(userId, productId)
                .ifPresent(bookmark -> {
                    String message = "already bookmarked. " + BookmarkUtils.formatBookmarkMessage(userId, productId);
                    throw new ClientException(ErrorCode.BAD_REQUEST, message);
                });

        // Validate maximum bookmark count policy
        int currentCount = bookmarkRepository.findByUserId(userId).size();
        int maxCount = bookmarkPolicyConfig.getMaxBookmarkCountPerUser();

        if (BookmarkUtils.isExceedingMaxCount(currentCount, maxCount)) {
            String message = "maximum bookmark count exceeded. "
                    + BookmarkUtils.formatBookmarkMessage(userId, productId)
                    + ", currentCount=%d, maxCount=%d".formatted(currentCount, maxCount);
            throw new ClientException(ErrorCode.BAD_REQUEST, message);
        }

        Bookmark savedBookmark = bookmarkRepository.save(Bookmark.create(userId, productId));

        return BookmarkDto.of(savedBookmark);
    }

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
    @Override
    @Transactional
    public void removeBookmark(Long userId, Long productId) {
        Bookmark bookmark = bookmarkRepository.findByUserIdAndProductId(userId, productId)
                .orElseThrow(() -> {
                    String message = "bookmark not found. " + BookmarkUtils.formatBookmarkMessage(userId, productId);
                    return new ClientException(ErrorCode.BAD_REQUEST, message);
                });

        bookmarkRepository.delete(bookmark);
    }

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
    @Override
    @Transactional(readOnly = true)
    public List<BookmarkDto> getBookmarks(Long userId) {
        return bookmarkRepository.findByUserId(userId).stream().map(BookmarkDto::of).toList();
    }
}
