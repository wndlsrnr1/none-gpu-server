package meetings.minutes.service.document.model;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * 페이지네이션 엔진이 계산한 단일 문서 페이지 표현 모델이다.
 *
 * <p>호출자/맥락: {@code ViewPaginationEngine}이 생성하고, PDF/DOCX/HWP 렌더러가 소비한다.
 *
 * <p>책임:
 * <ul>
 *   <li>페이지 인덱스와 첫/마지막 페이지 여부를 전달한다.</li>
 *   <li>해당 페이지에 배치될 섹션 목록을 순서대로 전달한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: MinutesViewSnapshot -> ViewPaginationEngine -> DocumentPageModel -> 렌더러
 *
 * <p>부작용: 없음 (읽기 전용 모델)
 *
 * <p>아주 친절한 설명: 렌더러는 이 모델을 그대로 순회하며 페이지를 그린다.
 * 즉, 페이지 경계/헤더/푸터 처리 기준은 이 모델의 firstPage/lastPage 플래그에 달려 있다.
 */
@Getter
@Builder
public class DocumentPageModel {
    private final int pageIndex;
    private final boolean firstPage;
    private final boolean lastPage;
    private final List<DocumentSectionModel> sections;
}
