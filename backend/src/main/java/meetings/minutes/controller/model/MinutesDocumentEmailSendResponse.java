package meetings.minutes.controller.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import meetings.minutes.service.model.MinutesDocumentEmailSendResultDto;

import java.util.List;

/**
 * 회의록 문서 이메일 발송 결과 응답 DTO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MinutesDocumentEmailSendResponse {

    private List<String> requestedRecipients;
    private List<String> sentRecipients;
    private List<String> failedRecipients;
    private int requestedCount;
    private int sentCount;
    private int failedCount;

    public static MinutesDocumentEmailSendResponse of(MinutesDocumentEmailSendResultDto dto) {
        return MinutesDocumentEmailSendResponse.builder()
                .requestedRecipients(dto.getRequestedRecipients())
                .sentRecipients(dto.getSentRecipients())
                .failedRecipients(dto.getFailedRecipients())
                .requestedCount(dto.getRequestedCount())
                .sentCount(dto.getSentCount())
                .failedCount(dto.getFailedCount())
                .build();
    }
}
