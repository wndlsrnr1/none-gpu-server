package meetings.minutes.service.model;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * 회의록 문서 이메일 발송 결과를 전달하는 서비스 DTO.
 */
@Getter
@Builder
public class MinutesDocumentEmailSendResultDto {

    private final List<String> requestedRecipients;
    private final List<String> sentRecipients;
    private final List<String> failedRecipients;

    public int getRequestedCount() {
        return requestedRecipients == null ? 0 : requestedRecipients.size();
    }

    public int getSentCount() {
        return sentRecipients == null ? 0 : sentRecipients.size();
    }

    public int getFailedCount() {
        return failedRecipients == null ? 0 : failedRecipients.size();
    }
}
