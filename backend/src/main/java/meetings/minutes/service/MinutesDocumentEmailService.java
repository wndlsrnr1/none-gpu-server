package meetings.minutes.service;

import meetings.accounts.entity.User;
import meetings.minutes.service.model.MinutesDocumentEmailSendResultDto;

import java.util.List;

/**
 * 회의록 문서 이메일 발송 유스케이스 서비스 계약.
 */
public interface MinutesDocumentEmailService {

    /**
     * minutesId 기준으로 PDF/DOCX/HWP 문서를 첨부해 수신자별 개별 메일을 발송한다.
     *
     * @param user 요청 사용자
     * @param minutesId 회의록 ID
     * @param recipients 수신자 이메일 목록
     * @return 수신자별 발송 결과
     */
    MinutesDocumentEmailSendResultDto sendByMinutesId(User user, Long minutesId, List<String> recipients);
}
