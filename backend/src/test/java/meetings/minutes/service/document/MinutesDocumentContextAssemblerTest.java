package meetings.minutes.service.document;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.minutes.entity.Minutes;
import meetings.minutes.repository.MinutesRepository;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import meetings.session.validator.SessionValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinutesDocumentContextAssemblerTest {

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private MinutesRepository minutesRepository;

    @Mock
    private SessionValidator sessionValidator;

    private MinutesDocumentContextAssembler assembler;

    @BeforeEach
    void setUp() {
        assembler = new MinutesDocumentContextAssembler(
                sessionRepository,
                minutesRepository,
                sessionValidator,
                new ObjectMapper()
        );
    }

    @Test
    @DisplayName("세션 권한 검증 후 최신 minutes 스냅샷을 조립한다")
    void assemble_buildsSnapshotWithLatestMinutes() {
        User user = User.builder()
                .email("owner@acme.com")
                .username("owner")
                .password("pw")
                .build();
        user.setId(7L);

        Company company = Company.builder().name("ACME").build();
        company.setId(9L);

        Session session = Session.builder()
                .company(company)
                .createdBy(user)
                .build();
        session.setId(30L);

        ObjectNode additionalFields = new ObjectMapper().createObjectNode();
        additionalFields.put("custom_a", "값A");
        additionalFields.put("custom_b", "값B");

        Minutes minutes = Minutes.builder()
                .session(session)
                .createdBy(user)
                .title("제목")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 15, 0))
                .departmentName("개발팀")
                .author("홍길동")
                .meetingOverview("회의 개요")
                .summary("요약")
                .meetingContent("본문")
                .participantsJson(List.of("참석자1", "참석자2"))
                .decisionsJson(List.of("결정1"))
                .sectionOrders(List.of("summary", "custom_a"))
                .additionalFieldsJson(additionalFields)
                .logPosition("top-left")
                .companyHeaderCenterText("플레이콘 회의 기록 문서")
                .documentSeparatorStyle(DocumentSeparatorStyle.DASH_DOT_DOT)
                .build();
        minutes.setId(401L);
        minutes.setLogoFileId(999L);

        when(sessionRepository.findById(30L)).thenReturn(Optional.of(session));
        doNothing().when(sessionValidator).validateSessionOwnership(session, 7L);
        when(minutesRepository.findTopBySessionIdOrderByUpdatedAtDescIdDesc(30L)).thenReturn(Optional.of(minutes));

        MinutesViewSnapshot snapshot = assembler.assemble(user, 30L);

        assertThat(snapshot.getSessionId()).isEqualTo(30L);
        assertThat(snapshot.getMinutesId()).isEqualTo(401L);
        assertThat(snapshot.getTitle()).isEqualTo("제목");
        assertThat(snapshot.getParticipants()).containsExactly("참석자1", "참석자2");
        assertThat(snapshot.getDecisions()).containsExactly("결정1");
        assertThat(snapshot.getCustomFields()).containsEntry("custom_a", "값A");
        assertThat(snapshot.getLogoFileId()).isEqualTo(999L);
        assertThat(snapshot.getLogoPosition()).isEqualTo("top-left");
        assertThat(snapshot.getCompanyHeaderCenterText()).isEqualTo("플레이콘 회의 기록 문서");
        assertThat(snapshot.getDocumentSeparatorStyle()).isEqualTo(DocumentSeparatorStyle.DASH_DOT_DOT);

        verify(sessionValidator).validateSessionOwnership(session, 7L);
        verify(minutesRepository).findTopBySessionIdOrderByUpdatedAtDescIdDesc(30L);
    }
}
