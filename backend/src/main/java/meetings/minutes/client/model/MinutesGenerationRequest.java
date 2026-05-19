package meetings.minutes.client.model;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Builder;
import lombok.Getter;

/**
 * 회의록 생성을 위해 AI 클라이언트에 전달하는 요청 객체.
 * 
 * <p>
 * 맥락: AI 모델 호출에 필요한 모든 정보(프롬프트, 모델명, 인증 정보 등)를 포함한다.
 * 
 * <p>
 * 책임:
 * <ul>
 *   <li>시스템 및 사용자 프롬프트 텍스트 보관</li>
 *   <li>대상 AI 모델명 및 API 인증 정보(API Key, Project ID) 관리</li>
 *   <li>Temperature 등 벤더별 세부 설정 정보 보관</li>
 * </ul>
 */
@Getter
@Builder
public class MinutesGenerationRequest {
    /** System prompt defining the AI's role and instructions */
    private final String systemPrompt;

    /** User prompt containing specific context or requests */
    private final String userPrompt;

    /** Target AI model name (e.g., "gemini-pro") */
    private final String modelName;

    /** Base URL for the selected vendor API, if the vendor requires runtime endpoint selection */
    private final String baseUrl;

    /** API Key for the vendor service */
    private final String apiKey;

    /** Project ID (e.g., for Google Cloud) */
    private final String projectId;

    /** Additional vendor-specific settings (temperature, tokens, etc.) */
    private final JsonNode settings;
}
