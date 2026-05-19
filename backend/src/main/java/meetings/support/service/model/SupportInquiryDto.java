package meetings.support.service.model;

import lombok.Builder;
import lombok.Getter;
import meetings.accounts.entity.User;
import meetings.support.entity.SupportInquiry;
import meetings.support.entity.SupportInquiryStatus;

import java.time.LocalDateTime;

@Getter
@Builder
public class SupportInquiryDto {

    private final Long id;
    private final Long userId;
    private final String userEmail;
    private final String title;
    private final String content;
    private final SupportInquiryStatus status;
    private final String answer;
    private final Long answeredByUserId;
    private final LocalDateTime answeredAt;
    private final LocalDateTime createdAt;

    public static SupportInquiryDto of(SupportInquiry inquiry) {
        User answeredBy = inquiry.getAnsweredBy();
        Long answeredByUserId = answeredBy == null ? null : answeredBy.getId();

        return SupportInquiryDto.builder()
                .id(inquiry.getId())
                .userId(inquiry.getUser().getId())
                .userEmail(inquiry.getUser().getEmail())
                .title(inquiry.getTitle())
                .content(inquiry.getContent())
                .status(inquiry.getStatus())
                .answer(inquiry.getAnswer())
                .answeredByUserId(answeredByUserId)
                .answeredAt(inquiry.getAnsweredAt())
                .createdAt(inquiry.getCreatedAt())
                .build();
    }
}
