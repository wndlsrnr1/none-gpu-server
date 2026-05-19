package meetings.minutes.service.document.model;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Flow-document section rendered by DOCX and HWP without PDF page boundaries.
 */
@Getter
@Builder
public class DocumentFlowSection {
    private final String sectionKey;
    private final String headingKey;
    private final String text;
    private final List<String> decisions;
    private final List<MinutesViewSnapshot.ScheduleSnapshot> schedules;
}
