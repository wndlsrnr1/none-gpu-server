package meetings.minutes.service.document.model;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Ordered flow-document section plan for editable DOCX and HWP output.
 */
@Getter
@Builder
public class DocumentSectionPlan {
    private final List<DocumentFlowSection> sections;
}
