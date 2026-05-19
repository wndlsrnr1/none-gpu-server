package meetings.minutes.service.document.model;

import lombok.Builder;
import lombok.Getter;
import meetings.common.document.DocumentSeparatorStyle;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 문서 렌더링에 필요한 회의록 화면 상태를 평탄화한 스냅샷 모델이다.
 *
 * <p>호출자/맥락: {@code MinutesDocumentContextAssembler}가 조립하며,
 * 페이지네이션 엔진과 렌더러가 공통 입력으로 사용한다.
 *
 * <p>책임:
 * <ul>
 *   <li>회의 메타 정보(제목/일시/부서/작성자)를 전달한다.</li>
 *   <li>섹션 본문/목록/커스텀 필드/섹션 순서 정보를 전달한다.</li>
 *   <li>로고 파일 ID와 위치 같은 렌더 옵션을 전달한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: Minutes 엔티티(+연관 데이터) -> Snapshot 변환 -> 페이지 모델 계산 -> 렌더 출력
 *
 * <p>부작용: 없음 (읽기 전용 전달 객체)
 *
 * <p>아주 친절한 설명: 이 객체는 프론트 뷰 규칙을 백엔드 렌더러로 옮길 때의 공통 언어다.
 * 엔티티를 렌더러에 직접 넘기지 않고 필요한 필드만 모아 전달해 의존성과 변경 영향을 줄인다.
 */
@Getter
@Builder
public class MinutesViewSnapshot {
    private final Long sessionId;
    private final Long minutesId;
    private final String title;
    private final LocalDateTime meetingAt;
    private final String departmentName;
    private final String author;
    private final String meetingOverview;
    private final String summary;
    private final String meetingContent;
    private final String remarks;
    private final List<String> participants;
    private final List<String> decisions;
    private final List<ScheduleSnapshot> schedules;
    private final List<String> sectionOrders;
    private final Map<String, String> customFields;
    private final Long logoFileId;
    private final String logoPosition;
    private final String companyHeaderCenterText;
    private final DocumentSeparatorStyle documentSeparatorStyle;

    /**
     * 향후 일정 섹션의 단일 항목 스냅샷이다.
     *
     * <p>호출자/맥락: 컨텍스트 조립기가 일정 엔티티를 렌더 친화 구조로 변환할 때 생성한다.
     *
     * <p>부작용: 없음
     *
     * <p>아주 친절한 설명: 일정 항목은 테이블 구조 대신 단순 텍스트 출력으로도 재사용되므로,
     * 렌더러가 공통 처리하기 쉬운 최소 필드 집합으로 유지한다.
     */
    @Getter
    @Builder
    public static class ScheduleSnapshot {
        private final String name;
        private final LocalDateTime dueAt;
        private final String assignee;
        private final String speaker;
    }
}
