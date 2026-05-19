package meetings.minutes.service.document.renderer;

import meetings.common.document.DocumentSeparatorStyle;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.service.document.model.DocumentFlowSection;
import meetings.minutes.service.document.model.DocumentPageModel;
import meetings.minutes.service.document.model.DocumentSectionModel;
import meetings.minutes.service.document.model.DocumentSectionPlan;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.minutes.service.document.renderer.model.RenderedDocument;
import org.apache.poi.xwpf.usermodel.XWPFPicture;
import org.apache.poi.xwpf.usermodel.Borders;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MinutesDocxRendererTest {

    private final MinutesDocxRenderer renderer = new MinutesDocxRenderer();

    @Test
    @DisplayName("DOCX renderer public API는 PDF 페이지 모델을 입력받지 않는다")
    void renderPublicApi_doesNotAcceptPdfPageModel() {
        boolean hasPageModelRenderOverload = Arrays.stream(MinutesDocxRenderer.class.getMethods())
                .filter(method -> "render".equals(method.getName()))
                .map(Method::getParameterTypes)
                .anyMatch(parameterTypes -> Arrays.asList(parameterTypes).contains(List.class));

        assertThat(hasPageModelRenderOverload).isFalse();
    }

    private RenderedDocument renderFromPageModels(
            MinutesViewSnapshot snapshot,
            List<DocumentPageModel> pages,
            byte[] logoBytes,
            String logoMimeType
    ) {
        return renderer.render(snapshot, sectionPlanFromPageModels(snapshot, pages), logoBytes, logoMimeType);
    }

    private DocumentSectionPlan sectionPlanFromPageModels(
            MinutesViewSnapshot snapshot,
            List<DocumentPageModel> pages
    ) {
        List<DocumentFlowSection> flowSections = pages.stream()
                .flatMap(page -> page.getSections().stream())
                .map(section -> toFlowSection(snapshot, section))
                .toList();
        return DocumentSectionPlan.builder()
                .sections(flowSections)
                .build();
    }

    private DocumentFlowSection toFlowSection(
            MinutesViewSnapshot snapshot,
            DocumentSectionModel section
    ) {
        String sectionKey = section.getSectionKey();
        return DocumentFlowSection.builder()
                .sectionKey(sectionKey)
                .headingKey(section.getHeadingKey())
                .text(textForSection(snapshot, section))
                .decisions("decisions".equals(sectionKey) && isFirstChunk(section) ? snapshot.getDecisions() : List.of())
                .schedules("schedules".equals(sectionKey) && isFirstChunk(section) ? snapshot.getSchedules() : List.of())
                .build();
    }

    private boolean isFirstChunk(DocumentSectionModel section) {
        Integer chunkIndex = section.getChunkIndex();
        return chunkIndex == null || chunkIndex == 0;
    }

    private String textForSection(
            MinutesViewSnapshot snapshot,
            DocumentSectionModel section
    ) {
        String sectionText = section.getText();
        if (sectionText != null) {
            return sectionText;
        }
        if ("participants".equals(section.getSectionKey())) {
            return String.join(", ", snapshot.getParticipants());
        }
        if ("meetingOverview".equals(section.getSectionKey())) {
            return snapshot.getMeetingOverview();
        }
        if ("summary".equals(section.getSectionKey())) {
            return snapshot.getSummary();
        }
        if ("meetingContent".equals(section.getSectionKey())) {
            return snapshot.getMeetingContent();
        }
        if ("remarks".equals(section.getSectionKey())) {
            return snapshot.getRemarks();
        }
        return "";
    }

    @Test
    @DisplayName("Flow plan으로 DOCX를 만들 때 PDF 청크나 page break 없이 긴 본문을 유지한다")
    void renderFlowPlan_keepsLongTextWithoutPdfChunkBoundary() throws Exception {
        String longText = "긴 본문 ".repeat(90);
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(61L)
                .minutesId(209L)
                .title("Flow DOCX 검증")
                .meetingAt(LocalDateTime.of(2026, 5, 19, 10, 0))
                .departmentName("개발팀")
                .author("홍길동")
                .participants(List.of("참석자1"))
                .decisions(List.of())
                .schedules(List.of())
                .customFields(Map.of())
                .companyHeaderCenterText("사내 공유용")
                .documentSeparatorStyle(DocumentSeparatorStyle.DASH_DOT_DOT)
                .build();
        DocumentSectionPlan sectionPlan = DocumentSectionPlan.builder()
                .sections(List.of(
                        DocumentFlowSection.builder()
                                .sectionKey("meetingContent")
                                .headingKey("meetingContent")
                                .text(longText)
                                .decisions(List.of())
                                .schedules(List.of())
                                .build()))
                .build();

        RenderedDocument rendered = renderer.render(snapshot, sectionPlan, null, null);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            String combinedText = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText() == null ? "" : paragraph.getText())
                    .reduce("", (left, right) -> left + "\n" + right);

            assertThat(document.getParagraphs()).noneMatch(XWPFParagraph::isPageBreak);
            assertThat(combinedText).contains("사내 공유용");
            assertThat(document.getParagraphs())
                    .anySatisfy(paragraph -> assertThat(paragraph.getBorderBottom()).isEqualTo(Borders.DOT_DOT_DASH));
            assertThat(combinedText).contains(longText);
            assertThat(countOccurrences(combinedText, "회의 내용")).isEqualTo(1);
            assertThat(wordSize(document.getDocument().getBody().getSectPr().getPgSz().getW())).isEqualTo(11906L);
            assertThat(wordSize(document.getDocument().getBody().getSectPr().getPgSz().getH())).isEqualTo(16838L);
            assertThat(wordSize(document.getDocument().getBody().getSectPr().getPgMar().getLeft())).isEqualTo(1247L);
            assertThat(wordSize(document.getDocument().getBody().getSectPr().getPgMar().getTop())).isEqualTo(1587L);
        }
    }

    @Test
    @DisplayName("DOCX flow 렌더러는 separator 8종을 모두 시각 구분 가능한 텍스트로 매핑한다")
    void renderFlowPlan_mapsEverySeparatorStyle() throws Exception {
        for (DocumentSeparatorStyle style : DocumentSeparatorStyle.values()) {
            MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                    .sessionId(62L)
                    .minutesId(210L)
                    .title("Separator DOCX 검증")
                    .meetingAt(LocalDateTime.of(2026, 5, 19, 10, 0))
                    .departmentName("개발팀")
                    .author("홍길동")
                    .participants(List.of())
                    .decisions(List.of())
                    .schedules(List.of())
                    .customFields(Map.of())
                    .documentSeparatorStyle(style)
                    .build();
            DocumentSectionPlan sectionPlan = DocumentSectionPlan.builder()
                    .sections(List.of(DocumentFlowSection.builder()
                            .sectionKey("summary")
                            .headingKey("summary")
                            .text("요약")
                            .decisions(List.of())
                            .schedules(List.of())
                            .build()))
                    .build();

            RenderedDocument rendered = renderer.render(snapshot, sectionPlan, null, null);

            try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
                List<String> nonBlankParagraphs = document.getParagraphs().stream()
                        .map(paragraph -> paragraph.getText() == null ? "" : paragraph.getText())
                        .filter(text -> !text.isBlank())
                        .toList();

                XWPFParagraph separator = document.getParagraphs().stream()
                        .filter(paragraph -> paragraph.getBorderBottom() != null)
                        .filter(paragraph -> paragraph.getBorderBottom() != Borders.NONE)
                        .findFirst()
                        .orElseThrow();

                assertThat(separator.getBorderBottom()).isEqualTo(expectedDocxSeparatorBorder(style));
            }
        }
    }

    @Test
    @DisplayName("페이지 모델로 DOCX 바이너리를 생성한다")
    void render_generatesDocxBinaryFromPageModels() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(44L)
                .minutesId(200L)
                .title("문서 제목")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 13, 0))
                .departmentName("개발팀")
                .author("홍길동")
                .summary("요약")
                .meetingContent("본문")
                .participants(List.of("참석자1"))
                .decisions(List.of("결정1"))
                .schedules(List.of())
                .customFields(Map.of())
                .logoPosition("bottom-right")
                .build();

        List<DocumentPageModel> pages = List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(false)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("summary-0")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("요약 내용")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(70)
                                        .build()))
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
                                        .text("본문 내용")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(70)
                                        .build()))
                        .build()
        );

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, null, null);

        assertThat(rendered.getMimeType()).isEqualTo(MinutesDocumentFormat.DOCX.getMimeType());
        assertThat(rendered.getFileName()).isEqualTo("minutes-session-44.docx");
        assertThat(rendered.getContent()).isNotNull();
        assertThat(rendered.getContent().length).isGreaterThan(200);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            String combinedText = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText() == null ? "" : paragraph.getText())
                    .reduce("", (left, right) -> left + "\n" + right);

            assertThat(combinedText).contains("문서 제목");
            assertThat(combinedText).contains("요약 내용");
            assertThat(combinedText).contains("본문 내용");
            assertThat(combinedText).doesNotContain("Meeting Flow 자동 생성");
        }
    }

    @Test
    @DisplayName("로고는 DOCX 본문 문단이 아니라 header/footer에 있어야 한다")
    void render_placesLogoInHeaderFooterNotBodyParagraphs() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(45L)
                .minutesId(201L)
                .title("문서 제목")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 13, 0))
                .departmentName("개발팀")
                .author("홍길동")
                .summary("요약")
                .meetingContent("본문")
                .participants(List.of("참석자1"))
                .decisions(List.of("결정1"))
                .schedules(List.of())
                .customFields(Map.of())
                .logoPosition("top-left")
                .build();

        List<DocumentPageModel> pages = List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(false)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("summary-0")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("요약 내용")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(70)
                                        .build()))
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
                                        .text("본문 내용")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(70)
                                        .build()))
                        .build()
        );

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, samplePngLogoBytes(), "image/png");

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            int bodyPictureCount = document.getParagraphs().stream()
                    .flatMap(paragraph -> paragraph.getRuns().stream())
                    .mapToInt(run -> run.getEmbeddedPictures().size())
                    .sum();

            int headerPictureCount = document.getHeaderList().stream()
                    .flatMap(header -> header.getParagraphs().stream())
                    .flatMap(paragraph -> paragraph.getRuns().stream())
                    .mapToInt(run -> run.getEmbeddedPictures().size())
                    .sum();

            assertThat(headerPictureCount).isGreaterThan(0);
            assertThat(bodyPictureCount).isZero();
        }
    }

    @Test
    @DisplayName("DOCX 상단 로고는 원본 비율을 유지하며 35x12mm 박스 안에 들어가야 한다")
    void render_keepsWideHeaderLogoAspectRatioInsideLayoutBox() throws Exception {
        MinutesViewSnapshot snapshot = logoSnapshot("top-left");

        RenderedDocument rendered = renderFromPageModels(snapshot, singlePage(), samplePngLogoBytes(500, 100), "image/png");

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            XWPFPicture logo = firstHeaderPicture(document);

            assertThat(logo.getWidth() / logo.getDepth()).isBetween(4.95, 5.05);
            assertThat(logo.getWidth()).isLessThanOrEqualTo(mmToPoints(35));
            assertThat(logo.getDepth()).isLessThanOrEqualTo(mmToPoints(12));
        }
    }

    @Test
    @DisplayName("DOCX 하단 정사각형 로고는 35mm 폭으로 늘어나지 않고 12x12mm로 들어가야 한다")
    void render_keepsSquareFooterLogoAspectRatioInsideLayoutBox() throws Exception {
        MinutesViewSnapshot snapshot = logoSnapshot("bottom-right");

        RenderedDocument rendered = renderFromPageModels(snapshot, singlePage(), samplePngLogoBytes(120, 120), "image/png");

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            XWPFPicture logo = firstFooterPicture(document);

            assertThat(logo.getWidth() / logo.getDepth()).isBetween(0.99, 1.01);
            assertThat(logo.getWidth()).isBetween(mmToPoints(12) - 0.1, mmToPoints(12) + 0.1);
            assertThat(logo.getDepth()).isBetween(mmToPoints(12) - 0.1, mmToPoints(12) + 0.1);
        }
    }

    @Test
    @DisplayName("DOCX 기본 디자인은 실제 viewer에서 상세 화면과 가까운 compact typography로 렌더되어야 한다")
    void render_usesUniformDocxTypography() throws Exception {
        RenderedDocument rendered = renderFromPageModels(designSnapshot(), designPages(), null, null);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            List<XWPFParagraph> paragraphs = document.getParagraphs();

            assertThat(paragraphs.get(0).getText()).isEqualTo("아이디어 콘서트 / 가나다");
            assertThat(paragraphs.get(0).getRuns()).hasSize(1);
            assertThat(paragraphs.get(0).getRuns().get(0).getFontSize()).isEqualTo(10);
            assertThat(paragraphs.get(0).getRuns().get(0).isBold()).isFalse();

            assertThat(paragraphs.get(1).getText())
                    .contains("회의 일시: 2026년 2월 17일")
                    .contains("부서: 개발팀")
                    .contains("작성자: 홍길동");
            assertThat(paragraphs.get(1).getRuns()).hasSize(1);
            assertThat(paragraphs.get(1).getRuns().get(0).getFontSize()).isEqualTo(10);
            assertThat(paragraphs.get(1).getRuns().get(0).isBold()).isFalse();

            assertThat(paragraphs.get(2).getText()).isEqualTo("디자인 균일화 회의");
            assertThat(paragraphs.get(2).getRuns()).hasSize(1);
            assertThat(paragraphs.get(2).getRuns().get(0).getFontSize()).isEqualTo(14);
            assertThat(paragraphs.get(2).getRuns().get(0).isBold()).isTrue();

            XWPFRun participantsHeading = firstRun(paragraphs, "참석자");
            XWPFRun participantsBody = firstRun(paragraphs, "참석자1, 참석자2");
            XWPFRun summaryHeading = firstRun(paragraphs, "주요 요약");
            XWPFRun summaryBody = firstRun(paragraphs, "요약 내용");

            assertThat(participantsHeading.getFontSize()).isEqualTo(10);
            assertThat(participantsHeading.isBold()).isTrue();
            assertThat(participantsBody.getFontSize()).isEqualTo(10);
            assertThat(participantsBody.isBold()).isFalse();
            assertThat(summaryHeading.getFontSize()).isEqualTo(10);
            assertThat(summaryHeading.isBold()).isTrue();
            assertThat(summaryBody.getFontSize()).isEqualTo(10);
            assertThat(summaryBody.isBold()).isFalse();
        }
    }

    @Test
    @DisplayName("DOCX 첫 페이지 공유 헤더는 React 상세 화면처럼 회사 정보, 메타, 제목, 전체 폭 구분선 순서여야 한다")
    void render_ordersFirstPagePrefaceLikeReactDetail() throws Exception {
        RenderedDocument rendered = renderFromPageModels(designSnapshot(), designPages(), null, null);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            List<String> nonBlankParagraphs = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText() == null ? "" : paragraph.getText())
                    .filter(text -> !text.isBlank())
                    .toList();

            assertThat(nonBlankParagraphs.get(0)).isEqualTo("아이디어 콘서트 / 가나다");
            assertThat(nonBlankParagraphs.get(1))
                    .contains("회의 일시: 2026년 2월 17일")
                    .contains("부서: 개발팀")
                    .contains("작성자: 홍길동");
            assertThat(nonBlankParagraphs.get(2)).isEqualTo("디자인 균일화 회의");

            XWPFParagraph separator = document.getParagraphs().get(3);
            assertThat(separator.getText()).isBlank();
            assertThat(separator.getBorderBottom()).isNotNull();
            assertThat(separator.getAlignment()).isEqualTo(ParagraphAlignment.LEFT);
            assertThat(nonBlankParagraphs.get(3)).isEqualTo("참석자");
        }
    }

    @Test
    @DisplayName("DOCX 메타 영역은 빈 부서 값을 출력하지 않아야 한다")
    void render_omitsBlankDepartmentMetadata() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(52L)
                .minutesId(208L)
                .title("빈 부서 회의")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 13, 0))
                .departmentName("")
                .author("홍길동")
                .participants(List.of("참석자1"))
                .decisions(List.of())
                .schedules(List.of())
                .customFields(Map.of())
                .companyHeaderCenterText("아이디어 콘서트 / 가나다")
                .build();

        RenderedDocument rendered = renderFromPageModels(snapshot, designPages(), null, null);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            String combinedText = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText() == null ? "" : paragraph.getText())
                    .reduce("", (left, right) -> left + "\n" + right);

            assertThat(combinedText).doesNotContain("부서:");
            assertThat(combinedText).contains("회의 일시: 2026년 2월 17일");
            assertThat(combinedText).contains("작성자: 홍길동");
        }
    }

    @Test
    @DisplayName("DOCX 섹션 제목과 본문 문단은 추가 문단 간격 없이 렌더되어야 한다")
    void render_removesExtraParagraphSpacingFromSectionContent() throws Exception {
        RenderedDocument rendered = renderFromPageModels(designSnapshot(), designPages(), null, null);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            List<XWPFParagraph> paragraphs = document.getParagraphs();
            XWPFParagraph participantsHeading = firstParagraph(paragraphs, "참석자");
            XWPFParagraph participantsBody = firstParagraph(paragraphs, "참석자1, 참석자2");

            assertThat(participantsHeading.getSpacingBefore()).isZero();
            assertThat(participantsHeading.getSpacingAfter()).isZero();
            assertThat(participantsBody.getSpacingBefore()).isZero();
            assertThat(participantsBody.getSpacingAfter()).isZero();
        }
    }

    @Test
    @DisplayName("DOCX 섹션 사이에는 빈 문단 1개가 있어야 한다")
    void render_placesOneBlankParagraphBetweenSections() throws Exception {
        RenderedDocument rendered = renderFromPageModels(designSnapshot(), designPages(), null, null);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            List<String> paragraphTexts = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText() == null ? "" : paragraph.getText())
                    .toList();

            int participantsHeadingIndex = paragraphTexts.indexOf("참석자");
            int participantsBodyIndex = paragraphTexts.indexOf("참석자1, 참석자2");
            int blankIndex = participantsBodyIndex + 1;
            int summaryHeadingIndex = paragraphTexts.indexOf("주요 요약");
            int summaryBodyIndex = paragraphTexts.indexOf("요약 내용");

            assertThat(participantsHeadingIndex).isGreaterThanOrEqualTo(0);
            assertThat(participantsBodyIndex).isEqualTo(participantsHeadingIndex + 1);
            assertThat(paragraphTexts.get(blankIndex)).isEmpty();
            assertThat(summaryHeadingIndex).isEqualTo(blankIndex + 1);
            assertThat(summaryBodyIndex).isEqualTo(summaryHeadingIndex + 1);
        }
    }

    @Test
    @DisplayName("DOCX 연속 청크는 중복 제목과 중복 빈 줄을 만들지 않는다")
    void render_doesNotInsertBlankLineForHiddenContinuationHeading() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(50L)
                .minutesId(206L)
                .title("연속 청크 간격 검증")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 13, 0))
                .departmentName("개발팀")
                .author("홍길동")
                .participants(List.of())
                .decisions(List.of())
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
                                        .id("meetingContent-0")
                                        .sectionKey("meetingContent")
                                        .headingKey("meetingContent")
                                        .text("첫 번째 청크 본문")
                                        .chunkIndex(0)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(40)
                                        .build(),
                                DocumentSectionModel.builder()
                                        .id("meetingContent-1")
                                        .sectionKey("meetingContent")
                                        .headingKey("meetingContent")
                                        .text("두 번째 청크 본문")
                                        .chunkIndex(1)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(40)
                                        .build()))
                        .build()
        );

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, null, null);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            List<String> paragraphTexts = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText() == null ? "" : paragraph.getText())
                    .toList();
            int firstChunkIndex = paragraphTexts.indexOf("첫 번째 청크 본문");
            int secondChunkIndex = paragraphTexts.indexOf("두 번째 청크 본문");

            assertThat(countOccurrences(String.join("\n", paragraphTexts), "회의 내용")).isEqualTo(1);
            assertThat(secondChunkIndex).isEqualTo(firstChunkIndex + 1);
        }
    }

    @Test
    @DisplayName("향후 일정에는 기한/담당 메타가 함께 렌더되어야 한다")
    void render_includesScheduleDueAtAndAssignee() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(46L)
                .minutesId(202L)
                .title("문서 제목")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 13, 0))
                .departmentName("개발팀")
                .author("홍길동")
                .participants(List.of("참석자1"))
                .decisions(List.of())
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("수정 완료 사항 확인 및 검토")
                                .dueAt(LocalDateTime.of(2026, 2, 18, 12, 1))
                                .assignee("주인국")
                                .build()))
                .customFields(Map.of())
                .build();

        List<DocumentPageModel> pages = List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("schedules-0")
                                        .sectionKey("schedules")
                                        .headingKey("schedules")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(50)
                                        .build()))
                        .build()
        );

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, null, null);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            String combinedText = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText() == null ? "" : paragraph.getText())
                    .reduce("", (left, right) -> left + "\n" + right);

            assertThat(combinedText).contains("수정 완료 사항 확인 및 검토");
            assertThat(combinedText).contains("기한: 2026년 2월 18일 12:01");
            assertThat(combinedText).contains("담당: 주인국");
        }
    }

    @Test
    @DisplayName("분할된 결정 사항 블록은 항목 중복 없이 렌더되어야 한다")
    void render_rendersDecisionChunksWithoutDuplication() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(47L)
                .minutesId(203L)
                .title("문서 제목")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 13, 0))
                .departmentName("개발팀")
                .author("홍길동")
                .participants(List.of())
                .decisions(List.of("결정 A", "결정 B"))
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
                                        .id("decisions-0")
                                        .sectionKey("decisions")
                                        .headingKey("decisions")
                                        .chunkIndex(0)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(20)
                                        .build(),
                                DocumentSectionModel.builder()
                                        .id("decisions-1")
                                        .sectionKey("decisions")
                                        .headingKey("decisions")
                                        .chunkIndex(1)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(20)
                                        .build()))
                        .build()
        );

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, null, null);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            String combinedText = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText() == null ? "" : paragraph.getText())
                    .reduce("", (left, right) -> left + "\n" + right);

            assertThat(countOccurrences(combinedText, "결정 A")).isEqualTo(1);
            assertThat(countOccurrences(combinedText, "결정 B")).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("연속 청크가 페이지 경계를 넘어도 DOCX 헤더는 1회만 보여야 하고 '(계속)'은 없어야 한다")
    void render_rendersSingleHeadingAcrossPageBoundaryWithoutContinuationLabel() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(48L)
                .minutesId(204L)
                .title("연속 청크 헤더 검증")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 13, 0))
                .departmentName("개발팀")
                .author("홍길동")
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .customFields(Map.of())
                .build();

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

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, null, null);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            String combinedText = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText() == null ? "" : paragraph.getText())
                    .reduce("", (left, right) -> left + "\n" + right);

            assertThat(countOccurrences(combinedText, "회의 내용")).isEqualTo(1);
            assertThat(combinedText).contains("첫 번째 청크 본문");
            assertThat(combinedText).contains("두 번째 청크 본문");
            assertThat(combinedText).doesNotContain("(계속)");
            assertThat(document.getParagraphs()).noneMatch(XWPFParagraph::isPageBreak);
        }
    }

    @Test
    @DisplayName("DOCX는 페이지 모델 경계를 강제 page break로 렌더링하지 않는다")
    void render_doesNotForcePageBreakBetweenPageModels() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(52L)
                .minutesId(208L)
                .title("비고 페이지 경계 검증")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 13, 0))
                .departmentName("개발팀")
                .author("홍길동")
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .customFields(Map.of())
                .build();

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
                                        .text("회의 내용 본문")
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
                                        .id("remarks-0")
                                        .sectionKey("remarks")
                                        .headingKey("remarks")
                                        .text("비고했음")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(20)
                                        .build()
                        ))
                        .build()
        );

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, null, null);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(rendered.getContent()))) {
            List<String> paragraphTexts = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText() == null ? "" : paragraph.getText())
                    .toList();

            int meetingContentIndex = paragraphTexts.indexOf("회의 내용");
            int meetingContentBodyIndex = paragraphTexts.indexOf("회의 내용 본문");
            int remarksHeadingIndex = paragraphTexts.indexOf("비고");
            int remarksBodyIndex = paragraphTexts.indexOf("비고했음");

            assertThat(document.getParagraphs()).noneMatch(XWPFParagraph::isPageBreak);
            assertThat(meetingContentBodyIndex).isEqualTo(meetingContentIndex + 1);
            assertThat(paragraphTexts.get(meetingContentBodyIndex + 1)).isEmpty();
            assertThat(remarksHeadingIndex).isEqualTo(meetingContentBodyIndex + 2);
            assertThat(remarksBodyIndex).isEqualTo(remarksHeadingIndex + 1);
        }
    }

    private byte[] samplePngLogoBytes() {
        return Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO7Z0fkAAAAASUVORK5CYII=");
    }

    private byte[] samplePngLogoBytes(int width, int height) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.BLUE);
        graphics.fillRect(0, 0, width, height);
        graphics.dispose();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", outputStream);
            return outputStream.toByteArray();
        }
    }

    private MinutesViewSnapshot logoSnapshot(String logoPosition) {
        return MinutesViewSnapshot.builder()
                .sessionId(49L)
                .minutesId(205L)
                .title("로고 비율 검증")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 13, 0))
                .departmentName("개발팀")
                .author("홍길동")
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .customFields(Map.of())
                .logoPosition(logoPosition)
                .build();
    }

    private List<DocumentPageModel> singlePage() {
        return List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(true)
                        .sections(List.of())
                        .build()
        );
    }

    private MinutesViewSnapshot designSnapshot() {
        return MinutesViewSnapshot.builder()
                .sessionId(51L)
                .minutesId(207L)
                .title("디자인 균일화 회의")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 13, 0))
                .departmentName("개발팀")
                .author("홍길동")
                .participants(List.of("참석자1", "참석자2"))
                .decisions(List.of())
                .schedules(List.of())
                .customFields(Map.of())
                .companyHeaderCenterText("아이디어 콘서트 / 가나다")
                .build();
    }

    private List<DocumentPageModel> designPages() {
        return List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("participants-0")
                                        .sectionKey("participants")
                                        .headingKey("participants")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(20)
                                        .build(),
                                DocumentSectionModel.builder()
                                        .id("summary-0")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("요약 내용")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(20)
                                        .build()))
                        .build()
        );
    }

    private XWPFRun firstRun(List<XWPFParagraph> paragraphs, String text) {
        return paragraphs.stream()
                .filter(paragraph -> text.equals(paragraph.getText()))
                .flatMap(paragraph -> paragraph.getRuns().stream())
                .findFirst()
                .orElseThrow();
    }

    private XWPFParagraph firstParagraph(List<XWPFParagraph> paragraphs, String text) {
        return paragraphs.stream()
                .filter(paragraph -> text.equals(paragraph.getText()))
                .findFirst()
                .orElseThrow();
    }

    private XWPFPicture firstHeaderPicture(XWPFDocument document) {
        return document.getHeaderList().stream()
                .flatMap(header -> header.getParagraphs().stream())
                .flatMap(paragraph -> paragraph.getRuns().stream())
                .flatMap(run -> run.getEmbeddedPictures().stream())
                .findFirst()
                .orElseThrow();
    }

    private XWPFPicture firstFooterPicture(XWPFDocument document) {
        return document.getFooterList().stream()
                .flatMap(footer -> footer.getParagraphs().stream())
                .flatMap(paragraph -> paragraph.getRuns().stream())
                .flatMap(run -> run.getEmbeddedPictures().stream())
                .findFirst()
                .orElseThrow();
    }

    private double mmToPoints(double mm) {
        return mm * 72.0d / 25.4d;
    }

    private long wordSize(Object value) {
        return Long.parseLong(String.valueOf(value));
    }

    private Borders expectedDocxSeparatorBorder(DocumentSeparatorStyle style) {
        return switch (style) {
            case SOLID -> Borders.SINGLE;
            case DOTTED, SQUARE_DOTTED -> Borders.DOTTED;
            case SHORT_DASHED -> Borders.DASH_SMALL_GAP;
            case DASHED -> Borders.DASHED;
            case LONG_DASHED -> Borders.THICK;
            case DASH_DOT -> Borders.DOT_DASH;
            case DASH_DOT_DOT -> Borders.DOT_DOT_DASH;
        };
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
}
