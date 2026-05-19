package meetings.minutes.service.document.layout;

import lombok.RequiredArgsConstructor;
import meetings.minutes.service.document.model.DocumentPageModel;
import meetings.minutes.service.document.model.DocumentSectionModel;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * PDF 렌더링 전용 페이지 분할 엔진이다.
 *
 * <p>DOCX에 영향을 주지 않도록 공용 {@link ViewPaginationEngine}과 분리해 운용한다.</p>
 */
@Component
@RequiredArgsConstructor
public class PdfPaginationEngine {

    private static final int SECTION_HEADING_HEIGHT_MM = 5;
    private static final int DEFAULT_SECTION_GAP_MM = 2;

    private static final int FIRST_PAGE_META_RESERVE_BASE_MM = 32;
    private static final int FIRST_PAGE_META_RESERVE_TITLE_LINE_MM = 5;
    private static final int FIRST_PAGE_META_RESERVE_TITLE_CHARS_PER_LINE = 28;
    private static final int FIRST_PAGE_META_RESERVE_DEPARTMENT_BONUS_MM = 2;
    private static final int FIRST_PAGE_META_RESERVE_MIN_MM = 30;
    private static final int FIRST_PAGE_META_RESERVE_MAX_MM = 96;
    private static final int FIRST_PAGE_MIN_SECTION_CAPACITY_MM = 48;

    private static final List<String> DEFAULT_BASE_SECTION_KEYS = List.of(
            "participants", "summary", "decisions", "schedules", "meetingContent", "remarks");
    private static final Set<String> SUPPORTED_BASE_SECTION_KEYS = Set.of(
            "participants", "meetingOverview", "summary", "decisions", "schedules", "meetingContent", "remarks");

    private static final Map<String, String> BASE_ALIAS_TO_KEY = Map.ofEntries(
            Map.entry("participants", "participants"),
            Map.entry("attendees", "participants"),
            Map.entry("참석자", "participants"),
            Map.entry("meetingoverview", "meetingOverview"),
            Map.entry("overview", "meetingOverview"),
            Map.entry("회의개요", "meetingOverview"),
            Map.entry("회의 개요", "meetingOverview"),
            Map.entry("summary", "summary"),
            Map.entry("majorsummary", "summary"),
            Map.entry("주요요약", "summary"),
            Map.entry("주요 요약", "summary"),
            Map.entry("meetingcontent", "meetingContent"),
            Map.entry("content", "meetingContent"),
            Map.entry("회의내용", "meetingContent"),
            Map.entry("회의 내용", "meetingContent"),
            Map.entry("remarks", "remarks"),
            Map.entry("note", "remarks"),
            Map.entry("notes", "remarks"),
            Map.entry("memo", "remarks"),
            Map.entry("비고", "remarks"),
            Map.entry("decisions", "decisions"),
            Map.entry("결정사항", "decisions"),
            Map.entry("결정 사항", "decisions"),
            Map.entry("schedules", "schedules"),
            Map.entry("schedule", "schedules"),
            Map.entry("futureschedule", "schedules"),
            Map.entry("향후일정", "schedules"),
            Map.entry("향후 일정", "schedules")
    );

    private final ViewSectionChunker sectionChunker;

    public List<DocumentPageModel> paginate(MinutesViewSnapshot snapshot) {
        List<DocumentSectionModel> blocks = buildSectionBlocks(snapshot);
        if (blocks.isEmpty()) {
            return List.of(DocumentPageModel.builder()
                    .pageIndex(0)
                    .firstPage(true)
                    .lastPage(true)
                    .sections(List.of())
                    .build());
        }

        List<List<DocumentSectionModel>> pageSections = paginateByViewCostModel(blocks, snapshot);
        return toPages(pageSections);
    }

    private List<List<DocumentSectionModel>> paginateByViewCostModel(
            List<DocumentSectionModel> blocks,
            MinutesViewSnapshot snapshot
    ) {
        List<List<DocumentSectionModel>> pageSections = new ArrayList<>();
        List<DocumentSectionModel> current = new ArrayList<>();
        int capacity = resolveFirstPageSectionCapacityMm(snapshot);
        int used = 0;
        String lastHeadingIdentity = null;
        DocumentSectionModel previousPlacedSection = null;

        for (DocumentSectionModel block : blocks) {
            boolean placed = false;
            while (!placed) {
                String headingIdentity = resolveHeadingIdentity(block);
                boolean showHeading = !headingIdentity.equals(lastHeadingIdentity);
                int headingCost = showHeading ? SECTION_HEADING_HEIGHT_MM : 0;
                int bodyCost = block.getEstimatedHeightMm();
                int leadingGap = previousPlacedSection == null ? 0 : resolveSectionGapMm(previousPlacedSection);
                int needed = leadingGap + headingCost + bodyCost;

                if (!current.isEmpty() && used + needed > capacity && leadingGap > 0) {
                    int neededWithoutGap = headingCost + bodyCost;
                    if (used + neededWithoutGap <= capacity) {
                        leadingGap = 0;
                        needed = neededWithoutGap;
                    }
                }

                if (!current.isEmpty() && used + needed > capacity) {
                    pageSections.add(current);
                    current = new ArrayList<>();
                    used = 0;
                    capacity = Math.max(
                            1,
                            PdfLayoutSpec.NEXT_PAGE_SECTION_CAPACITY_MM - PdfLayoutSpec.PAGINATION_SAFETY_BUFFER_MM
                    );
                    previousPlacedSection = null;
                    continue;
                }

                current.add(block);
                if (current.size() == 1 && needed > capacity) {
                    used = capacity;
                } else {
                    used += needed;
                }
                previousPlacedSection = block;
                lastHeadingIdentity = headingIdentity;
                placed = true;
            }
        }

        if (!current.isEmpty()) {
            pageSections.add(current);
        }
        return pageSections;
    }

    private int resolveFirstPageSectionCapacityMm(MinutesViewSnapshot snapshot) {
        int reserve = estimateFirstPageMetaReserveMm(snapshot);
        int computed = PdfLayoutSpec.CONTENT_HEIGHT_MM - reserve - PdfLayoutSpec.PAGINATION_SAFETY_BUFFER_MM;
        return Math.max(FIRST_PAGE_MIN_SECTION_CAPACITY_MM, computed);
    }

    private int estimateFirstPageMetaReserveMm(MinutesViewSnapshot snapshot) {
        int titleLines = estimateTitleLines(safe(snapshot.getTitle()));
        int reserve = FIRST_PAGE_META_RESERVE_BASE_MM + titleLines * FIRST_PAGE_META_RESERVE_TITLE_LINE_MM;
        if (!safe(snapshot.getDepartmentName()).isBlank()) {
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

    private int estimateTitleLines(String title) {
        if (title == null || title.isBlank()) {
            return 1;
        }
        return Math.max(1, (int) Math.ceil(title.length() / (double) FIRST_PAGE_META_RESERVE_TITLE_CHARS_PER_LINE));
    }

    private int resolveSectionGapMm(DocumentSectionModel previousPlacedSection) {
        if (previousPlacedSection == null) {
            return 0;
        }
        return DEFAULT_SECTION_GAP_MM;
    }

    private List<DocumentPageModel> toPages(List<List<DocumentSectionModel>> pageSections) {
        List<DocumentPageModel> pages = new ArrayList<>();
        for (int i = 0; i < pageSections.size(); i++) {
            pages.add(DocumentPageModel.builder()
                    .pageIndex(i)
                    .firstPage(i == 0)
                    .lastPage(i == pageSections.size() - 1)
                    .sections(pageSections.get(i))
                    .build());
        }
        return pages;
    }

    private List<DocumentSectionModel> buildSectionBlocks(MinutesViewSnapshot snapshot) {
        List<DocumentSectionModel> blocks = new ArrayList<>();
        List<String> orderedKeys = resolveSectionOrder(snapshot);
        Map<String, String> customFields = snapshot.getCustomFields() == null
                ? Map.of()
                : new LinkedHashMap<>(snapshot.getCustomFields());

        for (String key : orderedKeys) {
            if (SUPPORTED_BASE_SECTION_KEYS.contains(key)) {
                appendBaseBlocks(blocks, key, snapshot);
                continue;
            }
            String customText = customFields.get(key);
            if (customText == null || customText.trim().isEmpty()) {
                continue;
            }
            List<String> chunks = splitTextToParagraphsLikeView(customText, PdfLayoutSpec.SECTION_CHUNK_CHAR_LIMIT);
            for (int i = 0; i < chunks.size(); i++) {
                String chunk = chunks.get(i);
                blocks.add(DocumentSectionModel.builder()
                        .id(key + "-" + i)
                        .sectionKey("custom")
                        .headingKey(key)
                        .text(chunk)
                        .chunkIndex(i)
                        .chunkTotal(chunks.size())
                        .estimatedHeightMm(estimateViewTextHeightMm(chunk, 44, 5.5, 10, 48))
                        .build());
            }
        }
        return blocks;
    }

    private void appendBaseBlocks(List<DocumentSectionModel> blocks, String baseKey, MinutesViewSnapshot snapshot) {
        switch (baseKey) {
            case "participants" -> {
                String participantInlineText = buildParticipantInlineText(snapshot.getParticipants());
                if (participantInlineText.isBlank()) {
                    return;
                }
                int estimated = estimateViewTextHeightMm(participantInlineText, 44, 5.2, 8, 36);
                blocks.add(simpleBaseBlock(baseKey, baseKey, estimated));
            }
            case "meetingOverview" -> {
                String value = safe(snapshot.getMeetingOverview());
                if (value.isBlank()) {
                    return;
                }
                List<String> chunks = splitTextToParagraphsLikeView(value, PdfLayoutSpec.SECTION_CHUNK_CHAR_LIMIT);
                for (int i = 0; i < chunks.size(); i++) {
                    String chunk = chunks.get(i);
                    blocks.add(DocumentSectionModel.builder()
                            .id("meetingOverview-" + i)
                            .sectionKey("meetingOverview")
                            .headingKey("meetingOverview")
                            .text(chunk)
                            .chunkIndex(i)
                            .chunkTotal(chunks.size())
                            .estimatedHeightMm(estimateViewTextHeightMm(chunk, 44, 5.4, 10, 42))
                            .build());
                }
            }
            case "summary" -> {
                String value = safe(snapshot.getSummary());
                if (value.isBlank()) {
                    return;
                }
                List<String> chunks = splitTextToParagraphsLikeView(value, PdfLayoutSpec.SECTION_CHUNK_CHAR_LIMIT);
                for (int i = 0; i < chunks.size(); i++) {
                    String chunk = chunks.get(i);
                    blocks.add(DocumentSectionModel.builder()
                            .id("summary-" + i)
                            .sectionKey("summary")
                            .headingKey("summary")
                            .text(chunk)
                            .chunkIndex(i)
                            .chunkTotal(chunks.size())
                            .estimatedHeightMm(estimateViewTextHeightMm(chunk, 42, 5.8, 12, 64))
                            .build());
                }
            }
            case "meetingContent" -> {
                String value = safe(snapshot.getMeetingContent());
                if (value.isBlank()) {
                    return;
                }
                List<String> chunks = splitTextToParagraphsLikeView(value, PdfLayoutSpec.SECTION_CHUNK_CHAR_LIMIT);
                for (int i = 0; i < chunks.size(); i++) {
                    String chunk = chunks.get(i);
                    blocks.add(DocumentSectionModel.builder()
                            .id("meetingContent-" + i)
                            .sectionKey("meetingContent")
                            .headingKey("meetingContent")
                            .text(chunk)
                            .chunkIndex(i)
                            .chunkTotal(chunks.size())
                            .estimatedHeightMm(estimateViewTextHeightMm(chunk, 44, 5.0, 9, 40))
                            .build());
                }
            }
            case "remarks" -> {
                String value = safe(snapshot.getRemarks());
                if (value.isBlank()) {
                    return;
                }
                List<String> chunks = splitTextToParagraphsLikeView(value, PdfLayoutSpec.SECTION_CHUNK_CHAR_LIMIT);
                for (int i = 0; i < chunks.size(); i++) {
                    String chunk = chunks.get(i);
                    blocks.add(DocumentSectionModel.builder()
                            .id("remarks-" + i)
                            .sectionKey("remarks")
                            .headingKey("remarks")
                            .text(chunk)
                            .chunkIndex(i)
                            .chunkTotal(chunks.size())
                            .estimatedHeightMm(estimateViewTextHeightMm(chunk, 44, 5.5, 10, 44))
                            .build());
                }
            }
            case "decisions" -> {
                if (snapshot.getDecisions() == null || snapshot.getDecisions().isEmpty()) {
                    return;
                }
                appendDecisionBlocks(blocks, snapshot.getDecisions());
            }
            case "schedules" -> {
                if (snapshot.getSchedules() == null || snapshot.getSchedules().isEmpty()) {
                    return;
                }
                appendScheduleBlocks(blocks, snapshot.getSchedules());
            }
            default -> {
            }
        }
    }

    private void appendDecisionBlocks(List<DocumentSectionModel> blocks, List<String> decisions) {
        List<String> visibleDecisions = decisions.stream()
                .filter(decision -> !safe(decision).isBlank())
                .toList();
        int total = visibleDecisions.size();
        for (int i = 0; i < total; i++) {
            String decision = visibleDecisions.get(i);
            blocks.add(DocumentSectionModel.builder()
                    .id("decisions-" + i)
                    .sectionKey("decisions")
                    .headingKey("decisions")
                    .chunkIndex(i)
                    .chunkTotal(total)
                    .estimatedHeightMm(estimateViewTextHeightMm(decision, 52, 4.2, 9, 24))
                    .build());
        }
    }

    private void appendScheduleBlocks(
            List<DocumentSectionModel> blocks,
            List<MinutesViewSnapshot.ScheduleSnapshot> schedules
    ) {
        List<MinutesViewSnapshot.ScheduleSnapshot> visibleSchedules = schedules.stream()
                .filter(schedule -> schedule != null && !safe(schedule.getName()).isBlank())
                .toList();
        int total = visibleSchedules.size();
        for (int i = 0; i < total; i++) {
            MinutesViewSnapshot.ScheduleSnapshot schedule = visibleSchedules.get(i);
            int titleHeight = estimateViewTextHeightMm(
                    safe(schedule.getName()),
                    PdfLayoutSpec.SCHEDULE_TITLE_CHARS_PER_LINE,
                    PdfLayoutSpec.SCHEDULE_TITLE_LINE_HEIGHT_MM,
                    PdfLayoutSpec.SCHEDULE_TITLE_BASE_MM,
                    PdfLayoutSpec.SCHEDULE_TITLE_MAX_MM
            );
            int metadataCount = 0;
            if (schedule.getDueAt() != null) {
                metadataCount++;
            }
            if (!safe(schedule.getAssignee()).isBlank()) {
                metadataCount++;
            }
            int metadataHeight = metadataCount * PdfLayoutSpec.SCHEDULE_METADATA_ITEM_MM;
            int estimated = Math.max(
                    PdfLayoutSpec.SCHEDULE_MIN_MM,
                    Math.min(
                            PdfLayoutSpec.SCHEDULE_MAX_MM,
                            titleHeight + metadataHeight + PdfLayoutSpec.SCHEDULE_CARD_PADDING_MM
                    )
            );
            blocks.add(DocumentSectionModel.builder()
                    .id("schedules-" + i)
                    .sectionKey("schedules")
                    .headingKey("schedules")
                    .chunkIndex(i)
                    .chunkTotal(total)
                    .estimatedHeightMm(estimated)
                    .build());
        }
    }

    private DocumentSectionModel simpleBaseBlock(String id, String key, int estimatedMm) {
        return DocumentSectionModel.builder()
                .id(id)
                .sectionKey(key)
                .headingKey(key)
                .estimatedHeightMm(estimatedMm)
                .build();
    }

    private int estimateViewTextHeightMm(
            String text,
            int charsPerLine,
            double lineHeightMm,
            int minMm,
            int maxMm
    ) {
        String normalized = safe(text).trim();
        if (normalized.isEmpty()) {
            return minMm;
        }
        int lines = Math.max(1, (int) Math.ceil(normalized.length() / (double) charsPerLine));
        double estimated;
        if (lines <= 6) {
            estimated = Math.max(minMm, lines * lineHeightMm);
        } else {
            estimated = lines * lineHeightMm + minMm * 0.35;
        }
        double clamped = Math.max(minMm, Math.min(maxMm, estimated));
        return (int) Math.round(clamped);
    }

    private List<String> splitTextToParagraphsLikeView(String text, int maxCharsPerParagraph) {
        String normalized = safe(text).trim();
        if (normalized.isEmpty()) {
            return List.of();
        }

        String[] rawParagraphs = normalized.split("\\n{2,}");
        List<String> sourceParagraphs = new ArrayList<>();
        for (String rawParagraph : rawParagraphs) {
            String paragraph = rawParagraph.trim();
            if (!paragraph.isEmpty()) {
                sourceParagraphs.add(paragraph);
            }
        }
        if (sourceParagraphs.isEmpty()) {
            sourceParagraphs.add(normalized);
        }

        List<String> chunks = new ArrayList<>();
        for (String paragraph : sourceParagraphs) {
            if (paragraph.length() <= maxCharsPerParagraph) {
                chunks.add(paragraph);
                continue;
            }
            int cursor = 0;
            while (cursor < paragraph.length()) {
                String piece = paragraph.substring(cursor, Math.min(paragraph.length(), cursor + maxCharsPerParagraph)).trim();
                if (!piece.isEmpty()) {
                    chunks.add(piece);
                }
                cursor += maxCharsPerParagraph;
            }
        }

        return chunks;
    }

    private String buildParticipantInlineText(List<String> participants) {
        if (participants == null || participants.isEmpty()) {
            return "";
        }
        StringBuilder joined = new StringBuilder();
        for (String participant : participants) {
            String normalized = safe(participant).trim();
            if (normalized.isEmpty()) {
                continue;
            }
            if (!joined.isEmpty()) {
                joined.append(", ");
            }
            joined.append(normalized);
        }
        return joined.toString();
    }

    private String resolveHeadingIdentity(DocumentSectionModel section) {
        if (section == null) {
            return "";
        }
        if ("custom".equals(section.getSectionKey())) {
            return "custom:" + safe(section.getHeadingKey());
        }
        return "base:" + safe(section.getSectionKey());
    }

    private List<String> resolveSectionOrder(MinutesViewSnapshot snapshot) {
        List<String> persisted = snapshot.getSectionOrders() == null ? List.of() : snapshot.getSectionOrders();
        Set<String> resolved = new LinkedHashSet<>();

        for (String token : persisted) {
            String normalized = normalizeToken(token);
            if (normalized.isEmpty()) {
                continue;
            }
            String base = BASE_ALIAS_TO_KEY.get(normalized);
            if (base != null) {
                resolved.add(base);
                continue;
            }
            Map<String, String> customFields = snapshot.getCustomFields() == null ? Map.of() : snapshot.getCustomFields();
            for (String customKey : customFields.keySet()) {
                if (normalizeToken(customKey).equals(normalized)) {
                    resolved.add(customKey);
                    break;
                }
            }
        }

        for (String baseKey : DEFAULT_BASE_SECTION_KEYS) {
            resolved.add(baseKey);
        }
        if (snapshot.getCustomFields() != null) {
            resolved.addAll(snapshot.getCustomFields().keySet());
        }

        return new ArrayList<>(resolved);
    }

    private String normalizeToken(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s_-]", "");
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
