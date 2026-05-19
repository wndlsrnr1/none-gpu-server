package meetings.minutes.client.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import meetings.minutes.client.model.AiMinutesResponse;

/**
 * AI로부터 받은 원시 응답 문자열을 구조화된 {@link AiMinutesResponse} 객체로 변환하는 유틸리티 클래스.
 * 
 * <p>
 * 맥락: AI 모델이 반환한 텍스트에서 JSON 블록을 추출하고 이를 자바 객체로 역직렬화한다.
 * AI 클라이언트(예: GoogleVertexClient)가 응답을 받은 직후 호출된다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>마크다운 코드 블록(```json) 내의 JSON 내용 추출</li>
 *   <li>JSON 문자열을 AiMinutesResponse 객체로 파싱</li>
 *   <li>파싱 실패 시 원본 내용을 보존하는 폴백(fallback) 메커니즘 제공</li>
 * </ul>
 * 
 * <p>
 * 데이터 흐름: AI 원시 응답 (String) -> JSON 추출 -> Jackson ObjectMapper -> AiMinutesResponse
 */
@UtilityClass
@Slf4j
public class AiResponseParser {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Parses the raw string content from AI.
     * Attempts to extract and parse JSON block. Returns a fallback object if
     * parsing fails.
     * 
     * @param rawContent The raw text response from the AI model.
     * @return Parsed {@link AiMinutesResponse} or a fallback containing raw
     *         content.
     */
    public static AiMinutesResponse parse(String rawContent) {
        String jsonContent = extractJson(rawContent);
        try {
            return objectMapper.readValue(jsonContent, AiMinutesResponse.class);
        } catch (Exception e) {
            log.warn("Failed to parse AI response JSON: {}", e.getMessage());
            return AiMinutesResponse.builder()
                    .rawContent(rawContent)
                    .build();
        }
    }

    /**
     * Extracts the JSON string from within markdown code blocks if present.
     * 
     * @param content The raw content potentially containing markdown.
     * @return The trimmed JSON string or valid content.
     */
    private static String extractJson(String content) {
        if (content == null) {
            return "";
        }

        int jsonStart = content.indexOf("```json");
        int jsonEnd = content.lastIndexOf("```");

        if (jsonStart != -1 && jsonEnd != -1 && jsonEnd > jsonStart) {
            return content.substring(jsonStart + 7, jsonEnd).trim();
        }

        int codeStart = content.indexOf("```");
        if (codeStart != -1 && jsonEnd != -1 && jsonEnd > codeStart) {
            return content.substring(codeStart + 3, jsonEnd).trim();
        }

        return content.trim();
    }
}
