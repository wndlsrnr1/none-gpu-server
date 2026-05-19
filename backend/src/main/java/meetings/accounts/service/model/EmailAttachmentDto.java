package meetings.accounts.service.model;

import lombok.Builder;
import lombok.Getter;

/**
 * 이메일 첨부 파일 전달 DTO.
 */
@Getter
@Builder
public class EmailAttachmentDto {
    private final String fileName;
    private final String contentType;
    private final byte[] content;
}
