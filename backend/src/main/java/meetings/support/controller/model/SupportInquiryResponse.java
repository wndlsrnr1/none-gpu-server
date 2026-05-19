package meetings.support.controller.model;

import lombok.Builder;
import lombok.Getter;
import meetings.support.entity.SupportInquiryStatus;
import meetings.support.service.model.SupportInquiryDto;

import java.time.LocalDateTime;

@Getter
@Builder
public class SupportInquiryResponse {

    private final Long id;
    private final String title;
    private final String content;
    private final LocalDateTime createdAt;
    private final SupportInquiryStatus status;
    private final String answer;

    public static SupportInquiryResponse of(SupportInquiryDto dto) {
        return SupportInquiryResponse.builder()
                .id(dto.getId())
                .title(dto.getTitle())
                .content(dto.getContent())
                .createdAt(dto.getCreatedAt())
                .status(dto.getStatus())
                .answer(dto.getAnswer())
                .build();
    }
}
