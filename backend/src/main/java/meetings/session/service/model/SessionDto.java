package meetings.session.service.model;

import meetings.session.entity.Session;
import meetings.session.entity.SessionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 세션 정보를 담는 서비스 계층의 DTO.
 *
 * <p>
 * 맥락: 서비스 계층 내에서 세션 데이터를 전달하거나, 타 도메인 서비스로 세션 정보를 노출할 때 사용.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>엔티티(Session)로부터 필요한 데이터만 추출하여 전송 객체로 변환</li>
 *   <li>세션 식별자, 소속 정보, 현재 상태 등 핵심 메타데이터 포함</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Entity (Session) -> SessionDto -> Service/Controller
 *
 * <p>
 * 부작용: 없음
 *
 * Service DTO containing session information.
 * 
 * <p>
 * This DTO is used in the service layer when transferring session information.
 * Converted from Entity and can be used by other services that need session
 * information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionDto {

    /** Session ID. */
    private Long id;

    /** Company ID that owns this session. */
    private Long companyId;

    /** User ID who created this session. */
    private Long createdById;

    /** Department ID this session belongs to (nullable). */
    private Long departmentId;

    /** Current session status. */
    private SessionStatus status;

    /** Time when the session was created. */
    private LocalDateTime createdAt;

    /** Time when the session was last updated. */
    private LocalDateTime updatedAt;

    /**
     * Creates a SessionDto from a Session entity.
     * 
     * @param session Session entity (must not be null)
     * @return Created SessionDto
     */
    public static SessionDto of(Session session) {
        if (session == null) {
            return null;
        }

        return SessionDto.builder()
                .id(session.getId())
                .companyId(session.getCompany() != null ? session.getCompany().getId() : null)
                .createdById(session.getCreatedBy() != null ? session.getCreatedBy().getId() : null)
                .departmentId(session.getDepartment() != null ? session.getDepartment().getId() : null)
                .status(session.getStatus())
                .createdAt(session.getCreatedAt())
                .updatedAt(session.getUpdatedAt())
                .build();
    }
}
