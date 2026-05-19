package meetings.minutes.service.document.renderer;

import kr.dogfoot.hwplib.object.bodytext.control.ControlFooter;
import kr.dogfoot.hwplib.object.bodytext.control.ControlHeader;
import kr.dogfoot.hwplib.object.HWPFile;
import kr.dogfoot.hwplib.object.bodytext.Section;
import kr.dogfoot.hwplib.object.bodytext.control.Control;
import kr.dogfoot.hwplib.object.bodytext.control.ControlSectionDefine;
import kr.dogfoot.hwplib.object.bodytext.control.ControlTable;
import kr.dogfoot.hwplib.object.bodytext.control.ControlType;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.CtrlHeaderGso;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.gso.GsoHeaderProperty;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.gso.HeightCriterion;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.gso.HorzRelTo;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.gso.ObjectNumberSort;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.gso.RelativeArrange;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.gso.TextHorzArrange;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.gso.TextFlowMethod;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.gso.VertRelTo;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.gso.WidthCriterion;
import kr.dogfoot.hwplib.object.bodytext.control.ctrlheader.header.HeaderFooterApplyPage;
import kr.dogfoot.hwplib.object.bodytext.control.gso.ControlPicture;
import kr.dogfoot.hwplib.object.bodytext.control.gso.GsoControlType;
import kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponent.ShapeComponent;
import kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponent.ShapeComponentNormal;
import kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponent.lineinfo.LineArrowShape;
import kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponent.lineinfo.LineArrowSize;
import kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponent.lineinfo.LineEndShape;
import kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponent.lineinfo.LineInfo;
import kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponent.lineinfo.LineInfoProperty;
import kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponent.lineinfo.LineType;
import kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponent.lineinfo.OutlineStyle;
import kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponent.shadowinfo.ShadowInfo;
import kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponent.shadowinfo.ShadowType;
import kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponenteach.ShapeComponentPicture;
import kr.dogfoot.hwplib.object.bodytext.control.sectiondefine.PageDef;
import kr.dogfoot.hwplib.object.bodytext.control.table.Cell;
import kr.dogfoot.hwplib.object.bodytext.control.table.Row;
import kr.dogfoot.hwplib.object.bodytext.paragraph.Paragraph;
import kr.dogfoot.hwplib.object.docinfo.BinData;
import kr.dogfoot.hwplib.object.docinfo.BorderFill;
import kr.dogfoot.hwplib.object.docinfo.CharShape;
import kr.dogfoot.hwplib.object.docinfo.DocInfo;
import kr.dogfoot.hwplib.object.docinfo.FaceName;
import kr.dogfoot.hwplib.object.docinfo.ParaShape;
import kr.dogfoot.hwplib.object.docinfo.bindata.BinDataCompress;
import kr.dogfoot.hwplib.object.docinfo.bindata.BinDataState;
import kr.dogfoot.hwplib.object.docinfo.bindata.BinDataType;
import kr.dogfoot.hwplib.object.docinfo.borderfill.BorderThickness;
import kr.dogfoot.hwplib.object.docinfo.borderfill.BorderType;
import kr.dogfoot.hwplib.object.docinfo.borderfill.EachBorder;
import kr.dogfoot.hwplib.object.docinfo.borderfill.fillinfo.PictureEffect;
import kr.dogfoot.hwplib.object.docinfo.parashape.Alignment;
import kr.dogfoot.hwplib.object.docinfo.parashape.LineSpaceSort;
import kr.dogfoot.hwplib.tool.blankfilemaker.BlankFileMaker;
import kr.dogfoot.hwplib.writer.HWPWriter;
import lombok.extern.slf4j.Slf4j;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.service.document.layout.HwpMarginLogoPlacement;
import meetings.minutes.service.document.layout.contract.LayoutContract;
import meetings.minutes.service.document.layout.contract.LayoutContractLoader;
import meetings.minutes.service.document.model.DocumentFlowSection;
import meetings.minutes.service.document.model.DocumentSectionPlan;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.minutes.service.document.renderer.model.RenderedDocument;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Flow section plan을 HWP 문서로 렌더링하는 컴포넌트다.
 *
 * <p>호출자/맥락: {@code MinutesDocumentServiceImpl.renderByFormat}의 HWP 분기에서 호출한다.
 *
 * <p>책임:
 * <ul>
 *   <li>기존 회의록 스냅샷과 섹션 계획을 한글 문단 구조로 변환한다.</li>
 *   <li>PDF/DOCX와 같은 회의록 내용 순서와 로고 배치 정책을 유지한다.</li>
 *   <li>렌더 결과를 다운로드 가능한 {@code .hwp} 바이너리로 직렬화한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: snapshot/sectionPlan -> HWPFile 구성 -> 바이트 배열 직렬화 -> RenderedDocument
 *
 * <p>부작용: 없음 (메모리 내 문서 생성)
 */
@Component
@Slf4j
public class MinutesHwpRenderer {

    private static final LayoutContract LAYOUT_CONTRACT = LayoutContractLoader.loadDefault();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy년 M월 d일");
    private static final DateTimeFormatter SCHEDULE_DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy년 M월 d일 HH:mm");
    private static final int A4_WIDTH_HWP_UNIT = toHorizontalHwpUnit(LAYOUT_CONTRACT.page().widthMm());
    private static final int A4_HEIGHT_HWP_UNIT = toVerticalHwpUnit(LAYOUT_CONTRACT.page().heightMm());
    private static final int A4_SIDE_MARGIN_HWP_UNIT = toHorizontalHwpUnit(LAYOUT_CONTRACT.page().margin().leftMm());
    private static final int A4_VERTICAL_MARGIN_HWP_UNIT = toVerticalHwpUnit(LAYOUT_CONTRACT.page().margin().topMm());
    private static final int A4_RIGHT_MARGIN_HWP_UNIT = toHorizontalHwpUnit(LAYOUT_CONTRACT.page().margin().rightMm());
    private static final int A4_BOTTOM_MARGIN_HWP_UNIT = toVerticalHwpUnit(LAYOUT_CONTRACT.page().margin().bottomMm());
    private static final int CONTENT_WIDTH_HWP_UNIT = toHorizontalHwpUnit(
            LAYOUT_CONTRACT.page().widthMm()
                    - LAYOUT_CONTRACT.page().margin().leftMm()
                    - LAYOUT_CONTRACT.page().margin().rightMm()
    );
    private static final int FIRST_PAGE_META_ROW_HEIGHT_HWP_UNIT = toVerticalHwpUnit(20);
    private static final int FIRST_PAGE_TITLE_ROW_HEIGHT_HWP_UNIT = toVerticalHwpUnit(12);
    private static final int FIRST_PAGE_META_HEIGHT_HWP_UNIT = FIRST_PAGE_META_ROW_HEIGHT_HWP_UNIT + FIRST_PAGE_TITLE_ROW_HEIGHT_HWP_UNIT;
    private static final int FIRST_PAGE_SEPARATOR_HEIGHT_HWP_UNIT = toVerticalHwpUnit(4);
    private static final int NO_BORDER_FILL_ID = 2;
    private static final String HWP_LOGO_IMAGE_EXTENSION = "jpg";
    private static final int TITLE_FONT_SIZE = 1400;
    private static final int SECTION_FONT_SIZE = 1000;
    private static final int BODY_FONT_SIZE = 1000;
    private static final int META_VALUE_FONT_SIZE = 1000;
    private static final int COMPACT_PARAGRAPH_SPACE = 0;
    private static final int HWP_DEFAULT_LINE_SPACE = 160;
    private static final int HWP_DEFAULT_LEFT_MARGIN = 0;
    private static final int HWP_DEFAULT_INDENT = 0;
    private static final long BLACK = 0;

    private static final Map<String, String> SECTION_LABELS = Map.of(
            "participants", "참석자",
            "meetingOverview", "회의 개요",
            "summary", "주요 요약",
            "meetingContent", "회의 내용",
            "remarks", "비고",
            "decisions", "결정 사항",
            "schedules", "향후 일정"
    );

    /**
     * 회의록 스냅샷/섹션 계획을 HWP 바이트로 렌더링한다.
     *
     * <p>호출자/맥락: 문서 생성 서비스가 HWP 포맷 요청을 처리할 때 사용한다.
     *
     * <p>데이터 흐름: 섹션 계획 루프 -> 텍스트 문단 구성 -> HWP 문단 생성 -> 바이트 반환
     *
     * <p>부작용: 없음
     *
     * <p>반환값: HWP 파일명, MIME 타입, 바이트를 포함한 렌더 결과
     *
     * @param snapshot 렌더링에 필요한 회의록 스냅샷
     * @param sectionPlan 자동 흐름 문서 섹션 계획
     * @param logoBytes 로고 이미지 바이트
     * @param logoMimeType 로고 MIME 타입
     * @return HWP 렌더 결과
     * @throws IllegalStateException 문서 직렬화 또는 핵심 렌더 과정이 실패할 때
     */
    public RenderedDocument render(
            MinutesViewSnapshot snapshot,
            DocumentSectionPlan sectionPlan,
            byte[] logoBytes,
            String logoMimeType
    ) {
        List<DocumentFlowSection> flowSections = sectionPlan == null || sectionPlan.getSections() == null
                ? List.of()
                : sectionPlan.getSections();
        MinutesViewSnapshot flowSnapshot = snapshotForFlowPlan(snapshot, flowSections);
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            HWPFile hwpFile = BlankFileMaker.make();
            DocInfo docInfo = hwpFile.getDocInfo();
            int baseFaceNameId = docInfo.getHangulFaceNameList().size();
            FaceName hangulFaceName = docInfo.getHangulFaceNameList().get(0).clone();
            hangulFaceName.setName("맑은 고딕");
            hangulFaceName.setBaseFontName("Malgun Gothic");
            docInfo.getHangulFaceNameList().add(hangulFaceName);
            FaceName englishFaceName = docInfo.getEnglishFaceNameList().get(0).clone();
            englishFaceName.setName("맑은 고딕");
            englishFaceName.setBaseFontName("Malgun Gothic");
            docInfo.getEnglishFaceNameList().add(englishFaceName);
            FaceName hanjaFaceName = docInfo.getHanjaFaceNameList().get(0).clone();
            hanjaFaceName.setName("맑은 고딕");
            hanjaFaceName.setBaseFontName("Malgun Gothic");
            docInfo.getHanjaFaceNameList().add(hanjaFaceName);
            FaceName japaneseFaceName = docInfo.getJapaneseFaceNameList().get(0).clone();
            japaneseFaceName.setName("맑은 고딕");
            japaneseFaceName.setBaseFontName("Malgun Gothic");
            docInfo.getJapaneseFaceNameList().add(japaneseFaceName);
            FaceName etcFaceName = docInfo.getEtcFaceNameList().get(0).clone();
            etcFaceName.setName("맑은 고딕");
            etcFaceName.setBaseFontName("Malgun Gothic");
            docInfo.getEtcFaceNameList().add(etcFaceName);
            FaceName symbolFaceName = docInfo.getSymbolFaceNameList().get(0).clone();
            symbolFaceName.setName("맑은 고딕");
            symbolFaceName.setBaseFontName("Malgun Gothic");
            docInfo.getSymbolFaceNameList().add(symbolFaceName);
            FaceName userFaceName = docInfo.getUserFaceNameList().get(0).clone();
            userFaceName.setName("맑은 고딕");
            userFaceName.setBaseFontName("Malgun Gothic");
            docInfo.getUserFaceNameList().add(userFaceName);

            int titleCharShapeId = addCharShape(docInfo, baseFaceNameId, TITLE_FONT_SIZE, true, BLACK);
            int metaValueCharShapeId = addCharShape(docInfo, baseFaceNameId, META_VALUE_FONT_SIZE, false, BLACK);
            int sectionTitleCharShapeId = addCharShape(docInfo, baseFaceNameId, SECTION_FONT_SIZE, true, BLACK);
            int bodyCharShapeId = addCharShape(docInfo, baseFaceNameId, BODY_FONT_SIZE, false, BLACK);
            int separatorBorderFillId = addSeparatorBorderFill(docInfo, flowSnapshot.getDocumentSeparatorStyle());

            int titleParaShapeId = addParaShape(
                    docInfo, Alignment.Center, HWP_DEFAULT_LEFT_MARGIN, HWP_DEFAULT_INDENT, 0, 0, HWP_DEFAULT_LINE_SPACE
            );
            int metaRightValueParaShapeId = addParaShape(
                    docInfo, Alignment.Right, HWP_DEFAULT_LEFT_MARGIN, HWP_DEFAULT_INDENT, 0, 0, HWP_DEFAULT_LINE_SPACE
            );
            int sectionHeadingParaShapeId = addParaShape(
                    docInfo,
                    Alignment.Left,
                    HWP_DEFAULT_LEFT_MARGIN,
                    HWP_DEFAULT_INDENT,
                    COMPACT_PARAGRAPH_SPACE,
                    COMPACT_PARAGRAPH_SPACE,
                    HWP_DEFAULT_LINE_SPACE
            );
            int bodyParaShapeId = addParaShape(
                    docInfo,
                    Alignment.Left,
                    HWP_DEFAULT_LEFT_MARGIN,
                    HWP_DEFAULT_INDENT,
                    COMPACT_PARAGRAPH_SPACE,
                    COMPACT_PARAGRAPH_SPACE,
                    HWP_DEFAULT_LINE_SPACE
            );
            int listParaShapeId = addParaShape(
                    docInfo,
                    Alignment.Left,
                    HWP_DEFAULT_LEFT_MARGIN,
                    HWP_DEFAULT_INDENT,
                    COMPACT_PARAGRAPH_SPACE,
                    COMPACT_PARAGRAPH_SPACE,
                    HWP_DEFAULT_LINE_SPACE
            );
            int scheduleMetaParaShapeId = addParaShape(
                    docInfo,
                    Alignment.Left,
                    HWP_DEFAULT_LEFT_MARGIN,
                    HWP_DEFAULT_INDENT,
                    COMPACT_PARAGRAPH_SPACE,
                    COMPACT_PARAGRAPH_SPACE,
                    HWP_DEFAULT_LINE_SPACE
            );

            Section section = hwpFile.getBodyText().getSectionList().get(0);
            if (section.getParagraphCount() > 0) {
                Paragraph firstParagraph = section.getParagraph(0);
                if (firstParagraph.getControlList() != null) {
                    for (Control control : firstParagraph.getControlList()) {
                        if (control instanceof ControlSectionDefine sectionDefine) {
                            PageDef pageDef = sectionDefine.getPageDef();
                            pageDef.setPaperWidth(A4_WIDTH_HWP_UNIT);
                            pageDef.setPaperHeight(A4_HEIGHT_HWP_UNIT);
                            pageDef.setLeftMargin(A4_SIDE_MARGIN_HWP_UNIT);
                            pageDef.setRightMargin(A4_RIGHT_MARGIN_HWP_UNIT);
                            pageDef.setTopMargin(A4_VERTICAL_MARGIN_HWP_UNIT);
                            pageDef.setBottomMargin(A4_BOTTOM_MARGIN_HWP_UNIT);
                        }
                    }
                }
            }
            configurePageLogoInHeaderFooter(
                    hwpFile,
                    section,
                    logoBytes,
                    logoMimeType,
                    flowSnapshot.getLogoPosition(),
                    bodyParaShapeId,
                    bodyCharShapeId
            );

            String lastHeadingIdentity = null;
            boolean hasRenderedSectionHeading = false;

            String date = flowSnapshot.getMeetingAt() == null ? "" : flowSnapshot.getMeetingAt().format(DATE_FORMATTER);
            appendFirstPageCompanyHeader(section, flowSnapshot, titleParaShapeId, bodyCharShapeId);
            appendFirstPageMetaTable(
                    section,
                    flowSnapshot,
                    date,
                    titleParaShapeId,
                    metaRightValueParaShapeId,
                    titleCharShapeId,
                    metaValueCharShapeId,
                    bodyCharShapeId
            );
            appendFirstPageDesignBridge(section, separatorBorderFillId, bodyParaShapeId, bodyCharShapeId);

            for (DocumentFlowSection flowSection : flowSections) {
                String sectionKey = Objects.toString(flowSection.getSectionKey(), "");
                String headingKey = Objects.toString(flowSection.getHeadingKey(), "");
                String headingIdentity = "custom".equals(sectionKey)
                        ? "custom:" + headingKey
                        : "base:" + sectionKey;

                if (!headingIdentity.equals(lastHeadingIdentity)) {
                    String label = "custom".equals(sectionKey)
                            ? headingKey
                            : SECTION_LABELS.getOrDefault(sectionKey, headingKey);
                    if (hasRenderedSectionHeading) {
                        appendBlankParagraph(section, bodyParaShapeId, bodyCharShapeId);
                    }
                    appendSectionHeading(section, label, sectionHeadingParaShapeId, sectionTitleCharShapeId);
                    hasRenderedSectionHeading = true;
                }
                lastHeadingIdentity = headingIdentity;

                appendFlowSection(
                        section,
                        flowSection,
                        bodyParaShapeId,
                        listParaShapeId,
                        scheduleMetaParaShapeId,
                        bodyCharShapeId
                );
            }

            HWPWriter.toStream(hwpFile, outputStream);
            return RenderedDocument.builder()
                    .content(outputStream.toByteArray())
                    .fileName("minutes-session-%d.hwp".formatted(flowSnapshot.getSessionId()))
                    .mimeType(MinutesDocumentFormat.HWP.getMimeType())
                    .build();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to render HWP document", e);
        }
    }

    private void appendFlowSection(
            Section section,
            DocumentFlowSection flowSection,
            int bodyParaShapeId,
            int listParaShapeId,
            int scheduleMetaParaShapeId,
            int bodyCharShapeId
    ) throws Exception {
        String sectionKey = Objects.toString(flowSection.getSectionKey(), "");
        if ("decisions".equals(sectionKey)) {
            for (String decision : safeList(flowSection.getDecisions())) {
                if (!Objects.toString(decision, "").isBlank()) {
                    appendParagraph(section, "• " + decision, listParaShapeId, bodyCharShapeId);
                }
            }
            return;
        }
        if ("schedules".equals(sectionKey)) {
            for (MinutesViewSnapshot.ScheduleSnapshot schedule : safeSchedules(flowSection.getSchedules())) {
                if (schedule != null && !Objects.toString(schedule.getName(), "").isBlank()) {
                    appendParagraph(section, "- " + Objects.toString(schedule.getName(), ""), listParaShapeId, bodyCharShapeId);
                    if (schedule.getDueAt() != null) {
                        appendParagraph(section, "기한: " + schedule.getDueAt().format(SCHEDULE_DATE_TIME_FORMATTER), scheduleMetaParaShapeId, bodyCharShapeId);
                    }
                    if (!Objects.toString(schedule.getAssignee(), "").isBlank()) {
                        appendParagraph(section, "담당: " + schedule.getAssignee(), scheduleMetaParaShapeId, bodyCharShapeId);
                    }
                }
            }
            return;
        }
        appendParagraph(section, Objects.toString(flowSection.getText(), ""), bodyParaShapeId, bodyCharShapeId);
    }

    private MinutesViewSnapshot snapshotForFlowPlan(
            MinutesViewSnapshot snapshot,
            List<DocumentFlowSection> sections
    ) {
        List<String> participants = sections.stream()
                .filter(section -> "participants".equals(section.getSectionKey()))
                .map(DocumentFlowSection::getText)
                .filter(text -> !Objects.toString(text, "").isBlank())
                .flatMap(text -> List.of(text.split(",")).stream())
                .map(String::trim)
                .filter(text -> !text.isBlank())
                .toList();
        List<String> decisions = sections.stream()
                .filter(section -> "decisions".equals(section.getSectionKey()))
                .flatMap(section -> safeList(section.getDecisions()).stream())
                .filter(decision -> !Objects.toString(decision, "").isBlank())
                .map(String::trim)
                .toList();
        List<MinutesViewSnapshot.ScheduleSnapshot> schedules = sections.stream()
                .filter(section -> "schedules".equals(section.getSectionKey()))
                .flatMap(section -> safeSchedules(section.getSchedules()).stream())
                .filter(schedule -> schedule != null && !Objects.toString(schedule.getName(), "").isBlank())
                .toList();

        return MinutesViewSnapshot.builder()
                .sessionId(snapshot.getSessionId())
                .minutesId(snapshot.getMinutesId())
                .title(snapshot.getTitle())
                .meetingAt(snapshot.getMeetingAt())
                .departmentName(snapshot.getDepartmentName())
                .author(snapshot.getAuthor())
                .meetingOverview(snapshot.getMeetingOverview())
                .summary(snapshot.getSummary())
                .meetingContent(snapshot.getMeetingContent())
                .remarks(snapshot.getRemarks())
                .participants(participants.isEmpty() ? snapshot.getParticipants() : participants)
                .decisions(decisions.isEmpty() ? snapshot.getDecisions() : decisions)
                .schedules(schedules.isEmpty() ? snapshot.getSchedules() : schedules)
                .sectionOrders(snapshot.getSectionOrders())
                .customFields(snapshot.getCustomFields())
                .logoFileId(snapshot.getLogoFileId())
                .logoPosition(snapshot.getLogoPosition())
                .companyHeaderCenterText(snapshot.getCompanyHeaderCenterText())
                .documentSeparatorStyle(snapshot.getDocumentSeparatorStyle())
                .build();
    }

    private List<String> safeList(List<String> values) {
        return values == null ? List.of() : values;
    }

    private List<MinutesViewSnapshot.ScheduleSnapshot> safeSchedules(
            List<MinutesViewSnapshot.ScheduleSnapshot> schedules
    ) {
        return schedules == null ? List.of() : schedules;
    }

    private static void configurePageLogoInHeaderFooter(
            HWPFile hwpFile,
            Section section,
            byte[] logoBytes,
            String logoMimeType,
            String logoPositionRaw,
            int paraShapeId,
            int charShapeId
    ) {
        if (logoBytes == null || logoBytes.length == 0) {
            return;
        }

        try {
            HwpLogoImage logoImage = prepareLogoImageForHwp(logoBytes, logoMimeType);
            if (logoImage == null) {
                return;
            }

            HwpLogoSize logoSize = logoImage.size();
            HwpMarginLogoPlacement logoPlacement = HwpMarginLogoPlacement.resolve(
                    LAYOUT_CONTRACT,
                    logoPositionRaw,
                    logoSize.widthMm(),
                    logoSize.heightMm()
            );
            int binItemId = embedLogoBinary(hwpFile, logoImage.bytes());
            Paragraph anchorParagraph = section.getParagraphCount() == 0
                    ? section.addNewParagraph()
                    : section.getParagraph(0);

            if (logoPlacement.top()) {
                ensureParagraphText(anchorParagraph);
                anchorParagraph.getText().addExtendCharForHeader();
                ControlHeader header = (ControlHeader) anchorParagraph.addNewControl(ControlType.Header);
                header.getHeader().setApplyPage(HeaderFooterApplyPage.BothPage);
                header.getHeader().setCreateIndex(0);
                appendLogoPicture(header, logoPlacement, logoSize, binItemId, paraShapeId, charShapeId);
                return;
            }

            ensureParagraphText(anchorParagraph);
            anchorParagraph.getText().addExtendCharForFooter();
            ControlFooter footer = (ControlFooter) anchorParagraph.addNewControl(ControlType.Footer);
            footer.getHeader().setApplyPage(HeaderFooterApplyPage.BothPage);
            footer.getHeader().setCreateIndex(0);
            appendLogoPicture(footer, logoPlacement, logoSize, binItemId, paraShapeId, charShapeId);
        } catch (Exception e) {
            log.warn("Failed to configure logo in HWP header/footer", e);
        }
    }

    private static void appendFirstPageMetaTable(
            Section section,
            MinutesViewSnapshot snapshot,
            String date,
            int titleParaShapeId,
            int metaRightValueParaShapeId,
            int titleCharShapeId,
            int metaValueCharShapeId,
            int bodyCharShapeId
    ) throws Exception {
        Paragraph tableAnchorParagraph = section.addNewParagraph();
        tableAnchorParagraph.getHeader().setParaShapeId(titleParaShapeId);
        tableAnchorParagraph.getHeader().setStyleId((short) 0);
        tableAnchorParagraph.createText();
        tableAnchorParagraph.getText().addExtendCharForTable();
        tableAnchorParagraph.createCharShape();
        tableAnchorParagraph.getCharShape().addParaCharShape(0, bodyCharShapeId);

        ControlTable metaTable = (ControlTable) tableAnchorParagraph.addNewControl(ControlType.Table);
        configureMetaTableHeader(metaTable);
        configureMetaTableGrid(metaTable);

        Row metaRow = metaTable.addNewRow();
        Cell metaCell = metaRow.addNewCell();
        configureTableCell(metaCell, 0, 0, 2, CONTENT_WIDTH_HWP_UNIT, FIRST_PAGE_META_ROW_HEIGHT_HWP_UNIT, NO_BORDER_FILL_ID);
        for (String metadataLine : metadataLines(snapshot, date)) {
            appendCellParagraph(
                    metaCell,
                    metadataLine,
                    metaRightValueParaShapeId,
                    metaValueCharShapeId
            );
        }

        Row titleRow = metaTable.addNewRow();
        Cell titleCell = titleRow.addNewCell();
        configureTableCell(titleCell, 0, 1, 2, CONTENT_WIDTH_HWP_UNIT, FIRST_PAGE_TITLE_ROW_HEIGHT_HWP_UNIT, NO_BORDER_FILL_ID);
        appendCellParagraph(
                titleCell,
                Objects.toString(snapshot.getTitle(), ""),
                titleParaShapeId,
                titleCharShapeId
        );
    }

    private static List<String> metadataLines(MinutesViewSnapshot snapshot, String date) {
        java.util.ArrayList<String> metadataLines = new java.util.ArrayList<>();
        if (!Objects.toString(date, "").isBlank()) {
            metadataLines.add("회의 일시: " + date);
        }
        String departmentName = Objects.toString(snapshot.getDepartmentName(), "");
        if (!departmentName.isBlank()) {
            metadataLines.add("부서: " + departmentName);
        }
        String author = Objects.toString(snapshot.getAuthor(), "");
        if (!author.isBlank()) {
            metadataLines.add("작성자: " + author);
        }
        return metadataLines;
    }

    private static void appendFirstPageCompanyHeader(
            Section section,
            MinutesViewSnapshot snapshot,
            int centerParaShapeId,
            int bodyCharShapeId
    ) throws Exception {
        String centerText = Objects.toString(snapshot.getCompanyHeaderCenterText(), "");
        if (!centerText.isBlank()) {
            appendParagraph(section, centerText, centerParaShapeId, bodyCharShapeId);
        }
    }

    private static void appendFirstPageDesignBridge(
            Section section,
            int separatorBorderFillId,
            int bodyParaShapeId,
            int bodyCharShapeId
    ) throws Exception {
        Paragraph tableAnchorParagraph = section.addNewParagraph();
        tableAnchorParagraph.getHeader().setParaShapeId(bodyParaShapeId);
        tableAnchorParagraph.getHeader().setStyleId((short) 0);
        tableAnchorParagraph.createText();
        tableAnchorParagraph.getText().addExtendCharForTable();
        tableAnchorParagraph.createCharShape();
        tableAnchorParagraph.getCharShape().addParaCharShape(0, bodyCharShapeId);

        ControlTable separatorTable = (ControlTable) tableAnchorParagraph.addNewControl(ControlType.Table);
        configureSeparatorTableHeader(separatorTable);
        configureSeparatorTableGrid(separatorTable, separatorBorderFillId);

        Row separatorRow = separatorTable.addNewRow();
        Cell separatorCell = separatorRow.addNewCell();
        configureTableCell(
                separatorCell,
                0,
                0,
                1,
                CONTENT_WIDTH_HWP_UNIT,
                FIRST_PAGE_SEPARATOR_HEIGHT_HWP_UNIT,
                separatorBorderFillId
        );
        appendCellParagraph(separatorCell, "", bodyParaShapeId, bodyCharShapeId);
    }

    private static int addSeparatorBorderFill(DocInfo docInfo, DocumentSeparatorStyle style) {
        BorderFill borderFill = docInfo.addNewBorderFill();
        configureBorder(borderFill.getLeftBorder(), BorderType.None, BorderThickness.MM0_1);
        configureBorder(borderFill.getRightBorder(), BorderType.None, BorderThickness.MM0_1);
        configureBorder(borderFill.getTopBorder(), BorderType.None, BorderThickness.MM0_1);
        configureBorder(borderFill.getBottomBorder(), resolveSeparatorBorder(style), BorderThickness.MM0_3);
        configureBorder(borderFill.getDiagonalBorder(), BorderType.None, BorderThickness.MM0_1);
        return docInfo.getBorderFillList().size();
    }

    private static void configureBorder(
            EachBorder border,
            BorderType type,
            BorderThickness thickness
    ) {
        border.setType(type);
        border.setThickness(thickness);
        border.getColor().setValue(BLACK);
    }

    private static BorderType resolveSeparatorBorder(DocumentSeparatorStyle style) {
        DocumentSeparatorStyle resolvedStyle = style == null ? DocumentSeparatorStyle.SOLID : style;
        return switch (resolvedStyle) {
            case SOLID -> BorderType.Solid;
            case DOTTED, SQUARE_DOTTED -> BorderType.Dot;
            case SHORT_DASHED, DASHED -> BorderType.Dash;
            case LONG_DASHED -> BorderType.LongDash;
            case DASH_DOT -> BorderType.DashDot;
            case DASH_DOT_DOT -> BorderType.DashDotDot;
        };
    }

    private static void configureMetaTableHeader(ControlTable metaTable) {
        CtrlHeaderGso header = metaTable.getHeader();
        header.setxOffset(0);
        header.setyOffset(0);
        header.setWidth(CONTENT_WIDTH_HWP_UNIT);
        header.setHeight(FIRST_PAGE_META_HEIGHT_HWP_UNIT);
        header.setzOrder(0);
        header.setOutterMarginLeft(0);
        header.setOutterMarginRight(0);
        header.setOutterMarginTop(0);
        header.setOutterMarginBottom(0);
        header.setPreventPageDivide(true);

        GsoHeaderProperty property = header.getProperty();
        property.setLikeWord(true);
        property.setApplyLineSpace(false);
        property.setHorzRelTo(HorzRelTo.Para);
        property.setVertRelTo(VertRelTo.Para);
        property.setHorzRelativeArrange(RelativeArrange.TopOrLeft);
        property.setVertRelativeArrange(RelativeArrange.TopOrLeft);
        property.setWidthCriterion(WidthCriterion.Absolute);
        property.setHeightCriterion(HeightCriterion.Absolute);
        property.setTextFlowMethod(TextFlowMethod.TakePlace);
        property.setTextHorzArrange(TextHorzArrange.BothSides);
        property.setObjectNumberSort(ObjectNumberSort.Figure);
        property.setAllowOverlap(false);
        property.setProtectSize(false);
    }

    private static void configureMetaTableGrid(ControlTable metaTable) {
        metaTable.getTable().setColumnCount(2);
        metaTable.getTable().setCellSpacing(0);
        metaTable.getTable().setLeftInnerMargin(0);
        metaTable.getTable().setRightInnerMargin(0);
        metaTable.getTable().setTopInnerMargin(0);
        metaTable.getTable().setBottomInnerMargin(0);
        metaTable.getTable().setBorderFillId(NO_BORDER_FILL_ID);
    }

    private static void configureSeparatorTableHeader(ControlTable separatorTable) {
        CtrlHeaderGso header = separatorTable.getHeader();
        header.setxOffset(0);
        header.setyOffset(0);
        header.setWidth(CONTENT_WIDTH_HWP_UNIT);
        header.setHeight(FIRST_PAGE_SEPARATOR_HEIGHT_HWP_UNIT);
        header.setzOrder(0);
        header.setOutterMarginLeft(0);
        header.setOutterMarginRight(0);
        header.setOutterMarginTop(0);
        header.setOutterMarginBottom(0);
        header.setPreventPageDivide(true);

        GsoHeaderProperty property = header.getProperty();
        property.setLikeWord(true);
        property.setApplyLineSpace(false);
        property.setHorzRelTo(HorzRelTo.Para);
        property.setVertRelTo(VertRelTo.Para);
        property.setHorzRelativeArrange(RelativeArrange.TopOrLeft);
        property.setVertRelativeArrange(RelativeArrange.TopOrLeft);
        property.setWidthCriterion(WidthCriterion.Absolute);
        property.setHeightCriterion(HeightCriterion.Absolute);
        property.setTextFlowMethod(TextFlowMethod.TakePlace);
        property.setTextHorzArrange(TextHorzArrange.BothSides);
        property.setObjectNumberSort(ObjectNumberSort.Figure);
        property.setAllowOverlap(false);
        property.setProtectSize(false);
    }

    private static void configureSeparatorTableGrid(ControlTable separatorTable, int separatorBorderFillId) {
        separatorTable.getTable().setColumnCount(1);
        separatorTable.getTable().setCellSpacing(0);
        separatorTable.getTable().setLeftInnerMargin(0);
        separatorTable.getTable().setRightInnerMargin(0);
        separatorTable.getTable().setTopInnerMargin(0);
        separatorTable.getTable().setBottomInnerMargin(0);
        separatorTable.getTable().setBorderFillId(separatorBorderFillId);
    }

    private static void configureTableCell(
            Cell cell,
            int colIndex,
            int rowIndex,
            int colSpan,
            int width,
            int height,
            int borderFillId
    ) {
        cell.getListHeader().setColIndex(colIndex);
        cell.getListHeader().setRowIndex(rowIndex);
        cell.getListHeader().setColSpan(colSpan);
        cell.getListHeader().setRowSpan(1);
        cell.getListHeader().setWidth(width);
        cell.getListHeader().setHeight(height);
        cell.getListHeader().setLeftMargin(0);
        cell.getListHeader().setRightMargin(0);
        cell.getListHeader().setTopMargin(0);
        cell.getListHeader().setBottomMargin(0);
        cell.getListHeader().setBorderFillId(borderFillId);
        cell.getListHeader().setTextWidth(width);
    }

    private static void appendCellParagraph(
            Cell cell,
            String text,
            int paraShapeId,
            int charShapeId
    ) throws Exception {
        Paragraph paragraph = cell.getParagraphList().addNewParagraph();
        paragraph.getHeader().setParaShapeId(paraShapeId);
        paragraph.getHeader().setStyleId((short) 0);
        paragraph.createText();
        paragraph.getText().addString(Objects.toString(text, ""));
        paragraph.createCharShape();
        paragraph.getCharShape().addParaCharShape(0, charShapeId);
    }

    private static HwpLogoImage prepareLogoImageForHwp(byte[] logoBytes, String logoMimeType) throws IOException {
        if (!isHwpSupportedRasterLogo(logoMimeType)) {
            log.warn("Unsupported logo MIME type for HWP renderer. logoMimeType={}", logoMimeType);
            return null;
        }

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(logoBytes));
        if (image == null) {
            log.warn("Logo bytes could not be decoded for HWP renderer. logoMimeType={}", logoMimeType);
            return null;
        }

        BufferedImage jpegCompatibleImage = toJpegCompatibleImage(image);
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            boolean written = ImageIO.write(jpegCompatibleImage, HWP_LOGO_IMAGE_EXTENSION, outputStream);
            if (!written) {
                log.warn("Logo image could not be encoded as JPG for HWP renderer. logoMimeType={}", logoMimeType);
                return null;
            }
            return new HwpLogoImage(outputStream.toByteArray(), resolveLogoSize(image));
        }
    }

    private static HwpLogoSize resolveLogoSize(BufferedImage image) {
        double maxWidthMm = LAYOUT_CONTRACT.logo().widthMm();
        double maxHeightMm = LAYOUT_CONTRACT.logo().heightMm();
        double sourceRatio = image.getWidth() / (double) image.getHeight();
        double boxRatio = maxWidthMm / maxHeightMm;

        double widthMm;
        double heightMm;
        if (sourceRatio > boxRatio) {
            widthMm = maxWidthMm;
            heightMm = maxWidthMm / sourceRatio;
        } else {
            heightMm = maxHeightMm;
            widthMm = maxHeightMm * sourceRatio;
        }

        return new HwpLogoSize(
                widthMm,
                heightMm,
                toHorizontalHwpUnit(widthMm),
                toVerticalHwpUnit(heightMm)
        );
    }

    private static BufferedImage toJpegCompatibleImage(BufferedImage image) {
        BufferedImage jpegCompatibleImage = new BufferedImage(
                image.getWidth(),
                image.getHeight(),
                BufferedImage.TYPE_INT_RGB
        );
        Graphics2D graphics = jpegCompatibleImage.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
        graphics.drawImage(image, 0, 0, null);
        graphics.dispose();
        return jpegCompatibleImage;
    }

    private static boolean isHwpSupportedRasterLogo(String logoMimeType) {
        if (logoMimeType == null) {
            return false;
        }
        String normalized = logoMimeType.toLowerCase(Locale.ROOT);
        return normalized.contains("image/png")
                || normalized.contains("image/jpeg")
                || normalized.contains("image/jpg")
                || normalized.contains("image/gif")
                || normalized.contains("image/bmp");
    }

    private static int embedLogoBinary(HWPFile hwpFile, byte[] logoBytes) {
        int binItemId = hwpFile.getDocInfo().getBinDataList().size() + 1;

        BinData binData = hwpFile.getDocInfo().addNewBinData();
        binData.getProperty().setType(BinDataType.Embedding);
        binData.getProperty().setCompress(BinDataCompress.NoCompress);
        binData.getProperty().setState(BinDataState.NotAccess);
        binData.setBinDataID(binItemId);
        binData.setExtensionForEmbedding(HWP_LOGO_IMAGE_EXTENSION);

        String embeddedName = "Bin%04X.%s".formatted(binItemId, HWP_LOGO_IMAGE_EXTENSION);
        hwpFile.getBinData().addNewEmbeddedBinaryData(embeddedName, logoBytes, BinDataCompress.NoCompress);
        return binItemId;
    }

    private static void appendLogoPicture(
            ControlHeader header,
            HwpMarginLogoPlacement logoPlacement,
            HwpLogoSize logoSize,
            int binItemId,
            int paraShapeId,
            int charShapeId
    ) throws Exception {
        Paragraph paragraph = header.getParagraphList().addNewParagraph();
        header.getListHeader().setParaCount(1);
        header.getListHeader().setTextWidth(CONTENT_WIDTH_HWP_UNIT);
        header.getListHeader().setTextHeight(A4_VERTICAL_MARGIN_HWP_UNIT);
        appendLogoPicture(paragraph, logoPlacement, logoSize, binItemId, paraShapeId, charShapeId);
    }

    private static void appendLogoPicture(
            ControlFooter footer,
            HwpMarginLogoPlacement logoPlacement,
            HwpLogoSize logoSize,
            int binItemId,
            int paraShapeId,
            int charShapeId
    ) throws Exception {
        Paragraph paragraph = footer.getParagraphList().addNewParagraph();
        footer.getListHeader().setParaCount(1);
        footer.getListHeader().setTextWidth(CONTENT_WIDTH_HWP_UNIT);
        footer.getListHeader().setTextHeight(A4_BOTTOM_MARGIN_HWP_UNIT);
        appendLogoPicture(paragraph, logoPlacement, logoSize, binItemId, paraShapeId, charShapeId);
    }

    private static void appendLogoPicture(
            Paragraph paragraph,
            HwpMarginLogoPlacement logoPlacement,
            HwpLogoSize logoSize,
            int binItemId,
            int paraShapeId,
            int charShapeId
    ) throws Exception {
        paragraph.getHeader().setParaShapeId(paraShapeId);
        paragraph.getHeader().setStyleId((short) 0);
        paragraph.createText();
        paragraph.getText().addExtendCharForGSO();
        paragraph.createCharShape();
        paragraph.getCharShape().addParaCharShape(0, charShapeId);

        CtrlHeaderGso pictureHeader = createLogoPictureHeader(logoPlacement, logoSize);
        ControlPicture picture = (ControlPicture) paragraph.addNewGsoControl(GsoControlType.Picture, pictureHeader);
        configureLogoShapeComponent(picture.getShapeComponent(), logoSize);
        configureLogoPictureComponent(picture.getShapeComponentPicture(), logoSize, binItemId);
    }

    private static void ensureParagraphText(Paragraph paragraph) {
        if (paragraph.getText() == null) {
            paragraph.createText();
        }
    }

    private static void configureLogoShapeComponent(ShapeComponent shapeComponent, HwpLogoSize logoSize) {
        shapeComponent.setOffsetX(0);
        shapeComponent.setOffsetY(0);
        shapeComponent.setGroupingCount(0);
        shapeComponent.setLocalFileVersion(1);
        shapeComponent.setWidthAtCreate(logoSize.widthHwpUnit());
        shapeComponent.setHeightAtCreate(logoSize.heightHwpUnit());
        shapeComponent.setWidthAtCurrent(logoSize.widthHwpUnit());
        shapeComponent.setHeightAtCurrent(logoSize.heightHwpUnit());
        shapeComponent.setRotateAngle(0);
        shapeComponent.setRotateXCenter(logoSize.widthHwpUnit() / 2);
        shapeComponent.setRotateYCenter(logoSize.heightHwpUnit() / 2);
        shapeComponent.getProperty().setRotateWithImage(true);
        shapeComponent.setMatrixsNormal();

        if (shapeComponent instanceof ShapeComponentNormal normalShapeComponent) {
            configureNoBorderLine(normalShapeComponent);
            configureEmptyFill(normalShapeComponent);
            configureNoShadow(normalShapeComponent);
        }
    }

    private static void configureNoBorderLine(ShapeComponentNormal shapeComponent) {
        shapeComponent.createLineInfo();
        LineInfo lineInfo = shapeComponent.getLineInfo();
        configureNoBorderLineProperty(lineInfo.getProperty());
        lineInfo.setOutlineStyle(OutlineStyle.Normal);
        lineInfo.setThickness(0);
        lineInfo.getColor().setValue(0);
    }

    private static void configureEmptyFill(ShapeComponentNormal shapeComponent) {
        shapeComponent.createFillInfo();
        shapeComponent.getFillInfo().getType().setValue(0);
    }

    private static void configureNoBorderLineProperty(LineInfoProperty lineInfoProperty) {
        lineInfoProperty.setLineEndShape(LineEndShape.Flat);
        lineInfoProperty.setStartArrowShape(LineArrowShape.None);
        lineInfoProperty.setStartArrowSize(LineArrowSize.MiddleMiddle);
        lineInfoProperty.setEndArrowShape(LineArrowShape.None);
        lineInfoProperty.setEndArrowSize(LineArrowSize.MiddleMiddle);
        lineInfoProperty.setLineType(LineType.None);
        lineInfoProperty.setFillStartArrow(true);
        lineInfoProperty.setFillEndArrow(true);
    }

    private static void configureNoShadow(ShapeComponentNormal shapeComponent) {
        shapeComponent.createShadowInfo();
        ShadowInfo shadowInfo = shapeComponent.getShadowInfo();
        shadowInfo.setType(ShadowType.None);
        shadowInfo.getColor().setValue(0xC4C4C4);
        shadowInfo.setOffsetX(0);
        shadowInfo.setOffsetY(0);
        shadowInfo.setTransparent((short) 0);
    }

    private static void configureLogoPictureComponent(
            ShapeComponentPicture shapeComponentPicture,
            HwpLogoSize logoSize,
            int binItemId
    ) {
        configureNoBorderLineProperty(shapeComponentPicture.getBorderProperty());
        shapeComponentPicture.getBorderColor().setValue(0);
        shapeComponentPicture.setImageWidth(logoSize.widthHwpUnit());
        shapeComponentPicture.setImageHeight(logoSize.heightHwpUnit());
        shapeComponentPicture.setBorderThickness(0);
        shapeComponentPicture.setBorderTransparency((short) 100);
        shapeComponentPicture.getPictureInfo().setBrightness((byte) 0);
        shapeComponentPicture.getPictureInfo().setContrast((byte) 0);
        shapeComponentPicture.getPictureInfo().setEffect(PictureEffect.RealPicture);
        shapeComponentPicture.getPictureInfo().setBinItemID(binItemId);
        shapeComponentPicture.setLeftAfterCutting(0);
        shapeComponentPicture.setTopAfterCutting(0);
        shapeComponentPicture.setRightAfterCutting(0);
        shapeComponentPicture.setBottomAfterCutting(0);
        setPosition(shapeComponentPicture.getLeftTop(), 0, 0);
        setPosition(shapeComponentPicture.getRightTop(), logoSize.widthHwpUnit(), 0);
        setPosition(shapeComponentPicture.getLeftBottom(), 0, logoSize.heightHwpUnit());
        setPosition(shapeComponentPicture.getRightBottom(), logoSize.widthHwpUnit(), logoSize.heightHwpUnit());
    }

    private static CtrlHeaderGso createLogoPictureHeader(HwpMarginLogoPlacement logoPlacement, HwpLogoSize logoSize) {
        CtrlHeaderGso header = new CtrlHeaderGso();
        header.setxOffset(toHorizontalHwpUnit(logoPlacement.xMm()));
        header.setyOffset(toVerticalHwpUnit(logoPlacement.yMm()));
        header.setWidth(logoSize.widthHwpUnit());
        header.setHeight(logoSize.heightHwpUnit());
        header.setzOrder(0);
        header.setOutterMarginLeft(0);
        header.setOutterMarginRight(0);
        header.setOutterMarginTop(0);
        header.setOutterMarginBottom(0);
        header.setPreventPageDivide(false);

        GsoHeaderProperty property = header.getProperty();
        property.setLikeWord(false);
        property.setApplyLineSpace(false);
        property.setHorzRelTo(HorzRelTo.Para);
        property.setVertRelTo(VertRelTo.Para);
        property.setHorzRelativeArrange(RelativeArrange.TopOrLeft);
        property.setVertRelativeArrange(RelativeArrange.TopOrLeft);
        property.setWidthCriterion(WidthCriterion.Absolute);
        property.setHeightCriterion(HeightCriterion.Absolute);
        property.setTextFlowMethod(TextFlowMethod.InFrontOfText);
        property.setTextHorzArrange(TextHorzArrange.BothSides);
        property.setObjectNumberSort(ObjectNumberSort.Figure);
        property.setAllowOverlap(true);
        property.setProtectSize(false);
        return header;
    }

    private static void setPosition(
            kr.dogfoot.hwplib.object.bodytext.control.gso.shapecomponenteach.polygon.PositionXY position,
            long x,
            long y
    ) {
        position.setX(x);
        position.setY(y);
    }

    private static int toHorizontalHwpUnit(int millimeter) {
        return toHorizontalHwpUnit((double) millimeter);
    }

    private static int toVerticalHwpUnit(int millimeter) {
        return toVerticalHwpUnit((double) millimeter);
    }

    private static int toHorizontalHwpUnit(double millimeter) {
        return (int) Math.round(millimeter * 59528.0d / 210.0d);
    }

    private static int toVerticalHwpUnit(double millimeter) {
        return (int) Math.round(millimeter * 84188.0d / 297.0d);
    }

    private record HwpLogoImage(byte[] bytes, HwpLogoSize size) {
    }

    private record HwpLogoSize(double widthMm, double heightMm, int widthHwpUnit, int heightHwpUnit) {
    }

    private static int addCharShape(DocInfo docInfo, int faceNameId, int baseSize, boolean bold, long color) {
        CharShape charShape = docInfo.addNewCharShape();
        charShape.getFaceNameIds().setForAll(faceNameId);
        charShape.getRatios().setForAll((short) 100);
        charShape.getCharSpaces().setForAll((byte) 0);
        charShape.getRelativeSizes().setForAll((short) 100);
        charShape.getCharOffsets().setForAll((byte) 0);
        charShape.setBaseSize(baseSize);
        charShape.getProperty().setValue(0);
        charShape.getProperty().setBold(bold);
        charShape.setShadowGap1((byte) 10);
        charShape.setShadowGap2((byte) 10);
        charShape.getCharColor().setValue(color);
        charShape.getUnderLineColor().setValue(BLACK);
        charShape.getShadeColor().setValue(-1);
        charShape.getShadowColor().setValue(11711154);
        charShape.setBorderFillId(NO_BORDER_FILL_ID);
        charShape.getStrikeLineColor().setValue(BLACK);
        return docInfo.getCharShapeList().size() - 1;
    }

    private static int addParaShape(
            DocInfo docInfo,
            Alignment alignment,
            int leftMargin,
            int indent,
            int topSpace,
            int bottomSpace,
            int lineSpace
    ) {
        ParaShape paraShape = docInfo.addNewParaShape();
        paraShape.getProperty1().setValue(0);
        paraShape.getProperty1().setLineSpaceSort(LineSpaceSort.RatioForLetter);
        paraShape.getProperty1().setAlignment(alignment);
        paraShape.setLeftMargin(leftMargin);
        paraShape.setRightMargin(0);
        paraShape.setIndent(indent);
        paraShape.setTopParaSpace(topSpace);
        paraShape.setBottomParaSpace(bottomSpace);
        paraShape.setLineSpace(lineSpace);
        paraShape.setTabDefId(0);
        paraShape.setParaHeadId(0);
        paraShape.setBorderFillId(NO_BORDER_FILL_ID);
        paraShape.setLeftBorderSpace((short) 0);
        paraShape.setRightBorderSpace((short) 0);
        paraShape.setTopBorderSpace((short) 0);
        paraShape.setBottomBorderSpace((short) 0);
        paraShape.getProperty2().setValue(0);
        paraShape.getProperty2().setAutoAdjustGapHangulEnglish(true);
        paraShape.getProperty2().setAutoAdjustGapHangulNumber(true);
        paraShape.getProperty3().setValue(0);
        paraShape.getProperty3().setLineSpaceSort(LineSpaceSort.RatioForLetter);
        paraShape.setLineSpace2(lineSpace);
        paraShape.setParaLevel(paraShape.getProperty1().getParaLevel());
        return docInfo.getParaShapeList().size() - 1;
    }

    private static void appendSectionHeading(
            Section section,
            String label,
            int paraShapeId,
            int titleCharShapeId
    ) throws Exception {
        Paragraph paragraph = section.addNewParagraph();
        paragraph.getHeader().setParaShapeId(paraShapeId);
        paragraph.getHeader().setStyleId((short) 0);
        paragraph.createText();
        paragraph.getText().addString(Objects.toString(label, ""));
        paragraph.createCharShape();
        paragraph.getCharShape().addParaCharShape(0, titleCharShapeId);
    }

    private static void appendBlankParagraph(Section section, int paraShapeId, int charShapeId) throws Exception {
        Paragraph paragraph = section.addNewParagraph();
        paragraph.getHeader().setParaShapeId(paraShapeId);
        paragraph.getHeader().setStyleId((short) 0);
        paragraph.createText();
        paragraph.getText().addString(" ");
        paragraph.createCharShape();
        paragraph.getCharShape().addParaCharShape(0, charShapeId);
    }

    private static void appendParagraph(Section section, String text, int paraShapeId, int charShapeId) throws Exception {
        Paragraph paragraph = section.addNewParagraph();
        paragraph.getHeader().setParaShapeId(paraShapeId);
        paragraph.getHeader().setStyleId((short) 0);
        paragraph.createText();
        paragraph.getText().addString(Objects.toString(text, ""));
        paragraph.createCharShape();
        paragraph.getCharShape().addParaCharShape(0, charShapeId);
    }
}
