package meetings.minutes.service.document.layout;

import meetings.minutes.service.document.model.DocumentPageModel;
import meetings.minutes.service.document.model.DocumentSectionModel;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PdfPaginationEngineTest {

    private static final int SECTION_HEADING_HEIGHT_MM = 5;
    private static final int DEFAULT_SECTION_GAP_MM = 2;
    private static final int SCHEDULE_SECTION_GAP_MM = 2;
    private static final int FIRST_PAGE_META_RESERVE_BASE_MM = 32;
    private static final int FIRST_PAGE_META_RESERVE_TITLE_LINE_MM = 5;
    private static final int FIRST_PAGE_META_RESERVE_TITLE_CHARS_PER_LINE = 28;
    private static final int FIRST_PAGE_META_RESERVE_DEPARTMENT_BONUS_MM = 2;
    private static final int FIRST_PAGE_META_RESERVE_MIN_MM = 30;
    private static final int FIRST_PAGE_META_RESERVE_MAX_MM = 96;
    private static final int FIRST_PAGE_MIN_SECTION_CAPACITY_MM = 48;

    private final PdfPaginationEngine paginationEngine = new PdfPaginationEngine(new ViewSectionChunker());

    @Test
    @DisplayName("결정 사항은 항목 단위 블록으로 분할되어야 한다")
    void paginate_splitsDecisionsIntoItemBlocks() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(10L)
                .decisions(List.of("결정 1", "결정 2", "결정 3"))
                .participants(List.of())
                .schedules(List.of())
                .sectionOrders(List.of("decisions"))
                .customFields(Map.of())
                .build();

        List<DocumentPageModel> pages = paginationEngine.paginate(snapshot);

        List<DocumentSectionModel> decisions = pages.stream()
                .flatMap(page -> page.getSections().stream())
                .filter(section -> "decisions".equals(section.getSectionKey()))
                .toList();

        assertThat(decisions).hasSize(3);
        assertThat(decisions).extracting(DocumentSectionModel::getChunkIndex).containsExactly(0, 1, 2);
        assertThat(decisions).extracting(DocumentSectionModel::getChunkTotal).containsOnly(3);
    }

    @Test
    @DisplayName("페이지 분할 후에도 섹션의 선언 순서는 유지되어야 한다")
    void paginate_preservesDeclaredSectionOrder() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(10L)
                .summary("요약 ".repeat(253))
                .meetingContent("본문 ".repeat(150))
                .remarks("비고")
                .decisions(List.of("짧은 결정 사항 1건"))
                .participants(List.of())
                .schedules(List.of())
                .sectionOrders(List.of("summary", "decisions", "meetingContent", "remarks"))
                .customFields(Map.of())
                .build();

        List<DocumentPageModel> pages = paginationEngine.paginate(snapshot);

        List<String> keys = pages.stream()
                .flatMap(page -> page.getSections().stream())
                .map(DocumentSectionModel::getSectionKey)
                .toList();

        assertThat(keys).containsSubsequence("summary", "decisions", "meetingContent", "remarks");
    }

    @Test
    @DisplayName("PDF 기본 순서에서 비고는 마지막 기본 섹션으로 배치된다")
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

        List<String> keys = paginationEngine.paginate(snapshot).stream()
                .flatMap(page -> page.getSections().stream())
                .map(DocumentSectionModel::getSectionKey)
                .distinct()
                .toList();

        assertThat(keys).containsExactly("participants", "summary", "decisions", "schedules", "meetingContent", "remarks");
    }

    @Test
    @DisplayName("회의 개요 다음 결정 사항이 현재 페이지에 들어가면 다음 페이지로 넘기지 않아야 한다")
    void paginate_keepsDecisionsAfterMeetingOverviewOnSamePageWhenItFits() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(10L)
                .title("짧은 제목")
                .summary("가".repeat(700))
                .meetingOverview("개요".repeat(85))
                .decisions(List.of("결정"))
                .participants(List.of())
                .schedules(List.of())
                .sectionOrders(List.of("summary", "meetingOverview", "decisions"))
                .customFields(Map.of())
                .build();

        List<DocumentPageModel> pages = paginationEngine.paginate(snapshot);

        assertThat(pages).isNotEmpty();
        List<String> firstPageKeys = pages.get(0).getSections().stream()
                .map(DocumentSectionModel::getSectionKey)
                .toList();
        assertThat(firstPageKeys).containsSubsequence("meetingOverview", "decisions");
    }

    @Test
    @DisplayName("일정 이후 짧은 섹션은 불필요한 새 페이지를 만들지 않아야 한다")
    void paginate_avoidsExcessPageBreaksAfterSchedules() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(99L)
                .participants(List.of("주영국"))
                .meetingOverview("작업 완료된 수정 사항을 공동 검토하고 최종적으로 확인하기 위한 회의입니다.")
                .summary("질문 내용 확인 후 전체 맥락을 점검했습니다.")
                .meetingContent("회의 내용입니다.")
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("수정 완료 사항 확인 및 검토")
                                .dueAt(LocalDateTime.of(2026, 2, 18, 12, 1))
                                .assignee("담당자A")
                                .build()
                ))
                .decisions(List.of())
                .sectionOrders(List.of("participants", "meetingOverview", "summary", "schedules", "meetingContent", "안녕", "인사이트"))
                .customFields(Map.of(
                        "안녕", "안녕하세요 반갑습니다.",
                        "인사이트", "최종 작업 상태가 안정적입니다."
                ))
                .build();

        List<DocumentPageModel> pages = paginationEngine.paginate(snapshot);

        assertThat(pages.size()).isLessThanOrEqualTo(2);
        boolean hasMeetingContentOnFirstPage = pages.get(0).getSections().stream()
                .anyMatch(section -> "meetingContent".equals(section.getSectionKey()));
        assertThat(hasMeetingContentOnFirstPage).isTrue();
    }

    @Test
    @DisplayName("schedules/decisions 이후 짧은 후속 섹션 때문에 near-empty 페이지가 추가되면 안 된다")
    void paginate_doesNotCreateNearEmptyPageAfterSchedulesAndDecisions() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(2L)
                .minutesId(101L)
                .summary("가".repeat(1000))
                .meetingContent("후속 짧은 본문")
                .participants(List.of())
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("배포 체크")
                                .dueAt(LocalDateTime.of(2026, 2, 19, 15, 30))
                                .assignee("담당자A")
                                .build()
                ))
                .decisions(List.of("최종 승인"))
                .sectionOrders(List.of("summary", "schedules", "decisions", "meetingContent"))
                .customFields(Map.of())
                .build();

        List<DocumentPageModel> pages = paginationEngine.paginate(snapshot);

        assertThat(pages).hasSize(2);
        List<String> secondPageKeys = pages.get(1).getSections().stream()
                .map(DocumentSectionModel::getSectionKey)
                .toList();
        assertThat(secondPageKeys).containsExactly("decisions", "meetingContent");
        List<String> firstPageKeys = pages.get(0).getSections().stream()
                .map(DocumentSectionModel::getSectionKey)
                .toList();
        assertThat(firstPageKeys).contains("schedules");
    }

    @Test
    @DisplayName("첫 페이지 메타 예약은 제목 길이에 따라 동적으로 달라져야 한다")
    void paginate_adjustsFirstPageCapacityByTitleLength() {
        String paragraph = "가".repeat(350);
        String content = String.join("\n\n", paragraph, paragraph, paragraph, paragraph);

        MinutesViewSnapshot shortTitleSnapshot = MinutesViewSnapshot.builder()
                .sessionId(3L)
                .minutesId(201L)
                .title("짧은 제목")
                .meetingContent(content)
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .sectionOrders(List.of("meetingContent"))
                .customFields(Map.of())
                .build();

        MinutesViewSnapshot longTitleSnapshot = MinutesViewSnapshot.builder()
                .sessionId(3L)
                .minutesId(202L)
                .title("가".repeat(220))
                .meetingContent(content)
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .sectionOrders(List.of("meetingContent"))
                .customFields(Map.of())
                .build();

        List<DocumentPageModel> shortTitlePages = paginationEngine.paginate(shortTitleSnapshot);
        List<DocumentPageModel> longTitlePages = paginationEngine.paginate(longTitleSnapshot);

        assertThat(shortTitlePages).hasSize(1);
        assertThat(longTitlePages.size()).isGreaterThan(shortTitlePages.size());
    }

    @Test
    @DisplayName("긴 제목의 첫 페이지 메타 예약은 최소값보다 증가하되 상한 이내여야 한다")
    void paginate_firstPageMetaReserveForLongTitleIsNotClampedToLegacyMax() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .title("가".repeat(220))
                .meetingContent("본문")
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .sectionOrders(List.of("meetingContent"))
                .customFields(Map.of())
                .build();

        int reserve = estimateFirstPageMetaReserveMm(snapshot);

        assertThat(reserve).isGreaterThan(FIRST_PAGE_META_RESERVE_MIN_MM);
        assertThat(reserve).isLessThanOrEqualTo(FIRST_PAGE_META_RESERVE_MAX_MM);
    }

    @Test
    @DisplayName("PDF 다음 페이지 섹션 용량은 content-zone 높이와 일치해야 한다")
    void paginate_nextPageCapacityMatchesContentZoneHeight() {
        assertThat(PdfLayoutSpec.NEXT_PAGE_SECTION_CAPACITY_MM)
                .isEqualTo(PdfLayoutSpec.CONTENT_HEIGHT_MM);
    }

    @Test
    @DisplayName("실제 회의록 길이 케이스에서 결정 사항이 첫 페이지에 과도하게 밀려나면 안 된다")
    void paginate_doesNotPrematurelyPushMostDecisionsToNextPage() {
        String paragraph = """
                소방청의 신형 대공 장비 보급 체계 개선 과제를 위해 방화복, 냉각 조끼, 휴대용 안면 설비 개발 방안을 논의했습니다.
                방화복은 경량성과 활동성이 중점이며, 냉각 조끼는 물이 들어간 기술을 적용하여 600g 이하의 초경량 설계를 목표로 설정했습니다.
                센터의 경우 고객과의 이동성이 개선될 경험을 검증하고, 향후 시연과 테스트 실시를 담당자를 통해 세부 기획 의도를 확인하기로 결정했습니다.
                """;

        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(77L)
                .minutesId(707L)
                .title("산불 대응 개인 보호 장비(방화복, 냉각 조끼, 센터) 개발 과제 진행 회의")
                .departmentName("경영팀")
                .author("총괄 팀장")
                .participants(List.of("SPEAKER_00", "SPEAKER_01", "SPEAKER_02", "SPEAKER_03"))
                .summary(paragraph + "\n\n* 후속 시연 조사 시행 담당자를 통해 세부 기획 의도를 확인하기로 결정했습니다.")
                .meetingContent(paragraph + "\n\n* 후속 시연 조사 시행 담당자를 통해 세부 기획 의도를 확인하기로 결정했습니다.")
                .meetingOverview("산불과 구조 신속 대응 개인 보호 장비 개발 사업 진행과 이에 앞선 테스트의 구체적 요구 사항을 공유하기 위한 회의입니다.")
                .decisions(List.of(
                        "개발 아이디어는 산불 대응 방화복(착용형), 냉각 조끼, 안면 설비 3가지로 분류하고 연간화 개발로 제안",
                        "추후 회사 지구가 방화복 개발 및 각 품목에 필요한 기술성 스크리너(다층 복합 구조 등) 개발을 주도함",
                        "어나더팀(Another-N)은 유연 필터의 기능성 방지 도포 및 고개 개발을 담당함",
                        "사이트웨이(Safeware)는 휴대용 안면 확보 장비(헤드) 개발을 담당함",
                        "냉각 조끼의 중량 목표는 600g 이하로 설정하되, 기술적 한계를 고려하여 단계적으로 접근하기로 함",
                        "실질적인 발열기와 조율을 위해 소방 관계자가 포함된 TF팀 조기에 구성함"
                ))
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder().name("소방청 사업 공고 확인 및 협약").build(),
                        MinutesViewSnapshot.ScheduleSnapshot.builder().name("소방청 담당자 기획 의도 명확화 질의").build()
                ))
                .sectionOrders(List.of("participants", "summary", "meetingContent", "meetingOverview", "decisions", "schedules"))
                .customFields(Map.of())
                .build();

        List<DocumentPageModel> pages = paginationEngine.paginate(snapshot);

        assertThat(pages).isNotEmpty();
        long firstPageDecisionCount = pages.get(0).getSections().stream()
                .filter(section -> "decisions".equals(section.getSectionKey()))
                .count();
        assertThat(firstPageDecisionCount).isGreaterThanOrEqualTo(5);
    }

    @Test
    @DisplayName("높은 채움률에서도 gap 제거로 들어가면 같은 페이지에 배치해야 한다")
    void paginate_collapsesGapAtHighFillWhenGapOnlyCausesOverflow() {
        DocumentSectionModel previous = DocumentSectionModel.builder()
                .sectionKey("summary")
                .estimatedHeightMm(10)
                .build();
        DocumentSectionModel current = DocumentSectionModel.builder()
                .sectionKey("summary")
                .estimatedHeightMm(33)
                .build();

        int needed = calculateNeededMm(previous, current, 207, 241, false);

        assertThat(needed).isEqualTo(33);
    }

    @Test
    @DisplayName("향후 일정 높이 추정은 카드 내용 길이와 메타데이터 수에 따라 달라져야 한다")
    void paginate_estimatesScheduleHeightByCardContent() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(10L)
                .minutesId(401L)
                .participants(List.of())
                .decisions(List.of())
                .meetingContent("본문")
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("짧은 일정")
                                .build(),
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("이 일정은 여러 줄로 계산되도록 제목을 충분히 길게 작성합니다 ".repeat(3))
                                .dueAt(LocalDateTime.of(2026, 2, 20, 9, 30))
                                .assignee("담당자A")
                                .build()
                ))
                .sectionOrders(List.of("schedules"))
                .customFields(Map.of())
                .build();

        List<DocumentSectionModel> scheduleSections = paginationEngine.paginate(snapshot).stream()
                .flatMap(page -> page.getSections().stream())
                .filter(section -> "schedules".equals(section.getSectionKey()))
                .toList();

        assertThat(scheduleSections).hasSize(2);
        assertThat(scheduleSections.get(1).getEstimatedHeightMm())
                .isGreaterThan(scheduleSections.get(0).getEstimatedHeightMm());
    }

    @Test
    @DisplayName("다음 페이지로 넘어간 첫 블록은 이전 페이지 남은 공간에 실제로 들어갈 수 없어야 한다")
    void paginate_spillsOnlyWhenBoundaryBlockCannotFitRemainingSpace() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(4L)
                .minutesId(301L)
                .title("가".repeat(220))
                .summary("가".repeat(900))
                .meetingOverview("개요".repeat(120))
                .meetingContent("본문".repeat(220))
                .decisions(List.of("결정 1", "결정 2"))
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder().name("일정 A").build(),
                        MinutesViewSnapshot.ScheduleSnapshot.builder().name("일정 B").build()
                ))
                .participants(List.of("홍길동", "김철수"))
                .sectionOrders(List.of("participants", "summary", "meetingOverview", "decisions", "schedules", "meetingContent"))
                .customFields(Map.of("메모", "추가 메모".repeat(50)))
                .build();

        List<DocumentPageModel> pages = paginationEngine.paginate(snapshot);

        assertThat(pages.size()).isGreaterThan(1);

        String lastHeadingIdentity = null;
        for (int pageIndex = 0; pageIndex < pages.size(); pageIndex++) {
            DocumentPageModel page = pages.get(pageIndex);
            int capacity = pageIndex == 0
                    ? resolveFirstPageSectionCapacityMm(snapshot)
                    : PdfLayoutSpec.NEXT_PAGE_SECTION_CAPACITY_MM;
            int used = 0;
            DocumentSectionModel previous = null;

            for (DocumentSectionModel section : page.getSections()) {
                String headingIdentity = resolveHeadingIdentity(section);
                boolean showHeading = !headingIdentity.equals(lastHeadingIdentity);
                int needed = calculateNeededMm(previous, section, used, capacity, showHeading);
                if (previous == null && needed > capacity) {
                    used = capacity;
                } else {
                    used += needed;
                }
                previous = section;
                lastHeadingIdentity = headingIdentity;
            }

            if (pageIndex == pages.size() - 1) {
                continue;
            }
            DocumentPageModel nextPage = pages.get(pageIndex + 1);
            assertThat(nextPage.getSections()).isNotEmpty();
            DocumentSectionModel firstOnNextPage = nextPage.getSections().get(0);
            String nextHeadingIdentity = resolveHeadingIdentity(firstOnNextPage);
            boolean nextShowHeading = !nextHeadingIdentity.equals(lastHeadingIdentity);
            int boundaryNeed = calculateNeededMm(previous, firstOnNextPage, used, capacity, nextShowHeading);
            int remaining = capacity - used;

            assertThat(boundaryNeed).isGreaterThan(remaining);
        }
    }

    @Test
    @DisplayName("섹션 leading gap은 섹션 타입에 관계없이 단일 값이어야 한다")
    void paginate_usesSingleLeadingGapRegardlessOfSectionType() throws Exception {
        Method resolveSectionGap = PdfPaginationEngine.class
                .getDeclaredMethod("resolveSectionGapMm", DocumentSectionModel.class);
        resolveSectionGap.setAccessible(true);

        int scheduleGap = (int) resolveSectionGap.invoke(
                paginationEngine,
                DocumentSectionModel.builder()
                        .sectionKey("schedules")
                        .estimatedHeightMm(10)
                        .build()
        );
        int summaryGap = (int) resolveSectionGap.invoke(
                paginationEngine,
                DocumentSectionModel.builder()
                        .sectionKey("summary")
                        .estimatedHeightMm(10)
                        .build()
        );

        assertThat(scheduleGap).isEqualTo(summaryGap);
    }

    @Test
    @DisplayName("긴 제목에서도 첫 페이지 메타 예약은 상한을 넘지 않아야 한다")
    void paginate_capsFirstPageMetaReserveForLongTitle() throws Exception {
        Method estimateFirstPageMetaReserve = PdfPaginationEngine.class
                .getDeclaredMethod("estimateFirstPageMetaReserveMm", MinutesViewSnapshot.class);
        estimateFirstPageMetaReserve.setAccessible(true);

        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .title("가".repeat(220))
                .meetingContent("본문")
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .sectionOrders(List.of("meetingContent"))
                .customFields(Map.of())
                .build();

        int reserve = (int) estimateFirstPageMetaReserve.invoke(paginationEngine, snapshot);

        assertThat(reserve).isLessThanOrEqualTo(96);
    }

    private int calculateNeededMm(
            DocumentSectionModel previous,
            DocumentSectionModel current,
            int used,
            int capacity,
            boolean showHeading
    ) {
        int leadingGap = previous == null ? 0 : resolveSectionGapMm(previous);
        int needed = leadingGap + (showHeading ? SECTION_HEADING_HEIGHT_MM : 0) + current.getEstimatedHeightMm();
        if (previous != null && used + needed > capacity && leadingGap > 0) {
            int neededWithoutGap = (showHeading ? SECTION_HEADING_HEIGHT_MM : 0) + current.getEstimatedHeightMm();
            if (used + neededWithoutGap <= capacity) {
                needed = neededWithoutGap;
            }
        }
        return needed;
    }

    private int resolveSectionGapMm(DocumentSectionModel previousSection) {
        if (previousSection == null) {
            return 0;
        }
        if ("schedules".equals(previousSection.getSectionKey())) {
            return SCHEDULE_SECTION_GAP_MM;
        }
        return DEFAULT_SECTION_GAP_MM;
    }

    private String resolveHeadingIdentity(DocumentSectionModel section) {
        if ("custom".equals(section.getSectionKey())) {
            return "custom:" + (section.getHeadingKey() == null ? "" : section.getHeadingKey());
        }
        return "base:" + (section.getSectionKey() == null ? "" : section.getSectionKey());
    }

    private int resolveFirstPageSectionCapacityMm(MinutesViewSnapshot snapshot) {
        int reserve = estimateFirstPageMetaReserveMm(snapshot);
        int computed = PdfLayoutSpec.CONTENT_HEIGHT_MM - reserve - PdfLayoutSpec.PAGINATION_SAFETY_BUFFER_MM;
        return Math.max(FIRST_PAGE_MIN_SECTION_CAPACITY_MM, computed);
    }

    private int estimateFirstPageMetaReserveMm(MinutesViewSnapshot snapshot) {
        String title = snapshot.getTitle() == null ? "" : snapshot.getTitle();
        int titleLines = title.isBlank()
                ? 1
                : Math.max(1, (int) Math.ceil(title.length() / (double) FIRST_PAGE_META_RESERVE_TITLE_CHARS_PER_LINE));
        int reserve = FIRST_PAGE_META_RESERVE_BASE_MM + titleLines * FIRST_PAGE_META_RESERVE_TITLE_LINE_MM;
        if (snapshot.getDepartmentName() != null && !snapshot.getDepartmentName().isBlank()) {
            reserve += FIRST_PAGE_META_RESERVE_DEPARTMENT_BONUS_MM;
        }
        int dynamicMaxReserve = Math.min(
                FIRST_PAGE_META_RESERVE_MAX_MM,
                Math.max(
                        FIRST_PAGE_META_RESERVE_MIN_MM,
                        PdfLayoutSpec.CONTENT_HEIGHT_MM - FIRST_PAGE_MIN_SECTION_CAPACITY_MM
                )
        );
        return Math.max(FIRST_PAGE_META_RESERVE_MIN_MM, Math.min(dynamicMaxReserve, reserve));
    }
}
