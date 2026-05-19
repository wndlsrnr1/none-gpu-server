package meetings.minutes.service.document.layout;

import meetings.minutes.service.document.model.DocumentPageModel;
import meetings.minutes.service.document.model.DocumentSectionModel;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ViewPaginationEngineTest {

    private final ViewPaginationEngine paginationEngine = new ViewPaginationEngine(new ViewSectionChunker());

    @Test
    @DisplayName("빈 회의록 스냅샷이면 단일 빈 페이지를 반환한다")
    void paginate_returnsSingleEmptyPage_whenSnapshotHasNoVisibleSection() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(10L)
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .sectionOrders(List.of())
                .customFields(Map.of())
                .build();

        List<DocumentPageModel> pages = paginationEngine.paginate(snapshot);

        assertThat(pages).hasSize(1);
        assertThat(pages.get(0).isFirstPage()).isTrue();
        assertThat(pages.get(0).isLastPage()).isTrue();
        assertThat(pages.get(0).getSections()).isEmpty();
    }

    @Test
    @DisplayName("긴 summary는 chunk로 분할되고 여러 페이지로 나뉜다")
    void paginate_splitsLongSummaryIntoChunks_andCreatesMultiPages() {
        String longSummary = "요약 ".repeat(2400);

        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(10L)
                .summary(longSummary)
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .sectionOrders(List.of("summary"))
                .customFields(Map.of())
                .build();

        List<DocumentPageModel> pages = paginationEngine.paginate(snapshot);

        assertThat(pages.size()).isGreaterThan(1);
        List<DocumentSectionModel> summarySections = pages.stream()
                .flatMap(page -> page.getSections().stream())
                .filter(section -> "summary".equals(section.getSectionKey()))
                .toList();
        assertThat(summarySections).isNotEmpty();
        assertThat(summarySections.get(0).getChunkTotal()).isGreaterThan(1);
    }

    @Test
    @DisplayName("sectionOrders 별칭과 custom field를 함께 해석한다")
    void paginate_resolvesAliasesAndCustomSectionOrder() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(10L)
                .meetingOverview("회의 개요 텍스트")
                .summary("요약 텍스트")
                .remarks("비고 텍스트")
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .sectionOrders(List.of("meeting_overview", "비고", "custom_note"))
                .customFields(Map.of(
                        "custom_note", "커스텀 본문",
                        "empty_field", "   "
                ))
                .build();

        List<DocumentPageModel> pages = paginationEngine.paginate(snapshot);

        List<DocumentSectionModel> allSections = pages.stream()
                .flatMap(page -> page.getSections().stream())
                .toList();
        assertThat(allSections).isNotEmpty();
        assertThat(allSections.stream().map(DocumentSectionModel::getSectionKey)).contains("meetingOverview", "remarks", "custom");
        assertThat(allSections.stream().anyMatch(section -> "empty_field".equals(section.getHeadingKey()))).isFalse();
    }

    @Test
    @DisplayName("기본 순서에서 비고는 마지막 기본 섹션으로 배치된다")
    void paginate_appendsRemarksLastInDefaultBaseOrder() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(10L)
                .participants(List.of("참석자"))
                .summary("요약")
                .decisions(List.of("결정"))
                .schedules(List.of(MinutesViewSnapshot.ScheduleSnapshot.builder().name("일정").build()))
                .meetingContent("회의 내용")
                .remarks("비고")
                .sectionOrders(List.of())
                .customFields(Map.of())
                .build();

        List<String> sectionKeys = paginationEngine.paginate(snapshot).stream()
                .flatMap(page -> page.getSections().stream())
                .map(DocumentSectionModel::getSectionKey)
                .distinct()
                .toList();

        assertThat(sectionKeys).containsExactly("participants", "summary", "decisions", "schedules", "meetingContent", "remarks");
    }

    @Test
    @DisplayName("향후 일정은 항목 단위 블록으로 분할되어야 한다")
    void paginate_splitsSchedulesIntoItemBlocks() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(10L)
                .participants(List.of("참석자"))
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("일정 1")
                                .dueAt(LocalDateTime.of(2026, 2, 18, 12, 1))
                                .assignee("담당자A")
                                .build(),
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("일정 2")
                                .dueAt(LocalDateTime.of(2026, 2, 19, 9, 0))
                                .assignee("담당자B")
                                .build(),
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("일정 3")
                                .build()
                ))
                .decisions(List.of())
                .sectionOrders(List.of("participants", "schedules"))
                .customFields(Map.of())
                .build();

        List<DocumentPageModel> pages = paginationEngine.paginate(snapshot);

        List<DocumentSectionModel> scheduleSections = pages.stream()
                .flatMap(page -> page.getSections().stream())
                .filter(section -> "schedules".equals(section.getSectionKey()))
                .toList();

        assertThat(scheduleSections).hasSize(3);
        assertThat(scheduleSections).extracting(DocumentSectionModel::getChunkIndex).containsExactly(0, 1, 2);
        assertThat(scheduleSections).extracting(DocumentSectionModel::getChunkTotal).containsOnly(3);
    }

    @Test
    @DisplayName("남은 공간이 충분하면 향후 일정 첫 항목은 현재 페이지에 배치되어야 한다")
    void paginate_keepsFirstScheduleItemOnCurrentPageWhenSpaceRemains() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(10L)
                .summary("요약 ".repeat(190))
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("향후 일정 1")
                                .dueAt(LocalDateTime.of(2026, 2, 18, 12, 1))
                                .assignee("주인국")
                                .build(),
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("향후 일정 2")
                                .build()
                ))
                .participants(List.of())
                .decisions(List.of())
                .sectionOrders(List.of("summary", "schedules"))
                .customFields(Map.of())
                .build();

        List<DocumentPageModel> pages = paginationEngine.paginate(snapshot);

        assertThat(pages).hasSizeGreaterThanOrEqualTo(2);
        boolean hasScheduleOnFirstPage = pages.get(0).getSections().stream()
                .anyMatch(section -> "schedules".equals(section.getSectionKey()));
        assertThat(hasScheduleOnFirstPage).isTrue();
    }
}
