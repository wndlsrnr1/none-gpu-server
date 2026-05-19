package meetings.bookmark.config;

/**
 * 북마크 관련 정책 정보를 담고 있는 클래스 / Class containing bookmark-related policies.
 * 
 * <p>
 * 맥락: 북마크 도메인에서 공통적으로 적용되는 최대 개수 등의 설정 값을 보유합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>북마크 최대 개수 등 정책 값 유지</li>
 *   <li>불변 객체로 설계되어 설정 값의 안전성 보장</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: BookmarkConfig -> BookmarkPolicyConfig (Immutable)
 *
 * <p>
 * 부작용: 없음 (읽기 전용 정책 정보 제공)
 * 
 * <p>
 * This class contains policy configuration values used in the bookmark domain.
 * Designed as an immutable object using constructor injection pattern,
 * with all fields declared as final so values cannot be changed after object creation.
 * 
 * <p>
 * This class is created as a bean through {@code @Bean} methods in {@link BookmarkConfig},
 * with values passed to the constructor.
 * 
 * <p>
 * Policy configuration examples:
 * <ul>
 * <li>Maximum bookmark count limit</li>
 * <li>Auto cleanup activation status</li>
 * <li>Elapsed days for auto cleanup target bookmarks</li>
 * </ul>
 * 
 * <p>
 * This class uses constructor injection pattern with all fields declared as final,
 * ensuring values are set only once in the constructor.
 */
public class BookmarkPolicyConfig {

    /**
     * Maximum bookmark count per user.
     * 
     * <p>
     * Default value is 100.
     */
    private final int maxBookmarkCountPerUser;

    /**
     * Whether bookmark auto cleanup feature is enabled.
     * 
     * <p>
     * Default value is false.
     */
    private final boolean enableAutoCleanup;

    /**
     * Elapsed days for auto cleanup target bookmarks.
     * 
     * <p>
     * Default value is 365 days.
     * Bookmarks older than this value may become auto cleanup targets.
     */
    private final int autoCleanupDays;

    /**
     * Creates a bookmark policy configuration object.
     * 
     * <p>
     * Uses constructor injection pattern to set all policy values at once.
     * This constructor is called from {@code @Bean} methods in {@link BookmarkConfig}
     * in the form {@code new BookmarkPolicyConfig(100, false, 365)}.
     * 
     * <p>
     * Policy configuration values:
     * <ul>
     * <li>Maximum bookmark count: 100</li>
     * <li>Auto cleanup enabled: false</li>
     * <li>Auto cleanup target elapsed days: 365 days</li>
     * </ul>
     * 
     * @param maxBookmarkCountPerUser Maximum bookmark count per user (must be >= 1)
     * @param enableAutoCleanup       Whether bookmark auto cleanup feature is enabled
     * @param autoCleanupDays         Elapsed days for auto cleanup target bookmarks (must be >= 1)
     */
    public BookmarkPolicyConfig(int maxBookmarkCountPerUser, boolean enableAutoCleanup, int autoCleanupDays) {
        this.maxBookmarkCountPerUser = maxBookmarkCountPerUser;
        this.enableAutoCleanup = enableAutoCleanup;
        this.autoCleanupDays = autoCleanupDays;
    }

    /**
     * Returns the maximum bookmark count per user.
     * 
     * @return Maximum bookmark count (>= 1)
     */
    public int getMaxBookmarkCountPerUser() {
        return maxBookmarkCountPerUser;
    }

    /**
     * Returns whether bookmark auto cleanup feature is enabled.
     * 
     * @return Auto cleanup activation status
     */
    public boolean isEnableAutoCleanup() {
        return enableAutoCleanup;
    }

    /**
     * Returns the elapsed days for auto cleanup target bookmarks.
     * 
     * @return Auto cleanup target elapsed days (>= 1)
     */
    public int getAutoCleanupDays() {
        return autoCleanupDays;
    }
}
