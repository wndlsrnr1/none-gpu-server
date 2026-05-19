package meetings.minutes.service.document.renderer;

import kr.dogfoot.hwplib.object.HWPFile;
import kr.dogfoot.hwplib.object.bodytext.Section;
import kr.dogfoot.hwplib.object.bodytext.control.Control;
import kr.dogfoot.hwplib.object.bodytext.control.ControlFooter;
import kr.dogfoot.hwplib.object.bodytext.control.ControlHeader;
import kr.dogfoot.hwplib.object.bodytext.control.ControlSectionDefine;
import kr.dogfoot.hwplib.object.bodytext.control.ControlTable;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.CtrlHeaderGso;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.gso.HorzRelTo;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.gso.VertRelTo;
import kr.dogfoot.hwplib.object.bodytext.control.gso.ControlPicture;
import kr.dogfoot.hwplib.object.bodytext.control.sectiondefine.PageDef;
import kr.dogfoot.hwplib.object.bodytext.control.table.Cell;
import kr.dogfoot.hwplib.object.bodytext.control.table.Row;
import kr.dogfoot.hwplib.object.bodytext.paragraph.Paragraph;
import kr.dogfoot.hwplib.object.bodytext.paragraph.charshape.CharPositionShapeIdPair;
import kr.dogfoot.hwplib.object.bodytext.paragraph.text.HWPChar;
import kr.dogfoot.hwplib.object.bodytext.paragraph.text.HWPCharControlExtend;
import kr.dogfoot.hwplib.object.docinfo.BorderFill;
import kr.dogfoot.hwplib.object.docinfo.CharShape;
import kr.dogfoot.hwplib.object.docinfo.ParaShape;
import kr.dogfoot.hwplib.object.docinfo.borderfill.BorderType;
import kr.dogfoot.hwplib.object.docinfo.borderfill.BorderThickness;
import kr.dogfoot.hwplib.object.docinfo.parashape.Alignment;
import kr.dogfoot.hwplib.object.docinfo.parashape.LineSpaceSort;
import kr.dogfoot.hwplib.reader.HWPReader;
import kr.dogfoot.hwplib.tool.textextractor.TextExtractMethod;
import kr.dogfoot.hwplib.tool.textextractor.TextExtractor;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.service.document.model.DocumentFlowSection;
import meetings.minutes.service.document.model.DocumentPageModel;
import meetings.minutes.service.document.model.DocumentSectionModel;
import meetings.minutes.service.document.model.DocumentSectionPlan;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.minutes.service.document.renderer.model.RenderedDocument;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MinutesHwpRendererTest {

    private static final int A4_WIDTH_UNITS = 59528;
    private static final int A4_HEIGHT_UNITS = 84188;
    private static final int A4_SIDE_MARGIN_UNITS = 6236;
    private static final int A4_VERTICAL_MARGIN_UNITS = 7937;
    private static final int CONTENT_WIDTH_UNITS = 47055;
    private static final int CONTENT_HALF_WIDTH_UNITS = 23528;
    private static final int HWP_TOP_LOGO_Y_UNITS = -5669;
    private static final int HWP_MARGIN_LOGO_Y_UNITS = 2268;
    private static final int HWP_LOGO_LEFT_X_UNITS = 0;
    private static final int HWP_LOGO_CENTER_X_UNITS = 18567;
    private static final int HWP_LOGO_RIGHT_X_UNITS = 37134;
    private static final int HWP_LOGO_MAX_WIDTH_UNITS = toHorizontalHwpUnit(35);
    private static final int HWP_LOGO_MAX_HEIGHT_UNITS = toVerticalHwpUnit(12);
    private static final int HWP_LOGO_WIDE_HEIGHT_UNITS = toVerticalHwpUnit(7);
    private static final int HWP_LOGO_SQUARE_SIZE_UNITS = toHorizontalHwpUnit(12);
    private static final int HWP_LOGO_SQUARE_RIGHT_X_UNITS = toHorizontalHwpUnit(154);
    private static final int HWP_TITLE_FONT_SIZE = 1400;
    private static final int HWP_META_FONT_SIZE = 1000;
    private static final int HWP_BODY_FONT_SIZE = 1000;
    private static final int HWP_FIRST_PAGE_TITLE_ROW_HEIGHT_UNITS = toVerticalHwpUnit(12);
    private static final int HWP_FIRST_PAGE_META_ROW_HEIGHT_UNITS = toVerticalHwpUnit(20);
    private static final int HWP_FIRST_PAGE_SEPARATOR_HEIGHT_UNITS = toVerticalHwpUnit(4);
    private static final int HWP_COMPACT_PARAGRAPH_SPACE = 0;
    private static final int HWP_DEFAULT_LINE_SPACE = 160;
    private static final int HWP_DEFAULT_LEFT_MARGIN = 0;
    private static final int HWP_DEFAULT_INDENT = 0;

    private final MinutesHwpRenderer renderer = new MinutesHwpRenderer();

    @Test
    @DisplayName("HWP renderer public API는 PDF 페이지 모델을 입력받지 않는다")
    void renderPublicApi_doesNotAcceptPdfPageModel() {
        boolean hasPageModelRenderOverload = Arrays.stream(MinutesHwpRenderer.class.getMethods())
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
    @DisplayName("Flow plan으로 HWP를 만들 때 PDF 페이지 경계 없이 긴 본문과 A4 여백을 유지한다")
    void renderFlowPlan_keepsLongTextAndA4MarginsWithoutPdfBoundary() throws Exception {
        String longText = "긴 본문 ".repeat(90);
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(63L)
                .minutesId(306L)
                .title("Flow HWP 검증")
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
                                .build(),
                        DocumentFlowSection.builder()
                                .sectionKey("decisions")
                                .headingKey("decisions")
                                .text("")
                                .decisions(List.of("Flow plan 결정 사항"))
                                .schedules(List.of())
                                .build()))
                .build();

        RenderedDocument rendered = renderer.render(snapshot, sectionPlan, null, null);

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        String extracted = TextExtractor.extract(hwpFile, TextExtractMethod.InsertControlTextBetweenParagraphText);
        PageDef pageDef = firstPageDef(hwpFile);

        assertThat(extracted).contains("사내 공유용");
        ControlTable separatorTable = tableAt(hwpFile, 1);
        Cell separatorCell = separatorTable.getRowList().get(0).getCellList().get(0);
        BorderFill separatorBorderFill = borderFill(hwpFile, separatorCell.getListHeader().getBorderFillId());
        assertThat(separatorBorderFill.getBottomBorder().getType()).isEqualTo(BorderType.DashDotDot);
        assertThat(extracted).contains(longText);
        assertThat(extracted).contains("Flow plan 결정 사항");
        assertThat(countOccurrences(extracted, "회의 내용")).isEqualTo(1);
        assertThat(pageDef.getPaperWidth()).isEqualTo(A4_WIDTH_UNITS);
        assertThat(pageDef.getPaperHeight()).isEqualTo(A4_HEIGHT_UNITS);
        assertThat(pageDef.getLeftMargin()).isEqualTo(A4_SIDE_MARGIN_UNITS);
        assertThat(pageDef.getRightMargin()).isEqualTo(A4_SIDE_MARGIN_UNITS);
        assertThat(pageDef.getTopMargin()).isEqualTo(A4_VERTICAL_MARGIN_UNITS);
        assertThat(pageDef.getBottomMargin()).isEqualTo(A4_VERTICAL_MARGIN_UNITS);
    }

    @Test
    @DisplayName("HWP flow 렌더러는 separator 8종을 모두 시각 구분 가능한 텍스트로 매핑한다")
    void renderFlowPlan_mapsEverySeparatorStyle() throws Exception {
        for (DocumentSeparatorStyle style : DocumentSeparatorStyle.values()) {
            MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                    .sessionId(64L)
                    .minutesId(307L)
                    .title("Separator HWP 검증")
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

            HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
            String extracted = TextExtractor.extract(hwpFile, TextExtractMethod.InsertControlTextBetweenParagraphText);
            ControlTable separatorTable = tableAt(hwpFile, 1);
            Cell separatorCell = separatorTable.getRowList().get(0).getCellList().get(0);

            assertThat(extracted).contains("요약");
            assertThat(extracted).contains("Separator HWP 검증");
            assertThat(borderFill(hwpFile, separatorCell.getListHeader().getBorderFillId()).getBottomBorder().getType())
                    .isEqualTo(expectedHwpSeparatorBorder(style));
        }
    }

    @Test
    @DisplayName("페이지 모델로 HWP 바이너리를 생성한다")
    void render_generatesHwpBinaryFromPageModels() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(55L)
                .minutesId(300L)
                .title("HWP 문서 제목")
                .meetingAt(LocalDateTime.of(2026, 2, 17, 13, 0))
                .departmentName("개발팀")
                .author("홍길동")
                .participants(List.of("참석자1"))
                .decisions(List.of("결정1"))
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("수정 완료 사항 확인")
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
                                        .id("summary-0")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("요약 내용")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(70)
                                        .build(),
                                DocumentSectionModel.builder()
                                        .id("decisions-0")
                                        .sectionKey("decisions")
                                        .headingKey("decisions")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(30)
                                        .build(),
                                DocumentSectionModel.builder()
                                        .id("schedules-0")
                                        .sectionKey("schedules")
                                        .headingKey("schedules")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(40)
                                        .build()))
                        .build()
        );

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, null, null);

        assertThat(rendered.getMimeType()).isEqualTo(MinutesDocumentFormat.HWP.getMimeType());
        assertThat(rendered.getFileName()).isEqualTo("minutes-session-55.hwp");
        assertThat(rendered.getContent()).isNotNull();
        assertThat(rendered.getContent().length).isGreaterThan(200);

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        String extracted = TextExtractor.extract(hwpFile, TextExtractMethod.InsertControlTextBetweenParagraphText);

        assertThat(extracted).contains("HWP 문서 제목");
        assertThat(extracted).contains("요약 내용");
        assertThat(extracted).contains("결정1");
        assertThat(extracted).contains("수정 완료 사항 확인");
        assertThat(extracted).contains("기한: 2026년 2월 18일 12:01");
        assertThat(extracted).contains("담당: 주인국");
    }

    @Test
    @DisplayName("HWP는 프론트 문서 레이아웃에 맞는 A4 여백과 제목 스타일을 사용한다")
    void render_appliesA4MarginsAndTitleStyle() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(56L)
                .minutesId(301L)
                .title("회의제목이 출력됩니다")
                .meetingAt(LocalDateTime.of(2026, 4, 28, 10, 0))
                .departmentName("개발팀")
                .author("작성자")
                .participants(List.of("참석자1"))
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
                                        .id("summary-0")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("요약 내용")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(40)
                                        .build()))
                        .build()
        );

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, null, null);

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        PageDef pageDef = firstPageDef(hwpFile);
        assertThat(pageDef.getPaperWidth()).isEqualTo(A4_WIDTH_UNITS);
        assertThat(pageDef.getPaperHeight()).isEqualTo(A4_HEIGHT_UNITS);
        assertThat(pageDef.getLeftMargin()).isEqualTo(A4_SIDE_MARGIN_UNITS);
        assertThat(pageDef.getRightMargin()).isEqualTo(A4_SIDE_MARGIN_UNITS);
        assertThat(pageDef.getTopMargin()).isEqualTo(A4_VERTICAL_MARGIN_UNITS);
        assertThat(pageDef.getBottomMargin()).isEqualTo(A4_VERTICAL_MARGIN_UNITS);

        ControlTable metaTable = firstTable(hwpFile);
        Cell titleCell = metaTable.getRowList().get(1).getCellList().get(0);
        Paragraph titleParagraph = paragraphContaining(titleCell, "회의제목이 출력됩니다");
        ParaShape titleParaShape = hwpFile.getDocInfo().getParaShapeList().get(titleParagraph.getHeader().getParaShapeId());
        CharShape titleCharShape = firstCharShape(hwpFile, titleParagraph);
        assertThat(titleParaShape.getProperty1().getAlignment()).isEqualTo(Alignment.Center);
        assertThat(titleCharShape.getProperty().isBold()).isTrue();
        assertThat(titleCharShape.getBaseSize()).isEqualTo(HWP_TITLE_FONT_SIZE);
    }

    @Test
    @DisplayName("첫 페이지 메타 영역은 우측 정렬된 라벨-값 블록으로 렌더링한다")
    void render_rendersFirstPageMetadataAsTableBlock() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(56L)
                .minutesId(301L)
                .title("회의제목이 출력됩니다")
                .meetingAt(LocalDateTime.of(2026, 4, 29, 10, 0))
                .departmentName("개발팀")
                .author("User")
                .participants(List.of("참석자1"))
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
                                        .id("participants-0")
                                        .sectionKey("participants")
                                        .headingKey("participants")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(24)
                                        .build()))
                        .build()
        );

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, null, null);

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        Paragraph tableAnchorParagraph = firstParagraphWithTable(hwpFile);
        ControlTable metaTable = firstTable(hwpFile);
        Row metaRow = metaTable.getRowList().get(0);
        Row titleRow = metaTable.getRowList().get(1);
        Cell metaCell = metaRow.getCellList().get(0);
        Cell titleCell = titleRow.getCellList().get(0);
        ControlTable separatorTable = tableAt(hwpFile, 1);
        Cell separatorCell = separatorTable.getRowList().get(0).getCellList().get(0);
        int sectionHeadingIndex = paragraphIndexContaining(section, "참석자");
        int tableAnchorIndex = paragraphIndexWithControl(section, ControlTable.class);
        int separatorAnchorIndex = paragraphIndexWithControl(section, ControlTable.class, 1);
        String extracted = TextExtractor.extract(hwpFile, TextExtractMethod.InsertControlTextBetweenParagraphText);

        assertThat(tableAnchorParagraph.getHeader().getControlMask().hasGsoTable()).isTrue();
        assertThat(hasTableControlChar(tableAnchorParagraph)).isTrue();
        assertThat(metaTable.getTable().getColumnCount()).isEqualTo(2);
        assertThat(metaTable.getRowList()).hasSize(2);
        assertThat(titleRow.getCellList()).hasSize(1);
        assertThat(metaRow.getCellList()).hasSize(1);
        assertThat(titleCell.getListHeader().getColSpan()).isEqualTo(2);
        assertThat(titleCell.getListHeader().getWidth()).isEqualTo(CONTENT_WIDTH_UNITS);
        assertThat(titleCell.getListHeader().getHeight()).isEqualTo(HWP_FIRST_PAGE_TITLE_ROW_HEIGHT_UNITS);
        assertThat(metaCell.getListHeader().getColSpan()).isEqualTo(2);
        assertThat(metaCell.getListHeader().getWidth()).isEqualTo(CONTENT_WIDTH_UNITS);
        assertThat(metaCell.getListHeader().getHeight()).isEqualTo(HWP_FIRST_PAGE_META_ROW_HEIGHT_UNITS);
        assertThat(cellText(titleCell)).contains("회의제목이 출력됩니다");
        assertThat(cellText(metaCell))
                .contains("회의 일시: 2026년 4월 29일")
                .contains("부서: 개발팀")
                .contains("작성자: User");
        assertThat(cellText(titleCell)).contains("회의제목이 출력됩니다");
        assertThat(cellParagraphAlignments(hwpFile, metaCell)).containsOnly(Alignment.Right);
        assertThat(tableAnchorIndex).isLessThan(separatorAnchorIndex);
        assertThat(separatorAnchorIndex).isLessThan(sectionHeadingIndex);
        assertThat(sectionHeadingIndex).isEqualTo(separatorAnchorIndex + 1);
        assertThat(extracted).contains("회의 일시: 2026년 4월 29일");
        assertThat(extracted).contains("부서: 개발팀");
        assertThat(extracted).contains("작성자: User");
        assertThat(extracted).contains("회의제목이 출력됩니다");

        int metaBorderFillId = metaCell.getListHeader().getBorderFillId();
        assertThat(borderFill(hwpFile, metaBorderFillId).getBottomBorder().getType()).isEqualTo(BorderType.None);
        assertThat(separatorTable.getTable().getColumnCount()).isEqualTo(1);
        assertThat(separatorCell.getListHeader().getWidth()).isEqualTo(CONTENT_WIDTH_UNITS);
        assertThat(separatorCell.getListHeader().getHeight()).isEqualTo(HWP_FIRST_PAGE_SEPARATOR_HEIGHT_UNITS);
        BorderFill separatorBorderFill = borderFill(hwpFile, separatorCell.getListHeader().getBorderFillId());
        assertThat(separatorBorderFill.getBottomBorder().getType()).isEqualTo(BorderType.Solid);
        assertThat(separatorBorderFill.getBottomBorder().getThickness()).isEqualTo(BorderThickness.MM0_3);
    }

    @Test
    @DisplayName("HWP 기본 디자인은 실제 viewer에서 상세 화면과 가까운 compact typography로 렌더링한다")
    void render_usesDocxAlignedHwpTypography() throws Exception {
        RenderedDocument rendered = renderFromPageModels(designSnapshot(), designPages(), null, null);

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        ControlTable metaTable = firstTable(hwpFile);
        Cell metaCell = metaTable.getRowList().get(0).getCellList().get(0);
        Cell titleCell = metaTable.getRowList().get(1).getCellList().get(0);
        Paragraph titleParagraph = paragraphContaining(titleCell, "디자인 균일화 회의");
        Paragraph metaDateParagraph = paragraphContaining(metaCell, "회의 일시: 2026년 2월 17일");
        Paragraph departmentParagraph = paragraphContaining(metaCell, "부서: 개발팀");
        Paragraph authorParagraph = paragraphContaining(metaCell, "작성자: 홍길동");
        Paragraph participantsHeading = paragraphContaining(hwpFile, "참석자");
        Paragraph participantsBody = paragraphContaining(hwpFile, "참석자1, 참석자2");
        Paragraph summaryHeading = paragraphContaining(hwpFile, "주요 요약");
        Paragraph summaryBody = paragraphContaining(hwpFile, "요약 내용");

        assertCharStyle(hwpFile, titleParagraph, HWP_TITLE_FONT_SIZE, true);
        assertCharStyle(hwpFile, metaDateParagraph, HWP_META_FONT_SIZE, false);
        assertCharStyle(hwpFile, departmentParagraph, HWP_META_FONT_SIZE, false);
        assertCharStyle(hwpFile, authorParagraph, HWP_META_FONT_SIZE, false);
        assertCharStyle(hwpFile, participantsHeading, HWP_BODY_FONT_SIZE, true);
        assertCharStyle(hwpFile, participantsBody, HWP_BODY_FONT_SIZE, false);
        assertCharStyle(hwpFile, summaryHeading, HWP_BODY_FONT_SIZE, true);
        assertCharStyle(hwpFile, summaryBody, HWP_BODY_FONT_SIZE, false);
    }

    @Test
    @DisplayName("HWP 첫 페이지 공유 헤더는 React 상세 화면처럼 회사 정보, 메타, 제목, 전체 폭 구분선 순서여야 한다")
    void render_ordersFirstPagePrefaceLikeReactDetail() throws Exception {
        RenderedDocument rendered = renderFromPageModels(designSnapshot(), designPages(), null, null);

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        int companyHeaderIndex = paragraphIndexContaining(section, "아이디어 콘서트 / 가나다");
        int tableAnchorIndex = paragraphIndexWithControl(section, ControlTable.class);
        int separatorAnchorIndex = paragraphIndexWithControl(section, ControlTable.class, 1);
        int participantsHeadingIndex = paragraphIndexContaining(section, "참석자");
        ControlTable metaTable = firstTable(hwpFile);
        Cell metaCell = metaTable.getRowList().get(0).getCellList().get(0);
        Cell titleCell = metaTable.getRowList().get(1).getCellList().get(0);
        ControlTable separatorTable = tableAt(hwpFile, 1);
        Cell separatorCell = separatorTable.getRowList().get(0).getCellList().get(0);

        assertThat(companyHeaderIndex).isGreaterThanOrEqualTo(0);
        assertThat(companyHeaderIndex).isLessThan(tableAnchorIndex);
        assertThat(tableAnchorIndex).isLessThan(separatorAnchorIndex);
        assertThat(separatorAnchorIndex).isLessThan(participantsHeadingIndex);
        assertThat(cellText(metaCell))
                .contains("회의 일시: 2026년 2월 17일")
                .contains("부서: 개발팀")
                .contains("작성자: 홍길동");
        assertThat(cellText(titleCell)).contains("디자인 균일화 회의");
        assertThat(separatorCell.getListHeader().getWidth()).isEqualTo(CONTENT_WIDTH_UNITS);
        assertThat(borderFill(hwpFile, separatorCell.getListHeader().getBorderFillId()).getBottomBorder().getType())
                .isEqualTo(BorderType.Solid);
    }

    @Test
    @DisplayName("HWP 메타 영역은 빈 부서 값을 출력하지 않아야 한다")
    void render_omitsBlankDepartmentMetadata() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(61L)
                .minutesId(306L)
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

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        String extracted = TextExtractor.extract(hwpFile, TextExtractMethod.InsertControlTextBetweenParagraphText);

        assertThat(extracted).doesNotContain("부서:");
        assertThat(extracted).contains("회의 일시: 2026년 2월 17일");
        assertThat(extracted).contains("작성자: 홍길동");
    }

    @Test
    @DisplayName("HWP 섹션과 본문 문단은 기본 문서처럼 자연스러운 여백과 줄간격을 사용한다")
    void render_usesNaturalHwpSectionParagraphSpacing() throws Exception {
        RenderedDocument rendered = renderFromPageModels(designSnapshot(), designPages(), null, null);

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        Paragraph participantsHeading = paragraphContaining(hwpFile, "참석자");
        Paragraph participantsBody = paragraphContaining(hwpFile, "참석자1, 참석자2");
        Paragraph summaryHeading = paragraphContaining(hwpFile, "주요 요약");
        Paragraph summaryBody = paragraphContaining(hwpFile, "요약 내용");

        assertNaturalParagraphSpacing(hwpFile, participantsHeading);
        assertNaturalParagraphSpacing(hwpFile, participantsBody);
        assertNaturalParagraphSpacing(hwpFile, summaryHeading);
        assertNaturalParagraphSpacing(hwpFile, summaryBody);
        assertDefaultParagraphIndent(hwpFile, participantsHeading);
        assertDefaultParagraphIndent(hwpFile, participantsBody);
        assertDefaultParagraphIndent(hwpFile, summaryHeading);
        assertDefaultParagraphIndent(hwpFile, summaryBody);
    }

    @Test
    @DisplayName("HWP 섹션 사이에는 DOCX처럼 빈 문단 1개가 있어야 한다")
    void render_placesOneBlankParagraphBetweenHwpSections() throws Exception {
        RenderedDocument rendered = renderFromPageModels(designSnapshot(), designPages(), null, null);

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        int participantsHeadingIndex = paragraphIndexContaining(section, "참석자");
        int participantsBodyIndex = paragraphIndexContaining(section, "참석자1, 참석자2");
        int blankIndex = participantsBodyIndex + 1;
        int summaryHeadingIndex = paragraphIndexContaining(section, "주요 요약");
        int summaryBodyIndex = paragraphIndexContaining(section, "요약 내용");

        assertThat(participantsHeadingIndex).isGreaterThanOrEqualTo(0);
        assertThat(participantsBodyIndex).isEqualTo(participantsHeadingIndex + 1);
        assertThat(paragraphText(section.getParagraph(blankIndex))).isBlank();
        assertThat(summaryHeadingIndex).isEqualTo(blankIndex + 1);
        assertThat(summaryBodyIndex).isEqualTo(summaryHeadingIndex + 1);
    }

    @Test
    @DisplayName("결정 사항과 향후 일정은 HWP에서 평범한 목록 문단으로 구분한다")
    void render_rendersDecisionsAndSchedulesAsPlainListParagraphs() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(57L)
                .minutesId(302L)
                .title("목록 스타일 검증")
                .meetingAt(LocalDateTime.of(2026, 4, 28, 10, 0))
                .departmentName("개발팀")
                .author("작성자")
                .participants(List.of())
                .decisions(List.of("결정 사항 본문"))
                .schedules(List.of(
                        MinutesViewSnapshot.ScheduleSnapshot.builder()
                                .name("다음 회의 일정 확정")
                                .dueAt(LocalDateTime.of(2026, 5, 1, 9, 30))
                                .assignee("김철수")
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
                                        .id("decisions-0")
                                        .sectionKey("decisions")
                                        .headingKey("decisions")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(20)
                                        .build(),
                                DocumentSectionModel.builder()
                                        .id("schedules-0")
                                        .sectionKey("schedules")
                                        .headingKey("schedules")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(30)
                                        .build()))
                        .build()
        );

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, null, null);

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        String extracted = TextExtractor.extract(hwpFile, TextExtractMethod.InsertControlTextBetweenParagraphText);
        assertThat(extracted).contains("• 결정 사항 본문");
        assertThat(extracted).contains("- 다음 회의 일정 확정");
        assertThat(extracted).contains("기한: 2026년 5월 1일 09:30");
        assertThat(extracted).contains("담당: 김철수");
        assertThat(extracted).doesNotContain("▌");
        assertThat(extracted).doesNotContain("<ul>");
        assertThat(extracted).doesNotContain("<li>");

        Paragraph decisionParagraph = paragraphContaining(hwpFile, "• 결정 사항 본문");
        Paragraph scheduleParagraph = paragraphContaining(hwpFile, "- 다음 회의 일정 확정");
        Paragraph dueAtParagraph = paragraphContaining(hwpFile, "기한: 2026년 5월 1일 09:30");
        Paragraph assigneeParagraph = paragraphContaining(hwpFile, "담당: 김철수");
        ParaShape decisionParaShape = hwpFile.getDocInfo().getParaShapeList().get(decisionParagraph.getHeader().getParaShapeId());
        ParaShape scheduleParaShape = hwpFile.getDocInfo().getParaShapeList().get(scheduleParagraph.getHeader().getParaShapeId());
        CharShape decisionCharShape = firstCharShape(hwpFile, decisionParagraph);

        assertThat(decisionCharShape.getCharColor().getValue()).isEqualTo(0);
        assertThat(decisionParaShape.getBorderFillId()).isEqualTo(2);
        assertThat(scheduleParaShape.getBorderFillId()).isEqualTo(2);
        assertNaturalParagraphSpacing(hwpFile, decisionParagraph);
        assertNaturalParagraphSpacing(hwpFile, scheduleParagraph);
        assertNaturalParagraphSpacing(hwpFile, dueAtParagraph);
        assertNaturalParagraphSpacing(hwpFile, assigneeParagraph);
        assertDefaultParagraphIndent(hwpFile, decisionParagraph);
        assertDefaultParagraphIndent(hwpFile, scheduleParagraph);
        assertDefaultParagraphIndent(hwpFile, dueAtParagraph);
        assertDefaultParagraphIndent(hwpFile, assigneeParagraph);
    }

    @Test
    @DisplayName("HWP는 페이지 모델 경계에 강제 빈 문단을 넣지 않는다")
    void render_doesNotInsertForcedBlankParagraphBetweenPageModels() throws Exception {
        MinutesViewSnapshot snapshot = MinutesViewSnapshot.builder()
                .sessionId(58L)
                .minutesId(303L)
                .title("페이지 경계 검증")
                .meetingAt(LocalDateTime.of(2026, 4, 28, 10, 0))
                .departmentName("개발팀")
                .author("작성자")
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
                                        .id("summary-0")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("첫 번째 청크 본문")
                                        .chunkIndex(0)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(40)
                                        .build()))
                        .build(),
                DocumentPageModel.builder()
                        .pageIndex(1)
                        .firstPage(false)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("summary-1")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("두 번째 청크 본문")
                                        .chunkIndex(1)
                                        .chunkTotal(2)
                                        .estimatedHeightMm(40)
                                        .build()))
                        .build()
        );

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, null, null);

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        int firstChunkIndex = paragraphIndexContaining(section, "첫 번째 청크 본문");
        int secondChunkIndex = paragraphIndexContaining(section, "두 번째 청크 본문");

        assertThat(firstChunkIndex).isGreaterThanOrEqualTo(0);
        assertThat(secondChunkIndex).isEqualTo(firstChunkIndex + 1);
        assertThat(countOccurrences(
                TextExtractor.extract(hwpFile, TextExtractMethod.InsertControlTextBetweenParagraphText),
                "주요 요약"
        )).isEqualTo(1);
    }

    @Test
    @DisplayName("PNG 로고는 JPG BinData로 정규화되고 header/GSO 제어문자로 연결된다")
    void render_embedsPngLogoInHeader() throws Exception {
        MinutesViewSnapshot snapshot = logoSnapshot("top-center");
        List<DocumentPageModel> pages = simplePages();

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, samplePngLogoBytes(5, 1), "image/png");

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        Paragraph anchorParagraph = firstParagraphWithHeader(hwpFile);
        ControlHeader header = firstHeader(hwpFile);
        Paragraph pictureParagraph = firstPictureParagraph(header);
        ControlPicture picture = firstPicture(header);
        CtrlHeaderGso pictureHeader = picture.getHeader();

        assertThat(hwpFile.getDocInfo().getBinDataList()).hasSizeGreaterThan(0);
        assertThat(hwpFile.getBinData().getEmbeddedBinaryDataList()).hasSize(1);
        assertThat(hwpFile.getBinData().getEmbeddedBinaryDataList().get(0).getName()).isEqualTo("Bin0001.jpg");
        assertThat(hwpFile.getBinData().getEmbeddedBinaryDataList().get(0).getData()).startsWith(jpegMagicBytes());
        assertThat(anchorParagraph.getHeader().getControlMask().hasHeaderFooter()).isTrue();
        assertThat(pictureParagraph.getHeader().getControlMask().hasGsoTable()).isTrue();
        assertThat(hasHeaderControlChar(anchorParagraph)).isTrue();
        assertThat(hasGsoControlChar(pictureParagraph)).isTrue();
        assertThat(header.getHeader().getApplyPage().name()).isEqualTo("BothPage");
        assertThat(picture.getShapeComponentPicture().getPictureInfo().getBinItemID()).isGreaterThan(0);
        assertThat(header.getListHeader().getTextWidth()).isEqualTo(CONTENT_WIDTH_UNITS);
        assertThat(pictureHeader.getProperty().getHorzRelTo()).isEqualTo(HorzRelTo.Para);
        assertThat(pictureHeader.getProperty().getVertRelTo()).isEqualTo(VertRelTo.Para);
        assertThat(pictureHeader.getxOffset()).isEqualTo(HWP_LOGO_CENTER_X_UNITS);
        assertThat(signedInt32(pictureHeader.getyOffset())).isEqualTo(toVerticalHwpUnit(-17.5d));
        assertLogoSize(picture, HWP_LOGO_MAX_WIDTH_UNITS, HWP_LOGO_WIDE_HEIGHT_UNITS);
        assertThat(signedInt32(pictureHeader.getyOffset()) + pictureHeader.getHeight()).isLessThan(A4_VERTICAL_MARGIN_UNITS);
        assertThat(picture.getShapeComponent().getOffsetX()).isZero();
        assertThat(picture.getShapeComponent().getOffsetY()).isZero();
    }

    @Test
    @DisplayName("정사각형 HWP 로고는 35mm 폭으로 늘어나지 않고 실제 폭 기준으로 right 정렬된다")
    void render_keepsSquareLogoRatioAndAlignsRightByDisplayWidth() throws Exception {
        MinutesViewSnapshot snapshot = logoSnapshot("bottom-right");
        List<DocumentPageModel> pages = simplePages();

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, samplePngLogoBytes(10, 10), "image/png");

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        ControlPicture picture = firstPicture(firstFooter(hwpFile));
        CtrlHeaderGso pictureHeader = picture.getHeader();

        assertThat(pictureHeader.getxOffset()).isEqualTo(HWP_LOGO_SQUARE_RIGHT_X_UNITS);
        assertThat(pictureHeader.getyOffset()).isEqualTo(HWP_MARGIN_LOGO_Y_UNITS);
        assertLogoSize(picture, HWP_LOGO_SQUARE_SIZE_UNITS, HWP_LOGO_MAX_HEIGHT_UNITS);
    }

    @Test
    @DisplayName("top-left와 top-right 로고는 두 번째 페이지 본문 시작선보다 위로 보정된다")
    void render_placesTopLeftAndTopRightLogoAboveNextPageBodyText() throws Exception {
        List<DocumentPageModel> pages = simplePages();

        RenderedDocument leftRendered = renderFromPageModels(logoSnapshot("top-left"), pages, samplePngLogoBytes(35, 12), "image/png");
        RenderedDocument rightRendered = renderFromPageModels(logoSnapshot("top-right"), pages, samplePngLogoBytes(35, 12), "image/png");

        ControlPicture leftPicture = firstPicture(firstHeader(HWPReader.fromInputStream(new ByteArrayInputStream(leftRendered.getContent()))));
        ControlPicture rightPicture = firstPicture(firstHeader(HWPReader.fromInputStream(new ByteArrayInputStream(rightRendered.getContent()))));
        CtrlHeaderGso leftHeader = leftPicture.getHeader();
        CtrlHeaderGso rightHeader = rightPicture.getHeader();

        assertThat(leftHeader.getProperty().getHorzRelTo()).isEqualTo(HorzRelTo.Para);
        assertThat(leftHeader.getProperty().getVertRelTo()).isEqualTo(VertRelTo.Para);
        assertThat(leftHeader.getxOffset()).isEqualTo(HWP_LOGO_LEFT_X_UNITS);
        assertThat(signedInt32(leftHeader.getyOffset())).isEqualTo(HWP_TOP_LOGO_Y_UNITS);
        assertThat(signedInt32(leftHeader.getyOffset()) + leftHeader.getHeight()).isLessThan(A4_VERTICAL_MARGIN_UNITS);
        assertThat(leftPicture.getShapeComponent().getOffsetX()).isZero();
        assertThat(leftPicture.getShapeComponent().getOffsetY()).isZero();
        assertThat(rightHeader.getProperty().getHorzRelTo()).isEqualTo(HorzRelTo.Para);
        assertThat(rightHeader.getProperty().getVertRelTo()).isEqualTo(VertRelTo.Para);
        assertThat(rightHeader.getxOffset()).isEqualTo(HWP_LOGO_RIGHT_X_UNITS);
        assertThat(signedInt32(rightHeader.getyOffset())).isEqualTo(HWP_TOP_LOGO_Y_UNITS);
        assertThat(signedInt32(rightHeader.getyOffset()) + rightHeader.getHeight()).isLessThan(A4_VERTICAL_MARGIN_UNITS);
        assertThat(rightPicture.getShapeComponent().getOffsetX()).isZero();
        assertThat(rightPicture.getShapeComponent().getOffsetY()).isZero();
    }

    @Test
    @DisplayName("JPG 로고는 JPG BinData로 유지되어 열 수 있는 HWP를 생성한다")
    void render_normalizesJpgLogoToJpgBinData() throws Exception {
        MinutesViewSnapshot snapshot = logoSnapshot("top-left");
        List<DocumentPageModel> pages = simplePages();

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, sampleJpegLogoBytes(), "image/jpeg");

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        assertThat(hwpFile.getDocInfo().getBinDataList()).hasSize(1);
        assertThat(hwpFile.getBinData().getEmbeddedBinaryDataList()).hasSize(1);
        assertThat(hwpFile.getBinData().getEmbeddedBinaryDataList().get(0).getName()).isEqualTo("Bin0001.jpg");
        assertThat(hwpFile.getBinData().getEmbeddedBinaryDataList().get(0).getData()).startsWith(jpegMagicBytes());
        assertThat(firstPicture(firstHeader(hwpFile))).isNotNull();
    }

    @Test
    @DisplayName("투명 PNG 로고는 흰 배경 JPG로 정규화되어 열 수 있는 HWP를 생성한다")
    void render_flattensTransparentPngLogoToJpgBinData() throws Exception {
        MinutesViewSnapshot snapshot = logoSnapshot("top-left");
        List<DocumentPageModel> pages = simplePages();

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, sampleTransparentPngLogoBytes(), "image/png");

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        assertThat(hwpFile.getBinData().getEmbeddedBinaryDataList()).hasSize(1);
        assertThat(hwpFile.getBinData().getEmbeddedBinaryDataList().get(0).getName()).isEqualTo("Bin0001.jpg");
        assertThat(hwpFile.getBinData().getEmbeddedBinaryDataList().get(0).getData()).startsWith(jpegMagicBytes());
        assertThat(firstPicture(firstHeader(hwpFile))).isNotNull();
    }

    @Test
    @DisplayName("SVG 로고는 HWP에 삽입하지 않고도 열 수 있는 문서를 생성한다")
    void render_skipsSvgLogoAndKeepsReadableHwp() throws Exception {
        MinutesViewSnapshot snapshot = logoSnapshot("top-left");
        List<DocumentPageModel> pages = simplePages();
        byte[] svgBytes = """
                <svg xmlns="http://www.w3.org/2000/svg" width="1" height="1">
                  <rect width="1" height="1" fill="black"/>
                </svg>
                """.getBytes();

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, svgBytes, "image/svg+xml");

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        assertThat(hwpFile.getDocInfo().getBinDataList()).isEmpty();
        assertThat(hwpFile.getBinData().getEmbeddedBinaryDataList()).isEmpty();
        assertThat(hasHeader(hwpFile)).isFalse();
    }

    @Test
    @DisplayName("깨진 이미지 바이트는 HWP에 삽입하지 않고도 열 수 있는 문서를 생성한다")
    void render_skipsCorruptLogoAndKeepsReadableHwp() throws Exception {
        MinutesViewSnapshot snapshot = logoSnapshot("bottom-right");
        List<DocumentPageModel> pages = simplePages();
        byte[] corruptImageBytes = "not-an-image".getBytes();

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, corruptImageBytes, "image/png");

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        assertThat(hwpFile.getDocInfo().getBinDataList()).isEmpty();
        assertThat(hwpFile.getBinData().getEmbeddedBinaryDataList()).isEmpty();
        assertThat(hasFooter(hwpFile)).isFalse();
    }

    @Test
    @DisplayName("bottom-right 로고 위치는 footer 그림 좌표로 반영된다")
    void render_placesBottomRightLogoInFooter() throws Exception {
        MinutesViewSnapshot snapshot = logoSnapshot("bottom-right");
        List<DocumentPageModel> pages = simplePages();

        RenderedDocument rendered = renderFromPageModels(snapshot, pages, samplePngLogoBytes(35, 12), "image/png");

        HWPFile hwpFile = HWPReader.fromInputStream(new ByteArrayInputStream(rendered.getContent()));
        Paragraph anchorParagraph = firstParagraphWithFooter(hwpFile);
        ControlFooter footer = firstFooter(hwpFile);
        Paragraph pictureParagraph = firstPictureParagraph(footer);
        ControlPicture picture = firstPicture(footer);
        CtrlHeaderGso pictureHeader = picture.getHeader();

        assertThat(footer.getHeader().getApplyPage().name()).isEqualTo("BothPage");
        assertThat(anchorParagraph.getHeader().getControlMask().hasHeaderFooter()).isTrue();
        assertThat(pictureParagraph.getHeader().getControlMask().hasGsoTable()).isTrue();
        assertThat(hasFooterControlChar(anchorParagraph)).isTrue();
        assertThat(hasGsoControlChar(pictureParagraph)).isTrue();
        assertThat(picture.getShapeComponentPicture().getPictureInfo().getBinItemID()).isGreaterThan(0);
        assertThat(footer.getListHeader().getTextWidth()).isEqualTo(CONTENT_WIDTH_UNITS);
        assertThat(pictureHeader.getProperty().getHorzRelTo()).isEqualTo(HorzRelTo.Para);
        assertThat(pictureHeader.getProperty().getVertRelTo()).isEqualTo(VertRelTo.Para);
        assertThat(pictureHeader.getxOffset()).isEqualTo(HWP_LOGO_RIGHT_X_UNITS);
        assertThat(pictureHeader.getyOffset()).isEqualTo(HWP_MARGIN_LOGO_Y_UNITS);
        assertLogoSize(picture, HWP_LOGO_MAX_WIDTH_UNITS, HWP_LOGO_MAX_HEIGHT_UNITS);
        assertThat(picture.getShapeComponent().getOffsetX()).isZero();
        assertThat(picture.getShapeComponent().getOffsetY()).isZero();
    }

    private PageDef firstPageDef(HWPFile hwpFile) {
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        for (Paragraph paragraph : section) {
            if (paragraph.getControlList() == null) {
                continue;
            }
            for (Control control : paragraph.getControlList()) {
                if (control instanceof ControlSectionDefine sectionDefine) {
                    return sectionDefine.getPageDef();
                }
            }
        }
        throw new AssertionError("Page definition was not found");
    }

    private Paragraph paragraphContaining(HWPFile hwpFile, String expectedText) throws Exception {
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        int index = paragraphIndexContaining(section, expectedText);
        if (index < 0) {
            throw new AssertionError("Paragraph was not found: " + expectedText);
        }
        return section.getParagraph(index);
    }

    private Paragraph paragraphContaining(Cell cell, String expectedText) throws Exception {
        for (Paragraph paragraph : cell.getParagraphList()) {
            if (paragraph.getText() == null) {
                continue;
            }
            String text = paragraph.getText().getNormalString(0);
            if (text != null && text.contains(expectedText)) {
                return paragraph;
            }
        }
        throw new AssertionError("Cell paragraph was not found: " + expectedText);
    }

    private int paragraphIndexContaining(Section section, String expectedText) throws Exception {
        for (int index = 0; index < section.getParagraphCount(); index++) {
            Paragraph paragraph = section.getParagraph(index);
            if (paragraph.getText() == null) {
                continue;
            }
            String text = paragraph.getText().getNormalString(0);
            if (text != null && text.contains(expectedText)) {
                return index;
            }
        }
        return -1;
    }

    private int paragraphIndexWithControl(Section section, Class<? extends Control> controlClass) {
        return paragraphIndexWithControl(section, controlClass, 0);
    }

    private int paragraphIndexWithControl(
            Section section,
            Class<? extends Control> controlClass,
            int controlOccurrence
    ) {
        int matchedControlCount = 0;
        for (int index = 0; index < section.getParagraphCount(); index++) {
            Paragraph paragraph = section.getParagraph(index);
            if (paragraph.getControlList() == null) {
                continue;
            }
            for (Control control : paragraph.getControlList()) {
                if (controlClass.isInstance(control)) {
                    if (matchedControlCount == controlOccurrence) {
                        return index;
                    }
                    matchedControlCount++;
                }
            }
        }
        return -1;
    }

    private String cellText(Cell cell) throws Exception {
        return cell.getParagraphList().getNormalString();
    }

    private List<Alignment> cellParagraphAlignments(HWPFile hwpFile, Cell cell) {
        List<Alignment> alignments = new ArrayList<>();
        for (Paragraph paragraph : cell.getParagraphList()) {
            ParaShape paraShape = hwpFile.getDocInfo().getParaShapeList().get(paragraph.getHeader().getParaShapeId());
            alignments.add(paraShape.getProperty1().getAlignment());
        }
        return alignments;
    }

    private int signedInt32(long unsignedValue) {
        return (int) unsignedValue;
    }

    private BorderFill borderFill(HWPFile hwpFile, int borderFillId) {
        assertThat(borderFillId).isPositive();
        return hwpFile.getDocInfo().getBorderFillList().get(borderFillId - 1);
    }

    private BorderType expectedHwpSeparatorBorder(DocumentSeparatorStyle style) {
        return switch (style) {
            case SOLID -> BorderType.Solid;
            case DOTTED, SQUARE_DOTTED -> BorderType.Dot;
            case SHORT_DASHED, DASHED -> BorderType.Dash;
            case LONG_DASHED -> BorderType.LongDash;
            case DASH_DOT -> BorderType.DashDot;
            case DASH_DOT_DOT -> BorderType.DashDotDot;
        };
    }

    private CharShape firstCharShape(HWPFile hwpFile, Paragraph paragraph) {
        CharPositionShapeIdPair pair = paragraph.getCharShape().getPositonShapeIdPairList().get(0);
        return hwpFile.getDocInfo().getCharShapeList().get((int) pair.getShapeId());
    }

    private void assertCharStyle(HWPFile hwpFile, Paragraph paragraph, int expectedBaseSize, boolean expectedBold) {
        CharShape charShape = firstCharShape(hwpFile, paragraph);
        assertThat(charShape.getBaseSize()).isEqualTo(expectedBaseSize);
        assertThat(charShape.getProperty().isBold()).isEqualTo(expectedBold);
        assertThat(charShape.getRatios().getArray()).containsOnly((short) 100);
        assertThat(charShape.getCharSpaces().getArray()).containsOnly((byte) 0);
        assertThat(charShape.getRelativeSizes().getArray()).containsOnly((short) 100);
        assertThat(charShape.getCharOffsets().getArray()).containsOnly((byte) 0);
    }

    private void assertNaturalParagraphSpacing(HWPFile hwpFile, Paragraph paragraph) {
        ParaShape paraShape = hwpFile.getDocInfo().getParaShapeList().get(paragraph.getHeader().getParaShapeId());
        assertThat(paraShape.getTopParaSpace()).isEqualTo(HWP_COMPACT_PARAGRAPH_SPACE);
        assertThat(paraShape.getBottomParaSpace()).isEqualTo(HWP_COMPACT_PARAGRAPH_SPACE);
        assertThat(paraShape.getLineSpace()).isEqualTo(HWP_DEFAULT_LINE_SPACE);
        assertThat(paraShape.getLineSpace2()).isEqualTo(HWP_DEFAULT_LINE_SPACE);
        assertThat(paraShape.getProperty1().getLineSpaceSort()).isEqualTo(LineSpaceSort.RatioForLetter);
        assertThat(paraShape.getProperty3().getLineSpaceSort()).isEqualTo(LineSpaceSort.RatioForLetter);
        assertThat(paraShape.getProperty2().isAutoAdjustGapHangulEnglish()).isTrue();
        assertThat(paraShape.getProperty2().isAutoAdjustGapHangulNumber()).isTrue();
    }

    private void assertDefaultParagraphIndent(HWPFile hwpFile, Paragraph paragraph) {
        ParaShape paraShape = hwpFile.getDocInfo().getParaShapeList().get(paragraph.getHeader().getParaShapeId());
        assertThat(paraShape.getLeftMargin()).isEqualTo(HWP_DEFAULT_LEFT_MARGIN);
        assertThat(paraShape.getIndent()).isEqualTo(HWP_DEFAULT_INDENT);
    }

    private String paragraphText(Paragraph paragraph) throws Exception {
        if (paragraph.getText() == null) {
            return "";
        }
        return paragraph.getText().getNormalString(0);
    }

    private int countOccurrences(String text, String token) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }

    private MinutesViewSnapshot designSnapshot() {
        return MinutesViewSnapshot.builder()
                .sessionId(60L)
                .minutesId(305L)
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
                                        .estimatedHeightMm(24)
                                        .build(),
                                DocumentSectionModel.builder()
                                        .id("summary-0")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("요약 내용")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(24)
                                        .build()))
                        .build()
        );
    }

    private MinutesViewSnapshot logoSnapshot(String logoPosition) {
        return MinutesViewSnapshot.builder()
                .sessionId(59L)
                .minutesId(304L)
                .title("로고 검증")
                .meetingAt(LocalDateTime.of(2026, 4, 28, 10, 0))
                .departmentName("개발팀")
                .author("작성자")
                .participants(List.of())
                .decisions(List.of())
                .schedules(List.of())
                .customFields(Map.of())
                .logoPosition(logoPosition)
                .build();
    }

    private List<DocumentPageModel> simplePages() {
        return List.of(
                DocumentPageModel.builder()
                        .pageIndex(0)
                        .firstPage(true)
                        .lastPage(true)
                        .sections(List.of(
                                DocumentSectionModel.builder()
                                        .id("summary-0")
                                        .sectionKey("summary")
                                        .headingKey("summary")
                                        .text("요약 내용")
                                        .chunkIndex(0)
                                        .chunkTotal(1)
                                        .estimatedHeightMm(40)
                                        .build()))
                        .build()
        );
    }

    private byte[] samplePngLogoBytes() {
        return Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/p9sAAAAASUVORK5CYII="
        );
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

    private byte[] sampleJpegLogoBytes() {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, 0xFFFFFF);
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ImageIO.write(image, "jpg", outputStream);
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to create test JPEG logo", e);
        }
    }

    private byte[] sampleTransparentPngLogoBytes() {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(new Color(255, 0, 0, 128));
        graphics.fillRect(0, 0, 2, 2);
        graphics.dispose();
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", outputStream);
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to create test PNG logo", e);
        }
    }

    private byte[] jpegMagicBytes() {
        return new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    }

    private void assertLogoSize(ControlPicture picture, int expectedWidth, int expectedHeight) {
        CtrlHeaderGso pictureHeader = picture.getHeader();
        assertThat(pictureHeader.getWidth()).isEqualTo(expectedWidth);
        assertThat(pictureHeader.getHeight()).isEqualTo(expectedHeight);
        assertThat(picture.getShapeComponent().getWidthAtCreate()).isEqualTo(expectedWidth);
        assertThat(picture.getShapeComponent().getHeightAtCreate()).isEqualTo(expectedHeight);
        assertThat(picture.getShapeComponent().getWidthAtCurrent()).isEqualTo(expectedWidth);
        assertThat(picture.getShapeComponent().getHeightAtCurrent()).isEqualTo(expectedHeight);
        assertThat(picture.getShapeComponentPicture().getImageWidth()).isEqualTo(expectedWidth);
        assertThat(picture.getShapeComponentPicture().getImageHeight()).isEqualTo(expectedHeight);
        assertThat(picture.getShapeComponentPicture().getRightTop().getX()).isEqualTo(expectedWidth);
        assertThat(picture.getShapeComponentPicture().getLeftBottom().getY()).isEqualTo(expectedHeight);
        assertThat(picture.getShapeComponentPicture().getRightBottom().getX()).isEqualTo(expectedWidth);
        assertThat(picture.getShapeComponentPicture().getRightBottom().getY()).isEqualTo(expectedHeight);
    }

    private static int toHorizontalHwpUnit(double millimeter) {
        return (int) Math.round(millimeter * 59528.0d / 210.0d);
    }

    private static int toVerticalHwpUnit(double millimeter) {
        return (int) Math.round(millimeter * 84188.0d / 297.0d);
    }

    private ControlHeader firstHeader(HWPFile hwpFile) {
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        for (Paragraph paragraph : section) {
            if (paragraph.getControlList() == null) {
                continue;
            }
            for (Control control : paragraph.getControlList()) {
                if (control instanceof ControlHeader header) {
                    return header;
                }
            }
        }
        throw new AssertionError("Header control was not found");
    }

    private ControlFooter firstFooter(HWPFile hwpFile) {
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        for (Paragraph paragraph : section) {
            if (paragraph.getControlList() == null) {
                continue;
            }
            for (Control control : paragraph.getControlList()) {
                if (control instanceof ControlFooter footer) {
                    return footer;
                }
            }
        }
        throw new AssertionError("Footer control was not found");
    }

    private ControlTable firstTable(HWPFile hwpFile) {
        return tableAt(hwpFile, 0);
    }

    private ControlTable tableAt(HWPFile hwpFile, int tableIndex) {
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        int matchedTableCount = 0;
        for (Paragraph paragraph : section) {
            if (paragraph.getControlList() == null) {
                continue;
            }
            for (Control control : paragraph.getControlList()) {
                if (control instanceof ControlTable table) {
                    if (matchedTableCount == tableIndex) {
                        return table;
                    }
                    matchedTableCount++;
                }
            }
        }
        throw new AssertionError("Table control was not found");
    }

    private boolean hasHeader(HWPFile hwpFile) {
        return findHeader(hwpFile) != null;
    }

    private boolean hasFooter(HWPFile hwpFile) {
        return findFooter(hwpFile) != null;
    }

    private ControlHeader findHeader(HWPFile hwpFile) {
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        for (Paragraph paragraph : section) {
            if (paragraph.getControlList() == null) {
                continue;
            }
            for (Control control : paragraph.getControlList()) {
                if (control instanceof ControlHeader header) {
                    return header;
                }
            }
        }
        return null;
    }

    private ControlFooter findFooter(HWPFile hwpFile) {
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        for (Paragraph paragraph : section) {
            if (paragraph.getControlList() == null) {
                continue;
            }
            for (Control control : paragraph.getControlList()) {
                if (control instanceof ControlFooter footer) {
                    return footer;
                }
            }
        }
        return null;
    }

    private ControlPicture firstPicture(ControlHeader header) {
        for (Paragraph paragraph : header.getParagraphList()) {
            ControlPicture picture = firstPicture(paragraph);
            if (picture != null) {
                return picture;
            }
        }
        throw new AssertionError("Header picture control was not found");
    }

    private ControlPicture firstPicture(ControlFooter footer) {
        for (Paragraph paragraph : footer.getParagraphList()) {
            ControlPicture picture = firstPicture(paragraph);
            if (picture != null) {
                return picture;
            }
        }
        throw new AssertionError("Footer picture control was not found");
    }

    private ControlPicture firstPicture(Paragraph paragraph) {
        if (paragraph.getControlList() == null) {
            return null;
        }
        for (Control control : paragraph.getControlList()) {
            if (control instanceof ControlPicture picture) {
                return picture;
            }
        }
        return null;
    }

    private Paragraph firstParagraphWithHeader(HWPFile hwpFile) {
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        for (Paragraph paragraph : section) {
            if (paragraph.getControlList() == null) {
                continue;
            }
            for (Control control : paragraph.getControlList()) {
                if (control instanceof ControlHeader) {
                    return paragraph;
                }
            }
        }
        throw new AssertionError("Header anchor paragraph was not found");
    }

    private Paragraph firstParagraphWithFooter(HWPFile hwpFile) {
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        for (Paragraph paragraph : section) {
            if (paragraph.getControlList() == null) {
                continue;
            }
            for (Control control : paragraph.getControlList()) {
                if (control instanceof ControlFooter) {
                    return paragraph;
                }
            }
        }
        throw new AssertionError("Footer anchor paragraph was not found");
    }

    private Paragraph firstParagraphWithTable(HWPFile hwpFile) {
        Section section = hwpFile.getBodyText().getSectionList().get(0);
        for (Paragraph paragraph : section) {
            if (paragraph.getControlList() == null) {
                continue;
            }
            for (Control control : paragraph.getControlList()) {
                if (control instanceof ControlTable) {
                    return paragraph;
                }
            }
        }
        throw new AssertionError("Table anchor paragraph was not found");
    }

    private Paragraph firstPictureParagraph(ControlHeader header) {
        for (Paragraph paragraph : header.getParagraphList()) {
            if (firstPicture(paragraph) != null) {
                return paragraph;
            }
        }
        throw new AssertionError("Header picture paragraph was not found");
    }

    private Paragraph firstPictureParagraph(ControlFooter footer) {
        for (Paragraph paragraph : footer.getParagraphList()) {
            if (firstPicture(paragraph) != null) {
                return paragraph;
            }
        }
        throw new AssertionError("Footer picture paragraph was not found");
    }

    private boolean hasHeaderControlChar(Paragraph paragraph) {
        for (HWPChar character : paragraph.getText().getCharList()) {
            if (character instanceof HWPCharControlExtend control && control.isHeader()) {
                return true;
            }
        }
        return false;
    }

    private boolean hasFooterControlChar(Paragraph paragraph) {
        for (HWPChar character : paragraph.getText().getCharList()) {
            if (character instanceof HWPCharControlExtend control && control.isFooter()) {
                return true;
            }
        }
        return false;
    }

    private boolean hasGsoControlChar(Paragraph paragraph) {
        for (HWPChar character : paragraph.getText().getCharList()) {
            if (character instanceof HWPCharControlExtend control && control.isGSO()) {
                return true;
            }
        }
        return false;
    }

    private boolean hasTableControlChar(Paragraph paragraph) {
        for (HWPChar character : paragraph.getText().getCharList()) {
            if (character instanceof HWPCharControlExtend control && control.isTable()) {
                return true;
            }
        }
        return false;
    }
}
