package meetings.bookmark.utils;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 북마크 관련 순수 함수를 제공하는 유틸리티 클래스 / Utility class providing pure functions related to bookmarks.
 * 
 * <p>
 * 맥락: 북마크 도메인 전체에서 공통적으로 사용되는 독립적인 로직을 제공합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>도메인 비종속적인 순수 함수 제공</li>
 *   <li>재사용 가능한 공통 로직 캡슐화</li>
 *   <li>비즈니스 로직과 분리된 유틸리티 기능 제공</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Input Parameter -> Pure Function -> Output Result
 *
 * <p>
 * 부작용: 없음 (순수 함수로만 구성됨)
 * 
 * <p>
 * This class provides pure functions used in the bookmark domain.
 * Pure functions always return the same output for the same input and have no
 * side effects.
 * 
 * <p>
 * Utils layer responsibilities:
 * <ul>
 * <li>Providing domain-agnostic pure functions</li>
 * <li>Encapsulating reusable common logic</li>
 * <li>Providing utility features separated from business logic</li>
 * </ul>
 * 
 * <p>
 * All methods in this class are static methods, and the class cannot be
 * instantiated.
 */
public final class BookmarkUtils {

    /**
     * Private constructor to prevent instantiation.
     */
    private BookmarkUtils() {
        throw new AssertionError("Utility class cannot be instantiated");
    }

    /**
     * Validates whether the bookmark count exceeds the maximum count.
     * 
     * <p>
     * This method compares the current bookmark count with the maximum allowed
     * count
     * and returns true if the maximum is exceeded.
     * 
     * <p>
     * Usage example:
     * 
     * <pre>{@code
     * int currentCount = 50;
     * int maxCount = 100;
     * if (BookmarkUtils.isExceedingMaxCount(currentCount, maxCount)) {
     *     throw new ClientException(ErrorCode.BAD_REQUEST, "Maximum bookmark count exceeded");
     * }
     * }</pre>
     * 
     * @param currentCount Current bookmark count (must be >= 0)
     * @param maxCount     Maximum allowed bookmark count (must be >= 1)
     * @return true if maximum count is exceeded, false otherwise
     */
    public static boolean isExceedingMaxCount(int currentCount, int maxCount) {
        return currentCount >= maxCount;
    }

    /**
     * Formats bookmark-related messages.
     * 
     * <p>
     * This method receives a user ID and product ID and generates a consistently
     * formatted message.
     * Can be used in exception messages or log messages.
     * 
     * <p>
     * Usage example:
     * 
     * <pre>{@code
     * String message = BookmarkUtils.formatBookmarkMessage(123L, 456L);
     * // Result: "userId=123, productId=456"
     * }</pre>
     * 
     * @param userId    User ID (may be null)
     * @param productId Product ID (may be null)
     * @return Formatted message string
     */
    public static String formatBookmarkMessage(Long userId, Long productId) {
        return "userId=%s, productId=%s".formatted(userId, productId);
    }

    /**
     * Calculates the elapsed time since bookmark creation in days.
     * 
     * <p>
     * This method compares the bookmark's creation time with the current time
     * and returns the number of elapsed days.
     * 
     * <p>
     * Usage example:
     * 
     * <pre>{@code
     * LocalDateTime createdAt = LocalDateTime.now().minusDays(10);
     * long ageInDays = BookmarkUtils.calculateBookmarkAgeInDays(createdAt);
     * // Result: 10
     * }</pre>
     * 
     * @param createdAt Bookmark creation time (must not be null)
     * @return Number of elapsed days (>= 0)
     * @throws NullPointerException if createdAt is null
     */
    public static long calculateBookmarkAgeInDays(LocalDateTime createdAt) {
        if (createdAt == null) {
            throw new NullPointerException("createdAt cannot be null");
        }
        return ChronoUnit.DAYS.between(createdAt, LocalDateTime.now());
    }

    /**
     * Validates whether the bookmark count is within a valid range.
     * 
     * <p>
     * This method checks if the current bookmark count is >= 0 and < maximum count.
     * 
     * <p>
     * Usage example:
     * 
     * <pre>{@code
     * int currentCount = 50;
     * int maxCount = 100;
     * if (!BookmarkUtils.isValidBookmarkCount(currentCount, maxCount)) {
     *     throw new ClientException(ErrorCode.BAD_REQUEST, "Bookmark count is invalid");
     * }
     * }</pre>
     * 
     * @param currentCount Current bookmark count
     * @param maxCount     Maximum allowed bookmark count (must be >= 1)
     * @return true if within valid range, false otherwise
     */
    public static boolean isValidBookmarkCount(int currentCount, int maxCount) {
        return currentCount >= 0 && currentCount < maxCount;
    }
}
