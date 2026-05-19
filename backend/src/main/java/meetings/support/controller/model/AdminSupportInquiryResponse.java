package meetings.support.controller.model;

import lombok.Builder;
import lombok.Getter;
import meetings.support.entity.SupportInquiryStatus;
import meetings.support.service.model.SupportInquiryDto;

import java.time.LocalDateTime;

@Getter
@Builder
public class AdminSupportInquiryResponse {

    private final Long id;
    private final Long userId;
    private final String userEmail;
    private final String title;
    private final String content;
    private final LocalDateTime createdAt;
    private final SupportInquiryStatus status;
    private final String answer;
    private final Long answeredByUserId;
    private final LocalDateTime answeredAt;

    public static AdminSupportInquiryResponse of(SupportInquiryDto dto) {
        return AdminSupportInquiryResponse.builder()
                .id(dto.getId())
                .userId(dto.getUserId())
                .userEmail(dto.getUserEmail())
                .title(dto.getTitle())
                .content(dto.getContent())
                .createdAt(dto.getCreatedAt())
                .status(dto.getStatus())
                .answer(dto.getAnswer())
                .answeredByUserId(dto.getAnsweredByUserId())
                .answeredAt(dto.getAnsweredAt())
                .build();
    }
}
