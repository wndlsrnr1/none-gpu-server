package meetings.minutes.client;

import meetings.minutes.client.model.MinutesGenerationRequest;
import meetings.minutes.client.model.MinutesGenerationResponse;

/**
 * 회의록 생성을 위한 AI 클라이언트 인터페이스.
 * 
 * <p>
 * 맥락: 다양한 AI 서비스 벤더(Google, OpenAI 등)와의 연동을 위한 공통 인터페이스를 정의한다.
 * MinutesAiService에서 이 인터페이스를 통해 실제 벤더별 구현체(전략)를 호출한다.
 * 
 * <p>
 * 책임:
 * <ul>
 * <li>회의록 생성 요청(프롬프트, 설정)을 받아 AI 모델의 응답 반환</li>
 * <li>벤더 중립적인 요청 및 응답 규격 유지</li>
 * </ul>
 */
public interface MinutesClient {
    /**
     * 제공된 요청 정보를 바탕으로 회의록을 생성한다.
     * 
     * @param request 프롬프트 및 설정 정보를 포함한 요청 객체
     * @return 원시 텍스트와 파싱된 구조를 포함하는 응답 객체
     */
    MinutesGenerationResponse generate(MinutesGenerationRequest request);
}
