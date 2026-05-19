package meetings.minutes.service.document.renderer.html;

import meetings.minutes.service.document.layout.PdfLayoutSpec;
import meetings.minutes.service.document.model.DocumentPageModel;
import meetings.minutes.service.document.model.DocumentSectionModel;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import meetings.minutes.service.document.renderer.model.PdfRenderOptions;
import meetings.common.document.DocumentSeparatorStyle;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * PDF 렌더링용 HTML 문자열을 생성하는 템플릿 빌더다.
 */
@Component
public class PdfHtmlTemplateBuilder {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy년 M월 d일");
    private static final DateTimeFormatter SCHEDULE_DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy년 M월 d일 HH:mm");

    private static final Map<String, String> SECTION_LABELS = new HashMap<>();

    static {
        SECTION_LABELS.put("participants", "참석자");
        SECTION_LABELS.put("meetingOverview", "회의 개요");
        SECTION_LABELS.put("summary", "주요 요약");
        SECTION_LABELS.put("meetingContent", "회의 내용");
        SECTION_LABELS.put("remarks", "비고");
        SECTION_LABELS.put("decisions", "결정 사항");
        SECTION_LABELS.put("schedules", "향후 일정");
    }

    public String build(
            MinutesViewSnapshot snapshot,
            List<DocumentPageModel> pages,
            byte[] logoBytes,
            String logoMimeType,
            String logoPositionRaw,
            PdfRenderOptions options) {
        String logoDataUrl = toDataUrl(logoBytes, logoMimeType);
        String normalizedLogoPosition = normalizeLogoPosition(logoPositionRaw);
        boolean hasHeaderText = options != null && !safe(options.getHeaderText()).isBlank();
        boolean hasFooterText = options != null && !safe(options.getFooterText()).isBlank();

        List<DocumentPageModel> pagesToRender = pages;
        if (pagesToRender == null || pagesToRender.isEmpty()) {
            pagesToRender = List.of(DocumentPageModel.builder()
                    .pageIndex(0)
                    .firstPage(true)
                    .lastPage(true)
                    .sections(List.of())
                    .build());
        }

        String styleTemplate = """
                <!DOCTYPE html>
                <html lang="ko">
                <head>
                  <meta charset="UTF-8" />
                  <style>
                    @page { size: A4; margin: 0; }
                    * { box-sizing: border-box; font-family: 'Malgun Gothic', sans-serif; }
                    body { margin: 0; background: #fff; color: #111827; }
                    .pdf-page {
                      position: relative;
                      width: __A4_WIDTH__mm;
                      height: __A4_HEIGHT__mm;
                      page-break-after: always;
                      background: #fff;
                    }
                    .pdf-page.page-last {
                      page-break-after: auto;
                    }
                    .top-margin-zone {
                      position: absolute;
                      top: 0;
                      left: 0;
                      right: 0;
                      height: __TOP_MARGIN__mm;
                      padding: 4mm __SIDE_MARGIN__mm 2mm;
                    }
                    .content-zone {
                      position: absolute;
                      top: __TOP_MARGIN__mm;
                      left: 0;
                      right: 0;
                      height: __CONTENT_HEIGHT__mm;
                      padding: 0 __SIDE_MARGIN__mm;
                    }
                    .bottom-margin-zone {
                      position: absolute;
                      left: 0;
                      right: 0;
                      bottom: 0;
                      height: __BOTTOM_MARGIN__mm;
                      padding: 2mm __SIDE_MARGIN__mm 4mm;
                    }
                    .page-header-text,
                    .page-footer-text {
                      font-size: 10px;
                      color: #6B7280;
                      letter-spacing: 0.06em;
                    }
                    .page-logo-slot {
                      width: 100%;
                    }
                    .page-logo-slot.left {
                      text-align: left;
                    }
                    .page-logo-slot.center {
                      text-align: center;
                    }
                    .page-logo-slot.right {
                      text-align: right;
                    }
                    .page-logo-slot.top {
                      margin-top: __PDF_LOGO_TOP_ADJUSTMENT__mm;
                      margin-bottom: 2mm;
                    }
                    .page-logo-slot.bottom {
                      margin-top: 2mm;
                    }
                    .page-logo {
                      display: inline-block;
                      height: __PDF_LOGO_HEIGHT__mm;
                      width: auto;
                      max-width: __PDF_LOGO_MAX_WIDTH__mm;
                    }
                    .first-page-meta {
                      margin-top: -4mm;
                      margin-bottom: 12mm;
                    }
                    .title-wrap {
                      text-align: center;
                      margin-bottom: 9mm;
                    }
                    .title {
                      font-size: __TITLE_FONT_SIZE__px;
                      font-weight: 900;
                      margin: 0;
                      line-height: 1.2;
                    }
                    .meta-grid {
                      display: table;
                      width: 100%;
                      padding-bottom: 8px;
                    }
                    .document-subtitle {
                      font-size: 18px;
                      line-height: 1.35;
                      font-weight: 600;
                      margin: 4mm 0 5mm;
                      color: #111827;
                    }
                    .document-separator {
                      width: 100%;
                      height: 0;
                      margin-top: 4px;
                      margin-bottom: 10mm;
                      border-top: 2px solid #155E75;
                    }
                    .separator-solid {
                      border-top-style: solid;
                    }
                    .separator-dashed {
                      border-top-style: dashed;
                    }
                    .separator-dotted {
                      border-top-style: dotted;
                    }
                    .separator-square-dotted {
                      border-top-style: dotted;
                    }
                    .separator-short-dashed {
                      border-top-style: dashed;
                    }
                    .separator-long-dashed {
                      border-top-style: dashed;
                    }
                    .separator-dash-dot {
                      border-top-style: dashed;
                    }
                    .separator-dash-dot-dot {
                      border-top-style: dashed;
                    }
                    .meta-left,
                    .meta-right {
                      display: table-cell;
                      vertical-align: bottom;
                    }
                    .meta-right {
                      text-align: right;
                    }
                    .meta-caption {
                      font-size: 10px;
                      color: #9CA3AF;
                      font-weight: 700;
                      text-transform: uppercase;
                    }
                    .meta-date {
                      font-size: __AUTHOR_FONT_SIZE__px;
                      font-weight: 700;
                      color: #111827;
                    }
                    .meta-department {
                      font-size: 11px;
                      color: #3B82F6;
                      font-weight: 700;
                      margin-bottom: 2px;
                    }
                    .meta-author-caption {
                      font-size: 10px;
                      color: #9CA3AF;
                      font-weight: 700;
                      text-transform: uppercase;
                      margin-top: 2px;
                    }
                    .meta-author {
                      font-size: __AUTHOR_FONT_SIZE__px;
                      color: #111827;
                      font-weight: 600;
                    }
                    .section {
                      margin-top: 0;
                    }
                    .section + .section {
                      margin-top: 3mm;
                    }
                    .section-heading {
                      margin-bottom: 1mm;
                    }
                    .decision-section .body-list li {
                      margin-bottom: 0;
                      line-height: 1.65;
                    }
                    .decision-section .body-list li + li {
                      margin-top: 1px;
                    }
                    .section-marker {
                      display: inline-block;
                      width: 6px;
                      height: 16px;
                      border-radius: 2px;
                      background: #3B82F6;
                      margin-right: 8px;
                      vertical-align: middle;
                    }
                    .section-title {
                      display: inline-block;
                      vertical-align: middle;
                      font-size: 16px;
                      font-weight: 700;
                      margin: 0;
                      color: #111827;
                    }
                    .section-body {
                      border-left: 2px solid #EFF6FF;
                      padding-left: 12px;
                      margin-left: 5px;
                    }
                    .body-text {
                      white-space: pre-wrap;
                      line-height: 1.8;
                      font-size: 14px;
                      color: #374151;
                      margin: 0;
                      word-wrap: break-word;
                    }
                    .body-list {
                      margin: 0;
                      padding-left: 14px;
                    }
                    .body-list li {
                      margin-bottom: 4px;
                      word-wrap: break-word;
                    }
                    .schedule-list {
                      margin: 0;
                    }
                    .schedule-card {
                      border: 1px solid #E5E7EB;
                      border-radius: 12px;
                      padding: 12px 14px;
                      background: #FFFFFF;
                    }
                    .schedule-card + .schedule-card {
                      margin-top: 8px;
                    }
                    .schedule-title {
                      font-size: 14px;
                      font-weight: 700;
                      color: #111827;
                      line-height: 1.5;
                      margin-bottom: 6px;
                    }
                    .schedule-meta {
                      margin-top: 3px;
                    }
                    .meta-chip {
                      display: inline-block;
                      background: #F9FAFB;
                      border: 1px solid #F3F4F6;
                      border-radius: 6px;
                      padding: 3px 8px;
                      margin-right: 6px;
                      margin-top: 4px;
                    }
                    .meta-label {
                      font-size: 10px;
                      font-weight: 700;
                      color: #9CA3AF;
                      text-transform: uppercase;
                      margin-right: 4px;
                    }
                    .meta-value {
                      font-size: 11px;
                      font-weight: 600;
                      color: #374151;
                    }
                  </style>
                </head>
                <body>
                """;

        StringBuilder html = new StringBuilder();
        html.append(styleTemplate
                .replace("__A4_WIDTH__", String.valueOf(PdfLayoutSpec.A4_WIDTH_MM))
                .replace("__A4_HEIGHT__", String.valueOf(PdfLayoutSpec.A4_HEIGHT_MM))
                .replace("__TOP_MARGIN__", String.valueOf(PdfLayoutSpec.PAGE_MARGIN_TOP_MM))
                .replace("__BOTTOM_MARGIN__", String.valueOf(PdfLayoutSpec.PAGE_MARGIN_BOTTOM_MM))
                .replace("__CONTENT_HEIGHT__", String.valueOf(PdfLayoutSpec.CONTENT_HEIGHT_MM))
                .replace("__SIDE_MARGIN__", String.valueOf(PdfLayoutSpec.PAGE_MARGIN_LEFT_RIGHT_MM))
                .replace("__TITLE_FONT_SIZE__", String.valueOf(PdfLayoutSpec.TITLE_FONT_SIZE_PX))
                .replace("__AUTHOR_FONT_SIZE__", String.valueOf(PdfLayoutSpec.AUTHOR_FONT_SIZE_PX))
                .replace("__PDF_LOGO_HEIGHT__", String.valueOf(PdfLayoutSpec.PDF_LOGO_HEIGHT_MM))
                .replace("__PDF_LOGO_MAX_WIDTH__", String.valueOf(PdfLayoutSpec.PDF_LOGO_MAX_WIDTH_MM))
                .replace("__PDF_LOGO_TOP_ADJUSTMENT__", String.valueOf(PdfLayoutSpec.PDF_LOGO_TOP_ADJUSTMENT_MM)));

        String lastHeadingIdentity = null;
        for (DocumentPageModel page : pagesToRender) {
            String pageClass = page.isFirstPage()
                    ? (page.isLastPage() ? "pdf-page page-first page-last" : "pdf-page page-first")
                    : (page.isLastPage() ? "pdf-page page-last" : "pdf-page");
            html.append("<section class='")
                    .append(pageClass)
                    .append("'>");

            html.append("<div class='top-margin-zone'>");
            if (logoDataUrl != null && normalizedLogoPosition.startsWith("top")) {
                html.append(renderLogo(logoDataUrl, "top", normalizedLogoPosition.substring(normalizedLogoPosition.indexOf('-') + 1)));
            }
            if (hasHeaderText) {
                html.append("<div class='page-header-text'>")
                        .append(escape(options.getHeaderText()))
                        .append("</div>");
            }
            html.append("</div>");

            html.append("<div class='content-zone'>");
            if (page.isFirstPage()) {
                html.append(renderFirstPageMeta(snapshot));
            }
            if (page.getSections() != null) {
                for (DocumentSectionModel section : page.getSections()) {
                    String headingIdentity = "custom".equals(section.getSectionKey())
                            ? "custom:" + safe(section.getHeadingKey())
                            : "base:" + safe(section.getSectionKey());
                    boolean showHeading = !headingIdentity.equals(lastHeadingIdentity);
                    html.append(renderSection(section, snapshot, showHeading));
                    lastHeadingIdentity = headingIdentity;
                }
            }
            html.append("</div>");

            html.append("<div class='bottom-margin-zone'>");
            if (hasFooterText) {
                html.append("<div class='page-footer-text'>")
                        .append(escape(options.getFooterText()))
                        .append("</div>");
            }
            if (logoDataUrl != null && normalizedLogoPosition.startsWith("bottom")) {
                html.append(renderLogo(logoDataUrl, "bottom", normalizedLogoPosition.substring(normalizedLogoPosition.indexOf('-') + 1)));
            }
            html.append("</div>");

            html.append("</section>");
        }

        html.append("</body></html>");
        return html.toString();
    }

    private String renderFirstPageMeta(MinutesViewSnapshot snapshot) {
        String date = snapshot.getMeetingAt() == null ? "" : snapshot.getMeetingAt().format(DATE_FORMATTER);
        String author = safe(snapshot.getAuthor()).isBlank() ? "-" : safe(snapshot.getAuthor());
        String centerText = safe(snapshot.getCompanyHeaderCenterText());
        String rightText = safe(snapshot.getDepartmentName());
        String separatorClass = resolveSeparatorClass(snapshot.getDocumentSeparatorStyle());
        return """
                <div class='first-page-meta'>
                  <div class='title-wrap'>
                    %s
                    <h1 class='title'>%s</h1>
                  </div>
                  <div class='meta-grid'>
                    <div class='meta-left'>
                      <div class='meta-caption'>%s</div>
                      <div class='meta-date'>%s</div>
                    </div>
                    <div class='meta-right'>
                      <div class='meta-department'>%s</div>
                      <div class='meta-author-caption'>작성자</div>
                      <div class='meta-author'>%s</div>
                    </div>
                  </div>
                  <div class='document-separator %s'></div>
                </div>
                """.formatted(
                centerText.isBlank() ? "" : "<div class='document-subtitle'>%s</div>".formatted(escape(centerText)),
                escape(snapshot.getTitle()),
                "회의 일시",
                escape(date),
                escape(rightText),
                escape(author),
                separatorClass);
    }

    private String resolveSeparatorClass(DocumentSeparatorStyle style) {
        DocumentSeparatorStyle resolvedStyle = style == null ? DocumentSeparatorStyle.SOLID : style;
        return switch (resolvedStyle) {
            case DOTTED -> "separator-dotted";
            case SQUARE_DOTTED -> "separator-square-dotted";
            case SHORT_DASHED -> "separator-short-dashed";
            case DASHED -> "separator-dashed";
            case LONG_DASHED -> "separator-long-dashed";
            case DASH_DOT -> "separator-dash-dot";
            case DASH_DOT_DOT -> "separator-dash-dot-dot";
            case SOLID -> "separator-solid";
        };
    }

    private String renderSection(DocumentSectionModel section, MinutesViewSnapshot snapshot, boolean showHeading) {
        String key = section.getSectionKey();
        String label = resolveLabel(section);

        if ("participants".equals(key)) {
            List<String> participants = snapshot.getParticipants() == null ? List.of() : snapshot.getParticipants();
            return renderTextSection(section, label, String.join(", ", participants), showHeading);
        }
        if ("meetingOverview".equals(key)) {
            return renderTextSection(section, label, safe(section.getText()), showHeading);
        }
        if ("summary".equals(key) || "meetingContent".equals(key) || "remarks".equals(key) || "custom".equals(key)) {
            return renderTextSection(section, label, safe(section.getText()), showHeading);
        }
        if ("decisions".equals(key)) {
            return renderDecisionsSection(section, label, snapshot.getDecisions(), showHeading);
        }
        if ("schedules".equals(key)) {
            return renderSchedulesSection(section, label, snapshot.getSchedules(), showHeading);
        }
        return "";
    }

    private String renderTextSection(DocumentSectionModel section, String heading, String text, boolean showHeading) {
        StringBuilder sb = new StringBuilder();
        sb.append("<section class='").append(resolveSectionClass(section)).append("'>");
        if (showHeading) {
            sb.append("<div class='section-heading'><span class='section-marker'></span><h3 class='section-title'>")
                    .append(escape(heading))
                    .append("</h3></div>");
        }
        sb.append("<div class='section-body'><div class='body-text'>")
                .append(escape(text))
                .append("</div></div></section>");
        return sb.toString();
    }

    private String renderDecisionsSection(
            DocumentSectionModel section,
            String heading,
            List<String> decisions,
            boolean showHeading
    ) {
        List<String> decisionItems = resolveDecisionsForSection(section, decisions);
        if (decisionItems.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<section class='").append(resolveSectionClass(section)).append(" decision-section'>");
        if (showHeading) {
            sb.append("<div class='section-heading'><span class='section-marker'></span><h3 class='section-title'>")
                    .append(escape(heading))
                    .append("</h3></div>");
        }
        sb.append("<div class='section-body'><ul class='body-list'>");
        for (String decision : decisionItems) {
            sb.append("<li class='body-text'>").append(escape(decision)).append("</li>");
        }
        sb.append("</ul></div></section>");
        return sb.toString();
    }

    private List<String> resolveDecisionsForSection(DocumentSectionModel section, List<String> decisions) {
        if (decisions == null || decisions.isEmpty()) {
            return List.of();
        }
        List<String> visibleDecisions = decisions.stream()
                .filter(decision -> !safe(decision).isBlank())
                .toList();
        if (visibleDecisions.isEmpty()) {
            return List.of();
        }
        if (section.getChunkTotal() != null && section.getChunkTotal() > 1 && section.getChunkIndex() != null) {
            int index = section.getChunkIndex();
            if (index < 0 || index >= visibleDecisions.size()) {
                return List.of();
            }
            return List.of(visibleDecisions.get(index));
        }
        return visibleDecisions;
    }

    private String renderSchedulesSection(
            DocumentSectionModel section,
            String heading,
            List<MinutesViewSnapshot.ScheduleSnapshot> schedules,
            boolean showHeading
    ) {
        List<MinutesViewSnapshot.ScheduleSnapshot> schedulesToRender = resolveSchedulesForSection(section, schedules);
        if (schedulesToRender.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<section class='").append(resolveSectionClass(section)).append("'>");
        if (showHeading) {
            sb.append("<div class='section-heading'><span class='section-marker'></span><h3 class='section-title'>")
                    .append(escape(heading))
                    .append("</h3></div>");
        }
        sb.append("<div class='section-body'><div class='schedule-list'>");
        for (MinutesViewSnapshot.ScheduleSnapshot schedule : schedulesToRender) {
            String scheduleName = safe(schedule.getName());
            sb.append("<article class='schedule-card'>");
            sb.append("<div class='schedule-title'>")
                    .append(escape(scheduleName.isBlank() ? "-" : scheduleName))
                    .append("</div>");
            String metadata = renderScheduleMetadata(schedule);
            if (!metadata.isBlank()) {
                sb.append(metadata);
            }
            sb.append("</article>");
        }
        sb.append("</div></div></section>");
        return sb.toString();
    }

    private List<MinutesViewSnapshot.ScheduleSnapshot> resolveSchedulesForSection(
            DocumentSectionModel section,
            List<MinutesViewSnapshot.ScheduleSnapshot> schedules
    ) {
        if (schedules == null || schedules.isEmpty()) {
            return List.of();
        }
        List<MinutesViewSnapshot.ScheduleSnapshot> visibleSchedules = schedules.stream()
                .filter(schedule -> schedule != null && !safe(schedule.getName()).isBlank())
                .toList();
        if (visibleSchedules.isEmpty()) {
            return List.of();
        }
        if (section.getChunkTotal() != null && section.getChunkTotal() > 1 && section.getChunkIndex() != null) {
            int index = section.getChunkIndex();
            if (index < 0 || index >= visibleSchedules.size()) {
                return List.of();
            }
            return List.of(visibleSchedules.get(index));
        }
        return visibleSchedules;
    }

    private String renderScheduleMetadata(MinutesViewSnapshot.ScheduleSnapshot schedule) {
        StringBuilder chips = new StringBuilder();
        if (schedule.getDueAt() != null) {
            chips.append("<span class='meta-chip'><span class='meta-label'>기한</span><span class='meta-value'>")
                    .append(escape(schedule.getDueAt().format(SCHEDULE_DATE_TIME_FORMATTER)))
                    .append("</span></span>");
        }
        if (!safe(schedule.getAssignee()).isBlank()) {
            chips.append("<span class='meta-chip'><span class='meta-label'>담당</span><span class='meta-value'>")
                    .append(escape(schedule.getAssignee()))
                    .append("</span></span>");
        }
        if (chips.isEmpty()) {
            return "";
        }
        return "<div class='schedule-meta'>%s</div>".formatted(chips);
    }

    private String resolveLabel(DocumentSectionModel section) {
        return "custom".equals(section.getSectionKey())
                ? section.getHeadingKey()
                : SECTION_LABELS.getOrDefault(section.getSectionKey(), section.getHeadingKey());
    }

    private String resolveSectionClass(DocumentSectionModel section) {
        if (section == null) {
            return "section";
        }
        String key = section.getSectionKey();
        boolean compactTarget = "summary".equals(key)
                || "meetingContent".equals(key)
                || "remarks".equals(key)
                || "decisions".equals(key)
                || "schedules".equals(key);
        boolean continuation = section.getChunkIndex() != null && section.getChunkIndex() > 0;
        if (compactTarget && continuation) {
            return "section continuation";
        }
        return "section";
    }

    private String renderLogo(String logoDataUrl, String vertical, String horizontal) {
        return "<div class='page-logo-slot %s %s'><img class='page-logo' src='%s'/></div>"
                .formatted(vertical, horizontal, logoDataUrl);
    }

    private String normalizeLogoPosition(String position) {
        if (position == null || position.isBlank()) {
            return "top-left";
        }
        String normalized = position.toLowerCase(Locale.ROOT).replace("_", "-");
        String[] parts = normalized.split("-");
        if (parts.length != 2) {
            return "top-left";
        }
        boolean verticalValid = "top".equals(parts[0]) || "bottom".equals(parts[0]);
        boolean horizontalValid = "left".equals(parts[1]) || "center".equals(parts[1]) || "right".equals(parts[1]);
        if (!verticalValid || !horizontalValid) {
            return "top-left";
        }
        return normalized;
    }

    private String toDataUrl(byte[] logoBytes, String mimeType) {
        if (logoBytes == null || logoBytes.length == 0) {
            return null;
        }
        String type = (mimeType == null || mimeType.isBlank()) ? "image/png" : mimeType;
        return "data:%s;base64,%s".formatted(type, Base64.getEncoder().encodeToString(logoBytes));
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String escape(String value) {
        return safe(value)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
