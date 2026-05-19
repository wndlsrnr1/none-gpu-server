package meetings.minutes.service.model;

import lombok.Builder;
import lombok.Getter;
import meetings.minutes.entity.MinutesDocumentFormat;

import java.time.LocalDateTime;

/**
 * 생성 또는 조회된 문서 메타데이터 응답 DTO다.
 *
 * <p>호출자/맥락: {@code MinutesDocumentServiceImpl}이 generate/get API 결과로 반환한다.
 *
 * <p>책임:
 * <ul>
 *   <li>문서 식별자와 세션/회의록 연계를 전달한다.</li>
 *   <li>파일 접근에 필요한 fileId/filePath/mediaUrl을 전달한다.</li>
 *   <li>문서 생성(또는 갱신) 시점을 전달한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: MinutesDocument 엔티티 + 파일 URL 계산 -> ResultDto -> 호출 계층 반환
 *
 * <p>부작용: 없음
 *
 * <p>아주 친절한 설명: 호출자는 이 DTO만으로 문서 다운로드 링크를 구성할 수 있다.
 * 내부적으로 어떤 렌더러를 썼는지 몰라도 포맷/경로/URL이 동일 계약으로 전달된다.
 */
@Getter
@Builder
public class MinutesDocumentResultDto {
    private final Long id;
    private final Long sessionId;
    private final Long minutesId;
    private final MinutesDocumentFormat format;
    private final Long fileId;
    private final String filePath;
    private final String mediaUrl;
    private final LocalDateTime generatedAt;
}
