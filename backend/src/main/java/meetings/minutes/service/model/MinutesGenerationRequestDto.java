package meetings.minutes.service.model;

import lombok.Builder;
import lombok.Getter;
import meetings.accounts.entity.User;

import java.time.LocalDateTime;

/**
 * 회의록 생성을 위한 서비스 요청 DTO.
 *
 * <p>
 * 맥락: 서비스 계층에서 회의록 생성 로직을 호출할 때 필요한 파라미터들을 캡슐화한다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>생성 대상 세션 ID 보관</li>
 *   <li>적용할 템플릿 ID 보관</li>
 *   <li>회의 일시 정보 보관</li>
 * </ul>
 */
@Getter
@Builder
public class MinutesGenerationRequestDto {

    /** Session ID to generate minutes for */
    private final Long sessionId;

    /** ID of the template to use */
    private final Long templateId;

    /** Meeting date and time for inference */
    private final LocalDateTime meetingDateTime;
}
