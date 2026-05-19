package meetings.minutes.service.document.renderer.html;

import meetings.minutes.service.document.layout.PdfLayoutSpec;
import meetings.minutes.service.document.model.DocumentPageModel;
import meetings.minutes.service.document.model.DocumentSectionModel;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.minutes.service.document.renderer.model.PdfRenderOptions;
import meetings.common.document.DocumentSeparatorStyle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PdfHtmlTemplateBuilderTest {

    private final PdfHtmlTemplateBuilder builder = new PdfHtmlTemplateBuilder();

    @Test
    @DisplayName("페이지별 표준 zone(top/content/bottom)과 첫 페이지 메타 1회 규칙을 만족해야 한다")
    void build_rendersPageZonesAndFirstPageMetaExactlyOnce() {
        MinutesViewSnapshot snapshot = sampleSnapshot();
        List<DocumentPageModel> pages = samplePages();

        String html = builder.build(
                snapshot,
                pages,
                new byte[]{1, 2, 3},
                "image/png",
                "top-left",
                PdfRenderOptions.empty()
        );

        assertThat(countOccurrences(html, "class='pdf-page")).isEqualTo(2);
        assertThat(html).contains("class='top-margin-zone'");
        assertThat(html).contains("class='content-zone'");
        assertThat(html).contains("class='bottom-margin-zone'");
        assertThat(html).contains("height: 28mm;");
        assertThat(html).contains("padding: 4mm 22mm 2mm;");
        assertThat(html).contains("padding: 0 22mm;");
        assertThat(html).contains("height: %dmm;".formatted(PdfLayoutSpec.CONTENT_HEIGHT_MM));
        assertThat(countOccurrences(html, "class='first-page-meta'")).isEqualTo(1);
        assertThat(countOccurrences(html, "class='meta-author'")).isEqualTo(1);
        assertThat(html).contains("작성자");
        assertThat(html).contains("font-size: 21px;");
        assertThat(html).contains("font-size: 14px;");
        assertThat(html).doesNotContain("Meeting Flow 자동 생성");
        assertThat(html).doesNotContain("회의록 보고서");
    }

    @Test
    @DisplayName("PDF 템플릿 CSS는 OpenHTMLtoPDF 비호환 토큰을 포함하지 않아야 한다")
    void build_doesNotContainUnsupportedOpenHtmlToPdfCssTokens() {
        String html = builder.build(
                sampleSnapshot(),
                samplePages(),
                new byte[]{1, 2, 3},
                "image/png",
                "top-center",
                PdfRenderOptions.builder()
                        .headerText("HEADER")
                        .footerText("FOOTER")
                        .build()
        );

        assertThat(html).doesNotContain("display: flex;");
        assertThat(html).doesNotContain("display: inline-flex;");
        assertThat(html).doesNotContain("flex-direction:");
        assertThat(html).doesNotContain("justify-content:");
        assertThat(html).doesNotContain("gap:");
        assertThat(html).doesNotContain("flex-wrap:");
        assertThat(html).doesNotContain("align-items:");
        assertThat(html).doesNotContain("align-self:");
        assertThat(html).doesNotContain("object-fit:");
        assertThat(html).doesNotContain(":last-of-type");
        assertThat(html).doesNotContain("calc(");
        assertThat(html).doesNotContain("word-break:");
        assertThat(html).doesNotContain("line-break:");
        assertThat(html).doesNotContain("hyphens:");
        assertThat(html).doesNotContain("overflow-wrap:");
    }

    @Test
    @DisplayName("헤더/푸터는 옵션 값이 있을 때만 페이지별로 렌더되어야 한다")
    void build_rendersHeaderFooterOnlyWhenValuesExplicitlyProvided() {
        MinutesViewSnapshot snapshot = sampleSnapshot();
        List<DocumentPageModel> pages = samplePages();

        String htmlWithoutOptions = builder.build(
                snapshot,
                pages,
                null,
                null,
                "top-left",
                PdfRenderOptions.empty()
        );

        String htmlWithOptions = builder.build(
                snapshot,
                pages,
                null,
                null,
                "top-left",
                PdfRenderOptions.builder()
                        .headerText("회사 내부용")
                        .footerText("CONFIDENTIAL")
                        .build()
        );

        assertThat(htmlWithoutOptions).doesNotContain("class='page-header-text'");
        assertThat(htmlWithoutOptions).doesNotContain("class='page-footer-text'");

        assertThat(countOccurrences(htmlWithOptions, "class='page-header-text'"))
                .isEqualTo(2);
        assertThat(countOccurrences(htmlWithOptions, "class='page-footer-text'"))
                .isEqualTo(2);
        assertThat(htmlWithOptions).contains("회사 내부용");
        assertThat(htmlWithOptions).contains("CONFIDENTIAL");
    }

    @Test
    @DisplayName("첫 페이지 메타 하단 구분선은 snapshot 스타일을 따른다")
    void build_rendersDocumentSeparatorStyleFromSnapshot() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(2L)
                .title("검색 플랫폼 및 AI 서비스 활용 경험 및 사용성 비교 논의")
                .meetingAt(LocalDateTime.of(2026, 5, 15, 10, 0))
                .departmentName("개발팀")
                .author("주인국")
                .companyHeaderCenterText("플레이콘 회의 기록 문서")
                .documentSeparatorStyle(DocumentSeparatorStyle.DASH_DOT_DOT)
                .participants(List.of("표현준"))
                .decisions(List.of())
                .schedules(List.of())
                .customFields(Map.of())
                .build();

        String html = builder.build(snapshot, samplePages(), null, null, "top-center", PdfRenderOptions.empty());

        assertThat(html).contains("플레이콘 회의 기록 문서");
        assertThat(html).contains("class='document-separator separator-dash-dot-dot'");
        assertThat(html).contains("border-top-style: dashed;");
        assertThat(html).doesNotContain("border-bottom: 2px solid #111827");
    }

    @Test
    @DisplayName("로고는 content 영역이 아닌 margin zone 내부에서만 렌더되어야 한다")
    void build_rendersLogoInsideMarginZonesOnly() {
        MinutesViewSnapshot snapshot = sampleSnapshot();
        List<DocumentPageModel> pages = samplePages();

        String topLogoHtml = builder.build(
                snapshot,
                pages,
                new byte[]{1, 2, 3},
                "image/png",
                "top-center",
                PdfRenderOptions.empty()
        );

        String bottomLogoHtml = builder.build(
                snapshot,
                pages,
                new byte[]{1, 2, 3},
                "image/png",
                "bottom-right",
                PdfRenderOptions.empty()
        );

        assertThat(topLogoHtml).contains("class='top-margin-zone'");
        assertThat(topLogoHtml).contains("class='page-logo-slot top center'");
        assertThat(topLogoHtml).contains("<img class='page-logo'");
        assertThat(topLogoHtml).doesNotContain("position: fixed;");

        assertThat(bottomLogoHtml).contains("class='bottom-margin-zone'");
        assertThat(bottomLogoHtml).contains("class='page-logo-slot bottom right'");
        assertThat(bottomLogoHtml).contains("<img class='page-logo'");
        assertThat(bottomLogoHtml).doesNotContain("position: fixed;");
    }

    @Test
    @DisplayName("상단 로고는 하단 기준 간격에 맞게 아래로 보정되어야 한다")
    void build_appliesTopLogoAdjustmentWithoutMovingBottomLogo() {
        MinutesViewSnapshot snapshot = sampleSnapshot();
        List<DocumentPageModel> pages = samplePages();

        for (String topPosition : List.of("top-left", "top-center", "top-right")) {
            String topLogoHtml = builder.build(
                    snapshot,
                    pages,
                    new byte[]{1, 2, 3},
                    "image/png",
                    topPosition,
                    PdfRenderOptions.empty()
            );

            assertThat(topLogoHtml).contains("class='page-logo-slot top %s'".formatted(resolveHorizontal(topPosition)));
            assertThat(topLogoHtml).contains("margin-top: 8mm;");
            assertThat(topLogoHtml).contains("margin-bottom: 2mm;");
        }

        for (String bottomPosition : List.of("bottom-left", "bottom-center", "bottom-right")) {
            String bottomLogoHtml = builder.build(
                    snapshot,
                    pages,
                    new byte[]{1, 2, 3},
                    "image/png",
                    bottomPosition,
                    PdfRenderOptions.empty()
            );

            assertThat(bottomLogoHtml).contains("class='page-logo-slot bottom %s'".formatted(resolveHorizontal(bottomPosition)));
            assertThat(bottomLogoHtml).contains("margin-top: 2mm;");
        }
    }

    @Test
    @DisplayName("로고 좌중우 정렬은 이미지가 아니라 wrapper의 text-align으로 렌더되어야 한다")
    void build_rendersLogoHorizontalAlignmentOnWrapper() {
        MinutesViewSnapshot snapshot = sampleSnapshot();
        List<DocumentPageModel> pages = samplePages();

        assertThat(builder.build(snapshot, pages, new byte[]{1, 2, 3}, "image/png", "top-left", PdfRenderOptions.empty()))
                .contains("class='page-logo-slot top left'");
        assertThat(builder.build(snapshot, pages, new byte[]{1, 2, 3}, "image/png", "top-center", PdfRenderOptions.empty()))
                .contains("class='page-logo-slot top center'");
        assertThat(builder.build(snapshot, pages, new byte[]{1, 2, 3}, "image/png", "top-right", PdfRenderOptions.empty()))
                .contains("class='page-logo-slot top right'");
        assertThat(builder.build(snapshot, pages, new byte[]{1, 2, 3}, "image/png", "bottom-left", PdfRenderOptions.empty()))
                .contains("class='page-logo-slot bottom left'");
        assertThat(builder.build(snapshot, pages, new byte[]{1, 2, 3}, "image/png", "bottom-center", PdfRenderOptions.empty()))
                .contains("class='page-logo-slot bottom center'");
        assertThat(builder.build(snapshot, pages, new byte[]{1, 2, 3}, "image/png", "bottom-right", PdfRenderOptions.empty()))
                .contains("class='page-logo-slot bottom right'");

        String html = builder.build(snapshot, pages, new byte[]{1, 2, 3}, "image/png", "top-center", PdfRenderOptions.empty());

        assertThat(html).contains(".page-logo-slot.left");
        assertThat(html).contains("text-align: left;");
        assertThat(html).contains(".page-logo-slot.center");
        assertThat(html).contains("text-align: center;");
        assertThat(html).contains(".page-logo-slot.right");
        assertThat(html).contains("text-align: right;");
        assertThat(html).doesNotContain(".page-logo.left");
        assertThat(html).doesNotContain(".page-logo.center");
        assertThat(html).doesNotContain(".page-logo.right");
        assertThat(html).doesNotContain("margin-left: auto;");
        assertThat(html).doesNotContain("margin-right: auto;");
    }

    @Test
    @DisplayName("연속 청크가 페이지를 넘어도 section heading은 1회만 출력되고 '(계속)'은 없어야 한다")
    void build_rendersSingleHeadingAcrossPageBoundaryWithoutContinuationLabel() {
        MinutesViewSnapshot snapshot = sampleSnapshot();
        List<DocumentPageModel> pages = List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(false)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("meetingContent-0")
                                        .sectionKey("meetingContent")
                                        .headingKey("meetingContent")
                                        .text("첫 번째 청크 본문")
                                        .chunkIndex(0)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(80)
                                        .build()
                        ))
                        .build(),
                DocumentPageModel.builder()
                        .pageIndex(1)
                        .firstPage(false)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("meetingContent-1")
                                        .sectionKey("meetingContent")
                                        .headingKey("meetingContent")
                                        .text("두 번째 청크 본문")
                                        .chunkIndex(1)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(80)
                                        .build()
                        ))
                        .build()
        );

        String html = builder.build(snapshot, pages, null, null, "top-left", PdfRenderOptions.empty());

        assertThat(countOccurrences(html, "<h3 class='section-title'>회의 내용</h3>")).isEqualTo(1);
        assertThat(withoutTags(html)).contains("첫 번째 청크 본문");
        assertThat(withoutTags(html)).contains("두 번째 청크 본문");
        assertThat(html).doesNotContain("(계속)");
    }

    @Test
    @DisplayName("meetingOverview는 snapshot 원문이 아니라 페이지네이션된 section text를 사용해야 한다")
    void build_rendersMeetingOverviewFromSectionChunkText() {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(2L)
                .title("테스트 회의")
                .meetingAt(LocalDateTime.of(2026, 2, 18, 9, 0))
                .departmentName("개발팀")
                .author("작성자")
                .meetingOverview("스냅샷 전체 원문 문장")
                .participants(List.of("홍길동"))
                .decisions(List.of("결정 1"))
                .schedules(List.of())
                .customFields(Map.of())
                .build();

        List<DocumentPageModel> pages = List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("meetingOverview-0")
                                        .sectionKey("meetingOverview")
                                        .headingKey("meetingOverview")
                                        .text("페이지네이션 청크 문장")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(40)
                                        .build()
                        ))
                        .build()
        );

        String html = builder.build(snapshot, pages, null, null, "top-left", PdfRenderOptions.empty());

        assertThat(withoutTags(html)).contains("페이지네이션 청크 문장");
        assertThat(withoutTags(html)).doesNotContain("스냅샷 전체 원문 문장");
    }

    @Test
    @DisplayName("PDF 본문 typography는 페이지 분할 보정값을 사용해야 한다")
    void build_usesPdfPaginationTypography() {
        List<DocumentPageModel> pages = List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("meetingContent-0")
                                        .sectionKey("meetingContent")
                                        .headingKey("meetingContent")
                                        .text("하나의 공통 초안(시놉시스)을 먼저 만들고, 이 초안을 바탕으로 각 채널 성격에 맞는 텍스트와 이미지를 파생시키는 방식을 제안함.")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(40)
                                        .build()
                        ))
                        .build()
        );

        String html = builder.build(sampleSnapshot(), pages, null, null, "bottom-left", PdfRenderOptions.empty());

        assertThat(html).contains("font-size: 14px;");
        assertThat(html).contains("line-height: 1.8;");
        assertThat(html).contains("초안(시놉시스)을 먼저 만들고");
        assertThat(html).doesNotContain("class='keep-word'");
    }

    private MinutesViewSnapshot sampleSnapshot() {
        return MinutesViewSnapshot.builder()
                .sessionId(1L)
                .minutesId(2L)
                .title("테스트 회의")
                .meetingAt(LocalDateTime.of(2026, 2, 18, 9, 0))
                .departmentName("개발팀")
                .author("작성자")
                .participants(List.of("홍길동"))
                .decisions(List.of("결정 1"))
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("다음 액션")
                                .dueAt(LocalDateTime.of(2026, 2, 20, 12, 0))
                                .assignee("주인국")
                                .build()
                ))
                .customFields(Map.of())
                .build();
    }

    private List<DocumentPageModel> samplePages() {
        return List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(false)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("summary-0")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("요약 본문")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(80)
                                        .build()
                        ))
                        .build(),
                DocumentPageModel.builder()
                        .pageIndex(1)
                        .firstPage(false)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("meetingContent-0")
                                        .sectionKey("meetingContent")
                                        .headingKey("meetingContent")
                                        .text("본문")
                                        .chunkIndex(1)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(80)
                                        .build()
                        ))
                        .build()
        );
    }

    private int countOccurrences(String value, String token) {
        int count = 0;
        int index = 0;
        while ((index = value.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }

    private String resolveHorizontal(String position) {
        return position.substring(position.indexOf('-') + 1);
    }

    private String withoutTags(String html) {
        return html.replaceAll("<[^>]+>", "");
    }
}
