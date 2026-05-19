package meetings.minutes.service.document;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.User;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ResourceNotFoundException;
import meetings.minutes.entity.Minutes;
import meetings.minutes.repository.MinutesRepository;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import meetings.session.validator.SessionValidator;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 세션 기반 문서 생성에 필요한 뷰 스냅샷을 조립하는 컴포넌트다.
 *
 * <p>호출자/맥락: {@code MinutesDocumentServiceImpl.generate}에서 렌더링 전 단계로 호출한다.
 *
 * <p>책임:
 * <ul>
 *   <li>세션 존재/소유권을 검증한다.</li>
 *   <li>세션에 연결된 최신 minutes 1건을 선택한다.</li>
 *   <li>엔티티 데이터를 렌더 친화 DTO({@link MinutesViewSnapshot})로 변환한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: user+sessionId -> Session 조회/검증 -> latest Minutes 조회 -> Snapshot 빌드
 *
 * <p>부작용: 없음 (조회 및 변환만 수행)
 *
 * <p>아주 친절한 설명: 이 조립기는 "DB 모델"과 "렌더 모델" 사이 번역기 역할을 한다.
 * 최신 minutes 선택 규칙(updatedAt desc, id desc)을 한곳에 고정해 문서 생성 결과를 안정화한다.
 */
@Component
@RequiredArgsConstructor
public class MinutesDocumentContextAssembler {

    private final SessionRepository sessionRepository;
    private final MinutesRepository minutesRepository;
    private final SessionValidator sessionValidator;
    private final ObjectMapper objectMapper;

    /**
     * 사용자 권한이 있는 세션의 최신 회의록으로 문서 렌더링 스냅샷을 조립한다.
     *
     * <p>호출자/맥락: 문서 생성 서비스가 페이지네이션 전에 필수로 호출한다.
     *
     * <p>데이터 흐름: 입력 검증 -> 세션 조회 -> 소유권 검증 -> 최신 minutes 조회 -> Snapshot 반환
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 문서 렌더링에 필요한 불변 스냅샷 DTO
     *
     * <p>아주 친절한 설명: 사용자가 null이거나 sessionId가 없으면 즉시 요청 오류를 반환한다.
     * 세션은 있지만 minutes가 아직 없으면 not-found가 발생해 "생성할 데이터 없음"을 명확히 알린다.
     *
     * @param user 요청 사용자 컨텍스트 (null 불가, userId 필수)
     * @param sessionId 문서 생성 대상 세션 ID (null 불가)
     * @return 최신 minutes 기반 스냅샷
     * @throws ClientException 사용자 컨텍스트 누락 또는 sessionId 누락일 때
     * @throws ResourceNotFoundException 세션 또는 해당 세션의 minutes가 없을 때
     */
    public MinutesViewSnapshot assemble(User user, Long sessionId) {
        if (user == null || user.getId() == null) {
            throw new ClientException(ErrorCode.UNAUTHORIZED, "User context is required");
        }
        if (sessionId == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "sessionId is required");
        }

        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session", sessionId));
        sessionValidator.validateSessionOwnership(session, user.getId());

        Minutes latestMinutes = minutesRepository.findTopBySessionIdOrderByUpdatedAtDescIdDesc(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Minutes by session", sessionId));

        return toSnapshot(latestMinutes);
    }

    /**
     * 전달된 minutes 엔티티를 문서 렌더링 스냅샷으로 조립한다.
     *
     * @param minutes 변환할 회의록 엔티티
     * @return 문서 렌더링 스냅샷
     */
    public MinutesViewSnapshot assembleFromMinutes(Minutes minutes) {
        if (minutes == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "minutes is required");
        }
        if (minutes.getSession() == null || minutes.getSession().getId() == null) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "minutes.session is required");
        }
        return toSnapshot(minutes);
    }

    private MinutesViewSnapshot toSnapshot(Minutes minutes) {
        return MinutesViewSnapshot.builder()
                .sessionId(minutes.getSession().getId())
                .minutesId(minutes.getId())
                .title(minutes.getTitle())
                .meetingAt(minutes.getMeetingAt())
                .departmentName(minutes.getDepartmentName())
                .author(minutes.getAuthor())
                .meetingOverview(minutes.getMeetingOverview())
                .summary(minutes.getSummary())
                .meetingContent(minutes.getMeetingContent())
                .remarks(minutes.getRemarks())
                .participants(safeList(minutes.getParticipantsJson()))
                .decisions(safeList(minutes.getDecisionsJson()))
                .schedules(minutes.getSchedules() == null ? List.of() : minutes.getSchedules().stream()
                        .map(schedule -> MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name(schedule.getName())
                                .dueAt(schedule.getDueAt())
                                .assignee(schedule.getAssignee())
                                .speaker(schedule.getSpeaker())
                                .build())
                        .collect(Collectors.toList()))
                .sectionOrders(safeList(minutes.getSectionOrders()))
                .customFields(readCustomFields(minutes.getAdditionalFieldsJson()))
                .logoFileId(minutes.getLogoFileId())
                .logoPosition(minutes.getLogPosition())
                .companyHeaderCenterText(minutes.getCompanyHeaderCenterText())
                .documentSeparatorStyle(minutes.getDocumentSeparatorStyle())
                .build();
    }

    /**
     * null 안전한 문자열 리스트를 반환한다.
     *
     * <p>호출자/맥락: participants/decisions/sectionOrders 같은 컬렉션 필드 변환 시 사용한다.
     *
     * <p>부작용: 없음
     *
     * <p>반환값: source가 null이면 빈 리스트, 아니면 원본 리스트
     *
     * <p>아주 친절한 설명: 렌더러는 null 리스트를 기대하지 않기 때문에 조립 단계에서 미리 정규화한다.
     *
     * @param source 원본 리스트 (null 허용)
     * @return null-safe 리스트
     */
    private List<String> safeList(List<String> source) {
        return source == null ? List.of() : source;
    }

    /**
     * 추가 필드(JsonNode)를 문자열 맵으로 정규화한다.
     *
     * <p>호출자/맥락: custom 섹션 렌더링을 위해 additionalFields JSON을 평탄화할 때 사용한다.
     *
     * <p>데이터 흐름: JsonNode -> Map&lt;String, Object&gt; 변환 -> 문자열 값 맵으로 재가공
     *
     * <p>부작용: 없음
     *
     * <p>반환값: null/empty 입력이면 빈 맵, 아니면 문자열 기반 custom field 맵
     *
     * <p>아주 친절한 설명: 값 타입이 숫자/불린이어도 최종 렌더 단계에서는 문자열이 필요하다.
     * 그래서 여기서 일괄 문자열화해 후속 단계 분기 복잡도를 줄인다.
     *
     * @param source additionalFields 원본 JsonNode (null 허용)
     * @return 렌더러에서 바로 사용할 수 있는 문자열 맵
     */
    private Map<String, String> readCustomFields(JsonNode source) {
        if (source == null || source.isNull() || source.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Object> typed = objectMapper.convertValue(source, new TypeReference<Map<String, Object>>() {
        });
        return typed.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> entry.getValue() == null ? "" : String.valueOf(entry.getValue())));
    }
}
