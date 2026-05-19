package meetings.minutes.service.model;

import lombok.Builder;
import lombok.Getter;
import meetings.minutes.entity.MinutesDocumentFormat;

/**
 * 세션 문서 생성 요청 입력값을 담는 DTO다.
 *
 * <p>호출자/맥락: 문서 생성 유스케이스 진입 시 서비스에 전달된다.
 *
 * <p>책임:
 * <ul>
 *   <li>문서 생성 대상 세션 ID 전달</li>
 *   <li>출력 포맷(PDF/DOCX/HWP) 전달</li>
 * </ul>
 *
 * <p>데이터 흐름: 외부 요청/호출 -> DTO -> MinutesDocumentService.generate 검증
 *
 * <p>부작용: 없음
 *
 * <p>아주 친절한 설명: 이 DTO는 필요한 최소 입력만 포함해 계약을 단순화한다.
 * null 값 검증은 서비스 계층에서 수행하며, DTO 자체는 값 전달 역할만 한다.
 */
@Getter
@Builder
public class MinutesDocumentGenerateRequestDto {
    private final Long sessionId;
    private final MinutesDocumentFormat format;
}
