package meetings.minutes.client.model;

import lombok.Builder;
import lombok.Getter;

/**
 * {@link meetings.minutes.client.MinutesClient}가 반환하는 최종 응답 객체.
 * 
 * <p>
 * 맥락: AI 서비스 호출 결과인 원시 텍스트와 이를 구조화한 데이터를 함께 포함한다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>AI 벤더의 원시 응답(rawContent) 보관</li>
 *   <li>파싱된 구조적 데이터(AiMinutesResponse) 보관</li>
 *   <li>파싱 성공 여부(parsed) 상태 값 제공</li>
 * </ul>
 */
@Getter
@Builder
public class MinutesGenerationResponse {

    /** Raw string response from the AI provider */
    private final String rawContent;

    /** Parsed structured response objects */
    private final AiMinutesResponse parsedResponse;

    /** Flag indicating if parsing was successful */
    private final boolean parsed;
}
