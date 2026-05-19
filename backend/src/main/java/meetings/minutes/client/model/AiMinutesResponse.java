package meetings.minutes.client.model;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * AI로부터 받은 구조화된 회의록 응답 객체.
 * 
 * <p>
 * 맥락: AI 모델이 생성한 JSON 데이터를 자바 객체로 변환하여 저장한다. 
 * {@link JsonAnySetter}와 {@link JsonAnyGetter}를 통해 동적인 커스텀 필드를 지원한다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>회의 제목, 요약, 참석자, 결정 사항, 일정 등 표준 필드 보관</li>
 *   <li>사용자 정의 템플릿에 따른 가변적인 커스텀 필드 캡처</li>
 *   <li>JSON 파싱 실패 시를 대비한 원시 텍스트(rawContent) 보관</li>
 * </ul>
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AiMinutesResponse {

    /** Generated title of the meeting minutes */
    private String title;

    /** Comprehensive summary of the meeting */
    private String summary;

    /** List of participants identified in the transcript */
    @Builder.Default
    private List<String> participants = new ArrayList<>();

    /** List of action items or schedules extracted */
    @Builder.Default
    private List<AiSchedule> schedules = new ArrayList<>();

    /** Key decisions made during the meeting (합의된 사항) */
    @Builder.Default
    private List<String> decisions = new ArrayList<>();

    /** Meeting overview section */
    private String meetingOverview;

    private String meetingContent;

    private String remarks;

    /** Raw content used as fallback if JSON parsing fails */
    private String rawContent;

    /** Dynamic custom fields (e.g., "하이": "value") */
    @Builder.Default
    private Map<String, Object> customFields = new HashMap<>();

    private static final Set<String> KNOWN_FIELDS = Set.of(
            "title", "summary", "participants", "schedules",
            "decisions", "meetingOverview", "meetingContent", "remarks", "rawContent");

    /**
     * Captures unknown JSON keys as custom fields.
     * 
     * @param key   The JSON key name
     * @param value The value associated with the key
     */
    @JsonAnySetter
    public void addCustomField(String key, Object value) {
        if (!KNOWN_FIELDS.contains(key)) {
            this.customFields.put(key, value);
        }
    }

    /**
     * Returns all custom fields for serialization.
     * 
     * @return Map of custom field names to values
     */
    @JsonAnyGetter
    public Map<String, Object> getCustomFields() {
        return customFields;
    }
}
