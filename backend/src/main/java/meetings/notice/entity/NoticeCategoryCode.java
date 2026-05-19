package meetings.notice.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Built-in notice category codes used to seed the editable category table.
 */
@Getter
@RequiredArgsConstructor
public enum NoticeCategoryCode {
    UPDATE("서비스 업데이트", 10),
    MAINTENANCE("점검 안내", 20),
    GUIDE("사용 안내", 30),
    POLICY("정책 공지", 40);

    private final String label;
    private final Integer displayOrder;
}
