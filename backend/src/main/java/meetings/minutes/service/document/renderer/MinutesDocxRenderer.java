package meetings.minutes.service.document.renderer;

import lombok.extern.slf4j.Slf4j;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.service.document.layout.contract.LayoutContract;
import meetings.minutes.service.document.layout.contract.LayoutContractLoader;
import meetings.minutes.service.document.model.DocumentFlowSection;
import meetings.minutes.service.document.model.DocumentSectionPlan;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.minutes.service.document.renderer.model.RenderedDocument;
import org.apache.poi.util.Units;
import org.apache.poi.xwpf.model.XWPFHeaderFooterPolicy;
import org.apache.poi.xwpf.usermodel.Borders;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFFooter;
import org.apache.poi.xwpf.usermodel.XWPFHeader;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageSz;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSectPr;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Flow section plan을 DOCX 문서로 렌더링하는 컴포넌트다.
 *
 * <p>호출자/맥락: {@code MinutesDocumentServiceImpl.renderByFormat}의 DOCX 분기에서 호출한다.
 *
 * <p>책임:
 * <ul>
 *   <li>섹션 계획을 Apache POI 문단 구조로 변환한다.</li>
 *   <li>첫 페이지 프리페이스와 마지막 페이지 푸터 규칙을 반영한다.</li>
 *   <li>로고 위치 규칙(top/bottom + left/center/right)을 문서 문단 정렬로 적용한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: snapshot/sectionPlan -> XWPFDocument 구성 -> 바이트 배열 직렬화 -> RenderedDocument
 *
 * <p>부작용: 없음 (메모리 내 문서 생성)
 *
 * <p>아주 친절한 설명: PDF와 달리 DOCX는 워드 문단 단위로 내용을 쌓아야 한다.
 * 이 클래스는 페이지 경계가 아니라 워드 엔진의 자동 흐름을 기준으로 문서를 만든다.
 */
@Component
@Slf4j
public class MinutesDocxRenderer {

    private static final LayoutContract LAYOUT_CONTRACT = LayoutContractLoader.loadDefault();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy년 M월 d일");
    private static final DateTimeFormatter SCHEDULE_DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy년 M월 d일 HH:mm");
    private static final double POINTS_PER_MM = 72.0d / 25.4d;
    private static final int DOCX_TITLE_FONT_SIZE = 14;
    private static final int DOCX_META_FONT_SIZE = 10;
    private static final int DOCX_BODY_FONT_SIZE = 10;
    private static final int DOCX_COMPACT_PARAGRAPH_SPACING = 0;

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
     * 회의록 스냅샷/섹션 계획을 DOCX 바이트로 렌더링한다.
     *
     * <p>호출자/맥락: 문서 생성 서비스가 DOCX 포맷 요청을 처리할 때 사용한다.
     *
     * <p>데이터 흐름: 섹션 계획 루프 -> 로고/프리페이스/섹션/푸터 구성 -> 바이트 반환
     *
     * <p>부작용: 없음
     *
     * <p>반환값: DOCX 파일명, MIME 타입, 바이트를 포함한 렌더 결과
     *
     * <p>아주 친절한 설명: top 로고는 각 페이지 시작부에, bottom 로고는 각 페이지 끝부분에 그린다.
     * 이미지 포맷 해석 실패 같은 로고 예외는 문서 전체 실패로 만들지 않고 경고 로그만 남긴다.
     *
     * @param snapshot 렌더링에 필요한 회의록 스냅샷
     * @param sectionPlan 자동 흐름 문서 섹션 계획
     * @param logoBytes 로고 이미지 바이트 (null 허용)
     * @param logoMimeType 로고 MIME 타입 (null 허용)
     * @return DOCX 렌더 결과
     * @throws IllegalStateException 문서 직렬화 또는 핵심 렌더 과정이 실패할 때
     */
    public RenderedDocument render(
            MinutesViewSnapshot snapshot,
            DocumentSectionPlan sectionPlan,
            byte[] logoBytes,
            String logoMimeType
    ) {
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            CTSectPr sectionProperties = ensureSectionProperties(document);
            configurePageLayout(sectionProperties);
            configurePageLogosInHeaderFooter(document, logoBytes, logoMimeType, snapshot.getLogoPosition());
            appendFirstPageHeader(document, snapshot);

            String lastHeadingIdentity = null;
            boolean hasRenderedSectionHeading = false;
            List<DocumentFlowSection> sections = sectionPlan == null || sectionPlan.getSections() == null
                    ? List.of()
                    : sectionPlan.getSections();
            for (DocumentFlowSection section : sections) {
                String headingIdentity = "custom".equals(section.getSectionKey())
                        ? "custom:" + safe(section.getHeadingKey())
                        : "base:" + safe(section.getSectionKey());
                boolean showSectionHeading = !headingIdentity.equals(lastHeadingIdentity);
                appendFlowSection(document, section, showSectionHeading, hasRenderedSectionHeading);
                if (showSectionHeading) {
                    hasRenderedSectionHeading = true;
                }
                lastHeadingIdentity = headingIdentity;
            }
            appendFooter(document);

            document.write(outputStream);
            return RenderedDocument.builder()
                    .content(outputStream.toByteArray())
                    .fileName("minutes-session-%d.docx".formatted(snapshot.getSessionId()))
                    .mimeType(MinutesDocumentFormat.DOCX.getMimeType())
                    .build();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to render DOCX document", e);
        }
    }

    private void appendFlowSection(
            XWPFDocument document,
            DocumentFlowSection section,
            boolean showSectionHeading,
            boolean hasRenderedSectionHeading
    ) {
        String label = "custom".equals(section.getSectionKey())
                ? section.getHeadingKey()
                : SECTION_LABELS.getOrDefault(section.getSectionKey(), section.getHeadingKey());

        if (showSectionHeading) {
            if (hasRenderedSectionHeading) {
                appendBlankLine(document);
            }
            XWPFParagraph title = document.createParagraph();
            applyCompactParagraphSpacing(title);
            XWPFRun titleRun = title.createRun();
            applyRunStyle(titleRun, DOCX_BODY_FONT_SIZE, true);
            titleRun.setText(label);
        }

        if ("decisions".equals(section.getSectionKey())) {
            for (String decision : safeList(section.getDecisions())) {
                appendText(document, "• " + decision);
            }
            return;
        }
        if ("schedules".equals(section.getSectionKey())) {
            for (MinutesViewSnapshot.ScheduleSnapshot schedule : safeSchedules(section.getSchedules())) {
                appendText(document, "• " + safe(schedule.getName()));
                if (schedule.getDueAt() != null) {
                    appendText(document, "기한: " + schedule.getDueAt().format(SCHEDULE_DATE_TIME_FORMATTER));
                }
                if (!safe(schedule.getAssignee()).isBlank()) {
                    appendText(document, "담당: " + schedule.getAssignee());
                }
            }
            return;
        }
        appendText(document, safe(section.getText()));
    }

    private void appendFirstPageHeader(XWPFDocument document, MinutesViewSnapshot snapshot) {
        String centerText = safe(snapshot.getCompanyHeaderCenterText());
        if (!centerText.isBlank()) {
            XWPFParagraph subtitle = document.createParagraph();
            subtitle.setAlignment(ParagraphAlignment.CENTER);
            applyCompactParagraphSpacing(subtitle);
            XWPFRun subtitleRun = subtitle.createRun();
            applyRunStyle(subtitleRun, DOCX_BODY_FONT_SIZE, false);
            subtitleRun.setText(centerText);
        }

        List<String> metadataLines = metadataLines(snapshot);
        if (!metadataLines.isEmpty()) {
            XWPFParagraph meta = document.createParagraph();
            meta.setAlignment(ParagraphAlignment.RIGHT);
            applyCompactParagraphSpacing(meta);
            XWPFRun metaRun = meta.createRun();
            applyRunStyle(metaRun, DOCX_META_FONT_SIZE, false);
            metaRun.setText(metadataLines.get(0));
            for (int index = 1; index < metadataLines.size(); index++) {
                metaRun.addBreak();
                metaRun.setText(metadataLines.get(index));
            }
        }

        XWPFParagraph title = document.createParagraph();
        title.setAlignment(ParagraphAlignment.CENTER);
        applyCompactParagraphSpacing(title);
        XWPFRun titleRun = title.createRun();
        applyRunStyle(titleRun, DOCX_TITLE_FONT_SIZE, true);
        titleRun.setText(safe(snapshot.getTitle()));

        XWPFParagraph separator = document.createParagraph();
        separator.setAlignment(ParagraphAlignment.LEFT);
        separator.setBorderBottom(resolveSeparatorBorder(snapshot.getDocumentSeparatorStyle()));
        applyCompactParagraphSpacing(separator);
        XWPFRun separatorRun = separator.createRun();
        applyRunStyle(separatorRun, DOCX_BODY_FONT_SIZE, false);
        separatorRun.setText(" ");
    }

    private List<String> metadataLines(MinutesViewSnapshot snapshot) {
        List<String> metadataLines = new ArrayList<>();
        if (snapshot.getMeetingAt() != null) {
            metadataLines.add("회의 일시: " + snapshot.getMeetingAt().format(DATE_FORMATTER));
        }
        String departmentName = safe(snapshot.getDepartmentName());
        if (!departmentName.isBlank()) {
            metadataLines.add("부서: " + departmentName);
        }
        String author = safe(snapshot.getAuthor());
        if (!author.isBlank()) {
            metadataLines.add("작성자: " + author);
        }
        return metadataLines;
    }

    private Borders resolveSeparatorBorder(DocumentSeparatorStyle style) {
        DocumentSeparatorStyle resolvedStyle = style == null ? DocumentSeparatorStyle.SOLID : style;
        return switch (resolvedStyle) {
            case SOLID -> Borders.SINGLE;
            case DOTTED, SQUARE_DOTTED -> Borders.DOTTED;
            case SHORT_DASHED -> Borders.DASH_SMALL_GAP;
            case DASHED -> Borders.DASHED;
            case LONG_DASHED -> Borders.THICK;
            case DASH_DOT -> Borders.DOT_DASH;
            case DASH_DOT_DOT -> Borders.DOT_DOT_DASH;
        };
    }

    private void appendText(XWPFDocument document, String text) {
        XWPFParagraph p = document.createParagraph();
        applyCompactParagraphSpacing(p);
        XWPFRun run = p.createRun();
        applyRunStyle(run, DOCX_BODY_FONT_SIZE, false);
        run.setText(safe(text));
    }

    private CTSectPr ensureSectionProperties(XWPFDocument document) {
        return document.getDocument().getBody().isSetSectPr()
                ? document.getDocument().getBody().getSectPr()
                : document.getDocument().getBody().addNewSectPr();
    }

    private void configurePageLayout(CTSectPr sectionProperties) {
        CTPageSz pageSize = sectionProperties.isSetPgSz()
                ? sectionProperties.getPgSz()
                : sectionProperties.addNewPgSz();
        pageSize.setW(BigInteger.valueOf(mmToTwips(LAYOUT_CONTRACT.page().widthMm())));
        pageSize.setH(BigInteger.valueOf(mmToTwips(LAYOUT_CONTRACT.page().heightMm())));

        CTPageMar pageMargin = sectionProperties.isSetPgMar()
                ? sectionProperties.getPgMar()
                : sectionProperties.addNewPgMar();
        pageMargin.setLeft(BigInteger.valueOf(mmToTwips(LAYOUT_CONTRACT.page().margin().leftMm())));
        pageMargin.setRight(BigInteger.valueOf(mmToTwips(LAYOUT_CONTRACT.page().margin().rightMm())));
        pageMargin.setTop(BigInteger.valueOf(mmToTwips(LAYOUT_CONTRACT.page().margin().topMm())));
        pageMargin.setBottom(BigInteger.valueOf(mmToTwips(LAYOUT_CONTRACT.page().margin().bottomMm())));
    }

    private long mmToTwips(double mm) {
        return Math.round(mm * 1440.0d / 25.4d);
    }

    private void appendBlankLine(XWPFDocument document) {
        document.createParagraph();
    }

    private void applyRunStyle(XWPFRun run, int fontSize, boolean bold) {
        run.setFontSize(fontSize);
        run.setBold(bold);
    }

    private void applyCompactParagraphSpacing(XWPFParagraph paragraph) {
        paragraph.setSpacingBefore(DOCX_COMPACT_PARAGRAPH_SPACING);
        paragraph.setSpacingAfter(DOCX_COMPACT_PARAGRAPH_SPACING);
    }

    private void appendFooter(XWPFDocument document) {
        // no-op: footer auto-generated phrase is intentionally removed.
    }

    /**
     * 로고를 header/footer 레이어에 삽입해 모든 페이지에 반복 노출한다.
     *
     * <p>호출자/맥락: render 시작 시 1회 호출되어 문서 기본 헤더/푸터를 설정한다.
     *
     * <p>부작용: 전달받은 XWPFDocument의 기본 header/footer에 문단/이미지가 추가된다.
     *
     * <p>반환값: 반환값 없음
     *
     * <p>아주 친절한 설명: body 문단에 로고를 넣으면 본문 흐름과 섞일 수 있으므로,
     * DOCX의 header/footer 레이어를 사용해 본문과 분리한다.
     *
     * @param document 출력 대상 DOCX 문서 객체
     * @param logoBytes 로고 바이트 (null/empty 허용)
     * @param logoMimeType 로고 MIME 타입
     * @param logoPositionRaw 로고 위치 원본 문자열
     */
    private void configurePageLogosInHeaderFooter(
            XWPFDocument document,
            byte[] logoBytes,
            String logoMimeType,
            String logoPositionRaw
    ) {
        if (logoBytes == null || logoBytes.length == 0) {
            return;
        }
        String normalizedPosition = normalizeLogoPosition(logoPositionRaw);
        ParagraphAlignment logoAlignment = resolveLogoAlignment(normalizedPosition);

        try {
            CTSectPr sectionProperties = document.getDocument().getBody().isSetSectPr()
                    ? document.getDocument().getBody().getSectPr()
                    : document.getDocument().getBody().addNewSectPr();

            XWPFHeaderFooterPolicy headerFooterPolicy = new XWPFHeaderFooterPolicy(document, sectionProperties);
            if (normalizedPosition.startsWith("bottom")) {
                XWPFFooter footer = headerFooterPolicy.createFooter(XWPFHeaderFooterPolicy.DEFAULT);
                appendLogo(footer.createParagraph(), logoBytes, logoMimeType, logoAlignment);
                return;
            }

            XWPFHeader header = headerFooterPolicy.createHeader(XWPFHeaderFooterPolicy.DEFAULT);
            appendLogo(header.createParagraph(), logoBytes, logoMimeType, logoAlignment);
        } catch (Exception e) {
            log.warn("Failed to configure logo in DOCX header/footer", e);
        }
    }

    private void appendLogo(XWPFParagraph paragraph, byte[] logoBytes, String logoMimeType, ParagraphAlignment alignment) {
        paragraph.setAlignment(alignment);
        XWPFRun run = paragraph.createRun();
        try {
            DocxLogoSize logoSize = resolveLogoSize(logoBytes);
            if (logoSize == null) {
                return;
            }
            run.addPicture(
                    new ByteArrayInputStream(logoBytes),
                    resolvePictureType(logoMimeType),
                    "logo",
                    logoSize.widthEmu(),
                    logoSize.heightEmu()
            );
        } catch (Exception e) {
            log.warn("Failed to append logo in DOCX renderer", e);
        }
    }

    private DocxLogoSize resolveLogoSize(byte[] logoBytes) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(logoBytes));
        if (image == null) {
            log.warn("Logo bytes could not be decoded for DOCX renderer");
            return null;
        }

        double maxWidthPoints = mmToPoints(LAYOUT_CONTRACT.logo().widthMm());
        double maxHeightPoints = mmToPoints(LAYOUT_CONTRACT.logo().heightMm());
        double sourceRatio = image.getWidth() / (double) image.getHeight();
        double boxRatio = maxWidthPoints / maxHeightPoints;

        // 상세 화면의 object-contain 렌더링과 동일하게, 35x12mm 박스 안에서 원본 비율을 유지한다.
        // Apache POI는 DOCX 그림 크기를 EMU 단위로 요구하므로 point 기준으로 계산한 뒤 변환한다.
        double widthPoints;
        double heightPoints;
        if (sourceRatio > boxRatio) {
            widthPoints = maxWidthPoints;
            heightPoints = maxWidthPoints / sourceRatio;
        } else {
            heightPoints = maxHeightPoints;
            widthPoints = maxHeightPoints * sourceRatio;
        }

        return new DocxLogoSize(Units.toEMU(widthPoints), Units.toEMU(heightPoints));
    }

    private double mmToPoints(double mm) {
        return mm * POINTS_PER_MM;
    }

    private int resolvePictureType(String mimeType) {
        if (mimeType == null) {
            return XWPFDocument.PICTURE_TYPE_PNG;
        }
        String normalized = mimeType.toLowerCase(Locale.ROOT);
        if (normalized.contains("jpeg") || normalized.contains("jpg")) {
            return XWPFDocument.PICTURE_TYPE_JPEG;
        }
        if (normalized.contains("gif")) {
            return XWPFDocument.PICTURE_TYPE_GIF;
        }
        if (normalized.contains("bmp")) {
            return XWPFDocument.PICTURE_TYPE_BMP;
        }
        return XWPFDocument.PICTURE_TYPE_PNG;
    }

    private ParagraphAlignment resolveLogoAlignment(String logoPositionRaw) {
        String normalized = normalizeLogoPosition(logoPositionRaw);
        if (normalized.endsWith("left")) {
            return ParagraphAlignment.LEFT;
        }
        if (normalized.endsWith("center")) {
            return ParagraphAlignment.CENTER;
        }
        return ParagraphAlignment.RIGHT;
    }

    private String normalizeLogoPosition(String position) {
        if (position == null || position.isBlank()) {
            return "top-left";
        }
        return position.toLowerCase(Locale.ROOT).replace("_", "-");
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private List<String> safeList(List<String> values) {
        return values == null ? List.of() : values;
    }

    private List<MinutesViewSnapshot.ScheduleSnapshot> safeSchedules(
            List<MinutesViewSnapshot.ScheduleSnapshot> schedules
    ) {
        return schedules == null ? List.of() : schedules;
    }

    private record DocxLogoSize(int widthEmu, int heightEmu) {
    }

}
