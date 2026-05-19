package meetings.minutes.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * AI가 추출한 회의록 내 일정 또는 실행 항목(Action Item) 데이터를 담는 DTO.
 * 
 * <p>
 * 맥락: AI 모델의 응답에서 일정 관련 정보를 구조화하여 캡처한다. 
 * 이후 서비스 계층에서 이 데이터를 {@link meetings.minutes.entity.MinutesSchedule} 엔티티로 변환하여 저장한다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>일정명, 마감 기한, 발화자, 담당자, 원문 텍스트 정보 보관</li>
 *   <li>JSON 응답의 필드명(due_at, origin_text)과 매핑</li>
 * </ul>
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AiSchedule {

    /** Name or description of the task */
    private String name;

    /** Due date of the task (YYYY-MM-DD or ISO format) */
    @JsonProperty("due_at")
    private String dueAt;

    /** Person responsible for the task */
    private String speaker;

    /** Person executing the task (Assignee) */
    private String assignee;

    /** Original transcript text triggering this action item */
    @JsonProperty("origin_text")
    private String originText;
}
