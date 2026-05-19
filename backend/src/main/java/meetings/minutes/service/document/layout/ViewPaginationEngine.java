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
 * 회의록 스냅샷을 A4 페이지 모델 목록으로 분할하는 엔진이다.
 *
 * <p>호출자/맥락: {@code MinutesDocumentServiceImpl}이 렌더 직전에 호출하며,
 * 반환된 페이지 모델은 PDF/DOCX/HWP 렌더러가 그대로 소비한다.
 *
 * <p>책임:
 * <ul>
 *   <li>섹션 순서를 persisted order + 기본 순서 + 커스텀 필드로 해석한다.</li>
 *   <li>텍스트 섹션을 청크 단위로 분할해 페이지 배치 단위로 만든다.</li>
 *   <li>첫 페이지/중간 페이지 용량 규칙에 맞춰 섹션을 페이지로 그룹화한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: MinutesViewSnapshot -> SectionModel 블록 목록 -> PageModel 목록
 *
 * <p>부작용: 없음 (순수 계산 컴포넌트)
 *
 * <p>아주 친절한 설명: 이 엔진은 프론트 화면에서 보이는 문서 분할 규칙을 백엔드에서 재현하려는 목적이다.
 * 섹션을 통째로 넘길지, 장문만 쪼갤지 같은 정책을 한곳에 모아 PDF, DOCX, HWP 결과를 일치시킨다.
 */
@Component
@RequiredArgsConstructor
public class ViewPaginationEngine {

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

    /**
     * 스냅샷을 페이지 단위 모델 목록으로 변환한다.
     *
     * <p>호출자/맥락: 문서 생성 서비스의 공통 전처리 단계에서 호출된다.
     *
     * <p>데이터 흐름: 스냅샷 -> 섹션 블록 생성 -> 페이지 용량 기반 누적 배치 -> PageModel 반환
     *
     * <p>부작용: 없음
     *
     * <p>반환값: 페이지 인덱스 순으로 정렬된 문서 페이지 목록
     *
     * <p>아주 친절한 설명: 섹션이 하나도 없어도 렌더러 단순화를 위해 "빈 1페이지" 모델을 반환한다.
     * 덕분에 렌더러는 페이지 목록이 비어있는 특수 케이스를 따로 처리하지 않아도 된다.
     *
     * @param snapshot 렌더링 기준 회의록 스냅샷
     * @return 페이지 분할 결과 목록
     */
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

        List<List<DocumentSectionModel>> pageSections = new ArrayList<>();
        List<DocumentSectionModel> current = new ArrayList<>();
        int capacity = ViewLayoutSpec.FIRST_PAGE_SECTION_CAPACITY_MM;
        int used = 0;

        for (DocumentSectionModel block : blocks) {
            int next = used + block.getEstimatedHeightMm();
            if (next > capacity && !current.isEmpty()) {
                pageSections.add(current);
                current = new ArrayList<>();
                used = 0;
                capacity = ViewLayoutSpec.NEXT_PAGE_SECTION_CAPACITY_MM;
            }
            current.add(block);
            used += block.getEstimatedHeightMm();
        }
        if (!current.isEmpty()) {
            pageSections.add(current);
        }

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

    /**
     * 스냅샷을 렌더 가능한 섹션 블록 목록으로 변환한다.
     *
     * <p>호출자/맥락: {@link #paginate(MinutesViewSnapshot)} 내부에서 페이지 배치 전 호출된다.
     *
     * <p>반환값: 페이지네이션 입력으로 사용할 섹션 블록 목록
     *
     * <p>아주 친절한 설명: base 섹션은 키별 규칙으로 생성하고, custom 섹션은 텍스트 값을 직접 분할해 추가한다.
     * 비어있는 값은 초기에 제거해서 이후 배치 로직이 단순해진다.
     *
     * @param snapshot 회의록 스냅샷
     * @return 섹션 블록 목록
     */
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
            List<String> chunks = sectionChunker.splitTextIntoChunks(customText, ViewLayoutSpec.SECTION_CHUNK_CHAR_LIMIT);
            for (int i = 0; i < chunks.size(); i++) {
                String chunk = chunks.get(i);
                blocks.add(DocumentSectionModel.builder()
                        .id(key + "-" + i)
                        .sectionKey("custom")
                        .headingKey(key)
                        .text(chunk)
                        .chunkIndex(i)
                        .chunkTotal(chunks.size())
                        .estimatedHeightMm(estimateTextHeightMm(chunk, 24, 46, 6, 180))
                        .build());
            }
        }

        return blocks;
    }

    /**
     * 기본 섹션 키에 맞는 블록을 목록에 추가한다.
     *
     * <p>호출자/맥락: {@link #buildSectionBlocks(MinutesViewSnapshot)}에서 base 섹션 처리 시 사용한다.
     *
     * <p>부작용: 전달받은 blocks 리스트가 변경된다.
     *
     * <p>반환값: 반환값 없음
     *
     * <p>아주 친절한 설명: participants/decisions/schedules는 리스트 길이로 높이를 추정하고,
     * summary/meetingContent는 chunker를 통해 여러 블록으로 나눠 페이지 넘김을 자연스럽게 만든다.
     *
     * @param blocks 결과를 누적할 섹션 목록
     * @param baseKey 처리할 기본 섹션 키
     * @param snapshot 원본 스냅샷
     */
    private void appendBaseBlocks(List<DocumentSectionModel> blocks, String baseKey, MinutesViewSnapshot snapshot) {
        switch (baseKey) {
            case "participants" -> {
                if (snapshot.getParticipants() == null || snapshot.getParticipants().isEmpty()) {
                    return;
                }
                int count = Math.max(1, snapshot.getParticipants().size());
                int estimated = 20 + (int) Math.ceil(count / 3.0) * 10;
                blocks.add(simpleBaseBlock(baseKey, baseKey, estimated));
            }
            case "meetingOverview" -> {
                String value = safe(snapshot.getMeetingOverview());
                if (value.isBlank()) {
                    return;
                }
                blocks.add(simpleBaseBlock(baseKey, baseKey, estimateTextHeightMm(value, 26, 46, 6, 130)));
            }
            case "summary" -> {
                String value = safe(snapshot.getSummary());
                if (value.isBlank()) {
                    return;
                }
                List<String> chunks = sectionChunker.splitTextIntoChunks(value, ViewLayoutSpec.SECTION_CHUNK_CHAR_LIMIT);
                for (int i = 0; i < chunks.size(); i++) {
                    String chunk = chunks.get(i);
                    blocks.add(DocumentSectionModel.builder()
                            .id("summary-" + i)
                            .sectionKey("summary")
                            .headingKey("summary")
                            .text(chunk)
                            .chunkIndex(i)
                            .chunkTotal(chunks.size())
                            .estimatedHeightMm(estimateTextHeightMm(chunk, 24, 44, 6, 180))
                            .build());
                }
            }
            case "meetingContent" -> {
                String value = safe(snapshot.getMeetingContent());
                if (value.isBlank()) {
                    return;
                }
                List<String> chunks = sectionChunker.splitTextIntoChunks(value, ViewLayoutSpec.SECTION_CHUNK_CHAR_LIMIT);
                for (int i = 0; i < chunks.size(); i++) {
                    String chunk = chunks.get(i);
                    blocks.add(DocumentSectionModel.builder()
                            .id("meetingContent-" + i)
                            .sectionKey("meetingContent")
                            .headingKey("meetingContent")
                            .text(chunk)
                            .chunkIndex(i)
                            .chunkTotal(chunks.size())
                            .estimatedHeightMm(estimateTextHeightMm(chunk, 24, 46, 6, 180))
                            .build());
                }
            }
            case "remarks" -> {
                String value = safe(snapshot.getRemarks());
                if (value.isBlank()) {
                    return;
                }
                List<String> chunks = sectionChunker.splitTextIntoChunks(value, ViewLayoutSpec.SECTION_CHUNK_CHAR_LIMIT);
                for (int i = 0; i < chunks.size(); i++) {
                    String chunk = chunks.get(i);
                    blocks.add(DocumentSectionModel.builder()
                            .id("remarks-" + i)
                            .sectionKey("remarks")
                            .headingKey("remarks")
                            .text(chunk)
                            .chunkIndex(i)
                            .chunkTotal(chunks.size())
                            .estimatedHeightMm(estimateTextHeightMm(chunk, 24, 46, 6, 180))
                            .build());
                }
            }
            case "decisions" -> {
                if (snapshot.getDecisions() == null || snapshot.getDecisions().isEmpty()) {
                    return;
                }
                int count = Math.max(1, snapshot.getDecisions().size());
                blocks.add(simpleBaseBlock(baseKey, baseKey, 24 + count * 10));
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

    private void appendScheduleBlocks(
            List<DocumentSectionModel> blocks,
            List<MinutesViewSnapshot.ScheduleSnapshot> schedules
    ) {
        int total = schedules.size();
        for (int i = 0; i < total; i++) {
            MinutesViewSnapshot.ScheduleSnapshot schedule = schedules.get(i);
            blocks.add(DocumentSectionModel.builder()
                    .id("schedules-" + i)
                    .sectionKey("schedules")
                    .headingKey("schedules")
                    .chunkIndex(i)
                    .chunkTotal(total)
                    .estimatedHeightMm(estimateScheduleHeightMm(schedule))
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

    private int estimateTextHeightMm(String text, int baseMm, int charsPerLine, int lineHeightMm, int maxMm) {
        String normalized = safe(text);
        if (normalized.isBlank()) {
            return baseMm;
        }
        int lines = (int) Math.ceil(normalized.length() / (double) charsPerLine);
        return Math.min(maxMm, baseMm + lines * lineHeightMm);
    }

    private int estimateScheduleHeightMm(MinutesViewSnapshot.ScheduleSnapshot schedule) {
        int titleHeight = estimateTextHeightMm(safe(schedule.getName()), 16, 34, 5, 40);
        int metadataCount = 0;
        if (schedule.getDueAt() != null) {
            metadataCount++;
        }
        if (!safe(schedule.getAssignee()).isBlank()) {
            metadataCount++;
        }
        int metadataHeight = metadataCount > 0 ? 10 : 0;
        return Math.min(60, titleHeight + metadataHeight + 8);
    }

    /**
     * persisted section order 토큰을 실제 렌더 섹션 키 목록으로 해석한다.
     *
     * <p>호출자/맥락: 섹션 블록 생성 시 출력 순서를 결정하기 위해 사용한다.
     *
     * <p>반환값: 중복 제거 및 기본 섹션 보강이 적용된 순서 목록
     *
     * <p>아주 친절한 설명: 사용자가 저장한 토큰은 별칭/한글/공백 차이가 있을 수 있다.
     * normalize + alias 매핑으로 이를 흡수해 동일한 섹션을 일관된 키로 정렬한다.
     *
     * @param snapshot 섹션 순서/커스텀 필드를 포함한 스냅샷
     * @return 최종 렌더 순서 목록
     */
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
