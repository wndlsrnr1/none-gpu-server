package meetings.support.service;

import meetings.support.service.model.SupportInquiryCreateRequestDto;
import meetings.support.service.model.SupportInquiryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SupportInquiryService {

    Page<SupportInquiryDto> listMyInquiries(Long userId, Pageable pageable);

    SupportInquiryDto getMyInquiry(Long userId, Long inquiryId);

    SupportInquiryDto createInquiry(Long userId, SupportInquiryCreateRequestDto request);
}
