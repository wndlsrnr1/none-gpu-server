package meetings.minutes.service.document.renderer.model;

import lombok.Builder;
import lombok.Getter;

/**
 * 렌더러가 생성한 문서 바이트와 파일 메타데이터를 함께 담는 결과 모델이다.
 *
 * <p>호출자/맥락: {@code MinutesPdfRenderer}, {@code MinutesDocxRenderer}, {@code MinutesHwpRenderer}가 반환하고,
 * {@code MinutesDocumentServiceImpl}이 storage 저장에 사용한다.
 *
 * <p>책임:
 * <ul>
 *   <li>문서 원본 바이트 배열 전달</li>
 *   <li>저장 파일명과 MIME 타입 전달</li>
 * </ul>
 *
 * <p>데이터 흐름: 페이지 모델 -> 렌더러 출력 -> RenderedDocument -> putFile 저장
 *
 * <p>부작용: 없음 (불변 전달 객체)
 *
 * <p>아주 친절한 설명: 렌더러마다 구현은 달라도 최종 출력 계약은 동일해야 서비스가 단순해진다.
 * 이 모델은 PDF/DOCX/HWP를 같은 방식으로 저장하도록 인터페이스를 통일한다.
 */
@Getter
@Builder
public class RenderedDocument {
    private final byte[] content;
    private final String fileName;
    private final String mimeType;
}
