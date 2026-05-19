package meetings.minutes.service.document.layout;

import meetings.minutes.service.document.model.MinutesViewSnapshot;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Resolves the canonical document section order shared by fixed and flow renderers.
 */
final class DocumentSectionOrderResolver {

    static final List<String> DEFAULT_BASE_SECTION_KEYS = List.of(
            "participants", "summary", "decisions", "schedules", "meetingContent", "remarks");

    static final Set<String> SUPPORTED_BASE_SECTION_KEYS = Set.of(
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

    private DocumentSectionOrderResolver() {
    }

    static List<String> resolve(MinutesViewSnapshot snapshot) {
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

        return List.copyOf(resolved);
    }

    private static String normalizeToken(String token) {
        if (token == null) {
            return "";
        }
        return token.trim()
                .toLowerCase(Locale.ROOT)
                .replace(" ", "")
                .replace("_", "")
                .replace("-", "");
    }
}
