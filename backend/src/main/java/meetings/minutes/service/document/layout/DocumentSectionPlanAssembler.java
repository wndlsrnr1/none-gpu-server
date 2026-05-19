package meetings.minutes.service.document.layout;

import meetings.minutes.service.document.model.DocumentFlowSection;
import meetings.minutes.service.document.model.DocumentSectionPlan;
import meetings.minutes.service.document.model.MinutesViewSnapshot;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the ordered flow section plan used by editable document renderers.
 */
@Component
public class DocumentSectionPlanAssembler {

    public DocumentSectionPlan assemble(MinutesViewSnapshot snapshot) {
        List<DocumentFlowSection> sections = new ArrayList<>();
        List<String> orderedKeys = DocumentSectionOrderResolver.resolve(snapshot);
        Map<String, String> customFields = snapshot.getCustomFields() == null
                ? Map.of()
                : new LinkedHashMap<>(snapshot.getCustomFields());

        for (String key : orderedKeys) {
            if (DocumentSectionOrderResolver.SUPPORTED_BASE_SECTION_KEYS.contains(key)) {
                appendBaseSection(sections, key, snapshot);
                continue;
            }
            String customText = customFields.get(key);
            if (isBlank(customText)) {
                continue;
            }
            sections.add(DocumentFlowSection.builder()
                    .sectionKey("custom")
                    .headingKey(key)
                    .text(customText.trim())
                    .decisions(List.of())
                    .schedules(List.of())
                    .build());
        }

        return DocumentSectionPlan.builder()
                .sections(List.copyOf(sections))
                .build();
    }

    private void appendBaseSection(
            List<DocumentFlowSection> sections,
            String key,
            MinutesViewSnapshot snapshot
    ) {
        switch (key) {
            case "participants" -> appendParticipants(sections, snapshot);
            case "meetingOverview" -> appendTextSection(sections, key, snapshot.getMeetingOverview());
            case "summary" -> appendTextSection(sections, key, snapshot.getSummary());
            case "meetingContent" -> appendTextSection(sections, key, snapshot.getMeetingContent());
            case "remarks" -> appendTextSection(sections, key, snapshot.getRemarks());
            case "decisions" -> appendDecisions(sections, snapshot.getDecisions());
            case "schedules" -> appendSchedules(sections, snapshot.getSchedules());
            default -> {
            }
        }
    }

    private void appendParticipants(List<DocumentFlowSection> sections, MinutesViewSnapshot snapshot) {
        List<String> participants = visibleStrings(snapshot.getParticipants());
        if (participants.isEmpty()) {
            return;
        }
        sections.add(DocumentFlowSection.builder()
                .sectionKey("participants")
                .headingKey("participants")
                .text(String.join(", ", participants))
                .decisions(List.of())
                .schedules(List.of())
                .build());
    }

    private void appendTextSection(List<DocumentFlowSection> sections, String key, String text) {
        if (isBlank(text)) {
            return;
        }
        sections.add(DocumentFlowSection.builder()
                .sectionKey(key)
                .headingKey(key)
                .text(text.trim())
                .decisions(List.of())
                .schedules(List.of())
                .build());
    }

    private void appendDecisions(List<DocumentFlowSection> sections, List<String> decisions) {
        List<String> visibleDecisions = visibleStrings(decisions);
        if (visibleDecisions.isEmpty()) {
            return;
        }
        sections.add(DocumentFlowSection.builder()
                .sectionKey("decisions")
                .headingKey("decisions")
                .text("")
                .decisions(visibleDecisions)
                .schedules(List.of())
                .build());
    }

    private void appendSchedules(
            List<DocumentFlowSection> sections,
            List<MinutesViewSnapshot.ScheduleSnapshot> schedules
    ) {
        List<MinutesViewSnapshot.ScheduleSnapshot> visibleSchedules = schedules == null
                ? List.of()
                : schedules.stream()
                .filter(schedule -> schedule != null && !isBlank(schedule.getName()))
                .toList();
        if (visibleSchedules.isEmpty()) {
            return;
        }
        sections.add(DocumentFlowSection.builder()
                .sectionKey("schedules")
                .headingKey("schedules")
                .text("")
                .decisions(List.of())
                .schedules(visibleSchedules)
                .build());
    }

    private List<String> visibleStrings(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .filter(value -> !isBlank(value))
                .map(String::trim)
                .toList();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
