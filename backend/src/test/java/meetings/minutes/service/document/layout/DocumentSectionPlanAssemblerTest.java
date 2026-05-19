package meetings.minutes.service.document.layout;

import meetings.minutes.service.document.model.DocumentFlowSection;
import meetings.minutes.service.document.model.DocumentSectionPlan;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentSectionPlanAssemblerTest {

    private final DocumentSectionPlanAssembler assembler = new DocumentSectionPlanAssembler();

    @Test
    @DisplayName("flow section plan은 기본 섹션 순서와 커스텀 필드 순서를 보존한다")
    void assemble_preservesBaseAndCustomSectionOrder() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .participants(List.of("참석자"))
                .summary("요약")
                .meetingContent("본문")
                .decisions(List.of("결정"))
                .schedules(List.of(MinutesViewSnapshot.ScheduleSnapshot.builder()
                        .name("일정")
                        .dueAt(LocalDateTime.of(2026, 5, 19, 10, 0))
                        .build()))
                .sectionOrders(List.of("meetingContent", "결정 사항", "인사이트", "summary"))
                .customFields(Map.of("인사이트", "인사이트 내용"))
                .build();

        DocumentSectionPlan plan = assembler.assemble(snapshot);

        assertThat(plan.getSections())
                .extracting(DocumentFlowSection::getSectionKey)
                .containsSubsequence("meetingContent", "decisions", "custom", "summary");
        assertThat(plan.getSections())
                .filteredOn(section -> "custom".equals(section.getSectionKey()))
                .extracting(DocumentFlowSection::getHeadingKey)
                .containsExactly("인사이트");
    }

    @Test
    @DisplayName("flow section plan은 빈 섹션을 제외하고 결정 사항과 일정을 보존한다")
    void assemble_omitsBlankSectionsAndKeepsListContent() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .participants(List.of(" ", "참석자"))
                .summary(" ")
                .meetingContent("본문")
                .decisions(List.of(" ", "결정 A", "결정 B"))
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder().name(" ").build(),
                        MinutesViewSnapshot.ScheduleSnapshot.builder().name("일정 A").assignee("담당자").build()
                ))
                .sectionOrders(List.of("participants", "summary", "decisions", "schedules", "meetingContent"))
                .customFields(Map.of("빈 커스텀", " "))
                .build();

        DocumentSectionPlan plan = assembler.assemble(snapshot);

        assertThat(plan.getSections()).extracting(DocumentFlowSection::getSectionKey)
                .containsExactly("participants", "decisions", "schedules", "meetingContent");
        DocumentFlowSection decisions = sectionByKey(plan, "decisions");
        DocumentFlowSection schedules = sectionByKey(plan, "schedules");
        assertThat(decisions.getDecisions()).containsExactly("결정 A", "결정 B");
        assertThat(schedules.getSchedules()).hasSize(1);
        assertThat(schedules.getSchedules().get(0).getName()).isEqualTo("일정 A");
    }

    @Test
    @DisplayName("flow section plan은 긴 본문을 PDF chunk 크기로 자르지 않는다")
    void assemble_keepsLongTextAsSingleFlowSection() {
        String longContent = "회의 내용 ".repeat(120);
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .meetingContent(longContent)
                .sectionOrders(List.of("meetingContent"))
                .customFields(Map.of())
                .build();

        DocumentSectionPlan plan = assembler.assemble(snapshot);

        assertThat(plan.getSections()).hasSize(1);
        assertThat(plan.getSections().get(0).getText()).isEqualTo(longContent.trim());
        assertThat(plan.getSections().get(0).getText().length()).isGreaterThan(360);
    }

    private DocumentFlowSection sectionByKey(DocumentSectionPlan plan, String sectionKey) {
        return plan.getSections().stream()
                .filter(section -> sectionKey.equals(section.getSectionKey()))
                .findFirst()
                .orElseThrow();
    }
}
