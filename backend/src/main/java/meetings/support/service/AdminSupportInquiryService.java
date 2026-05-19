package meetings.support.service;

import meetings.support.service.model.SupportInquiryAnswerRequestDto;
import meetings.support.service.model.SupportInquiryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AdminSupportInquiryService {

    Page<SupportInquiryDto> listInquiries(Pageable pageable);

    SupportInquiryDto getInquiry(Long inquiryId);

    SupportInquiryDto answerInquiry(Long adminUserId, Long inquiryId, SupportInquiryAnswerRequestDto request);
}
