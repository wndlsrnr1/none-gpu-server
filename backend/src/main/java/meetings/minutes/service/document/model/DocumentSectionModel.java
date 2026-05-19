package meetings.minutes.service.document.model;

import lombok.Builder;
import lombok.Getter;

/**
 * 문서 페이지 안에 배치되는 섹션(또는 섹션 청크) 모델이다.
 *
 * <p>호출자/맥락: {@code ViewPaginationEngine}이 생성하고 렌더러가 섹션별 출력 분기를 수행할 때 사용한다.
 *
 * <p>책임:
 * <ul>
 *   <li>섹션 식별자/종류/제목 키를 전달한다.</li>
 *   <li>장문 분할 시 청크 순번(chunkIndex/chunkTotal)과 텍스트 본문을 전달한다.</li>
 *   <li>페이지 배치를 위한 추정 높이(mm)를 전달한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: 스냅샷 본문 -> chunker 분할 -> SectionModel 생성 -> 페이지 모델 편성
 *
 * <p>부작용: 없음 (불변 모델)
 *
 * <p>아주 친절한 설명: summary나 meetingContent처럼 긴 본문은 하나의 섹션이 여러 청크로 나뉜다.
 * 렌더러는 chunkIndex를 활용해 연속 구간의 제목 중복을 줄이고 자연스럽게 이어지는 흐름을 만든다.
 */
@Getter
@Builder
public class DocumentSectionModel {
    private final String id;
    private final String sectionKey;
    private final String headingKey;
    private final String text;
    private final Integer chunkIndex;
    private final Integer chunkTotal;
    private final int estimatedHeightMm;
}
