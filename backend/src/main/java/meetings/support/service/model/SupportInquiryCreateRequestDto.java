package meetings.support.service.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class SupportInquiryCreateRequestDto {

    private final String title;
    private final String content;
}
