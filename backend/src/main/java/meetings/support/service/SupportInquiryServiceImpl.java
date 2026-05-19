package meetings.support.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ResourceNotFoundException;
import meetings.support.entity.SupportInquiry;
import meetings.support.repository.SupportInquiryRepository;
import meetings.support.service.model.SupportInquiryCreateRequestDto;
import meetings.support.service.model.SupportInquiryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SupportInquiryServiceImpl implements SupportInquiryService {

    private final SupportInquiryRepository supportInquiryRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<SupportInquiryDto> listMyInquiries(Long userId, Pageable pageable) {
        Pageable effectivePageable = pageable;
        if (pageable.getSort().isUnsorted()) {
            effectivePageable = PageRequest.of(
                    pageable.getPageNumber(),
                    pageable.getPageSize(),
                    Sort.by(Sort.Direction.DESC, "createdAt"));
        }

        return supportInquiryRepository.findByUserId(userId, effectivePageable)
                .map(SupportInquiryDto::of);
    }

    @Override
    @Transactional(readOnly = true)
    public SupportInquiryDto getMyInquiry(Long userId, Long inquiryId) {
        SupportInquiry inquiry = supportInquiryRepository.findByIdAndUserId(inquiryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("SupportInquiry", inquiryId));
        return SupportInquiryDto.of(inquiry);
    }

    @Override
    @Transactional
    public SupportInquiryDto createInquiry(Long userId, SupportInquiryCreateRequestDto request) {
        String title = request.getTitle() == null ? "" : request.getTitle().trim();
        if (title.isBlank()) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "title must not be blank");
        }
        if (title.length() > 120) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "title must be 120 characters or less");
        }

        String content = request.getContent() == null ? "" : request.getContent().trim();
        if (content.isBlank()) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "content must not be blank");
        }
        if (content.length() > 5000) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "content must be 5000 characters or less");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        SupportInquiry inquiry = SupportInquiry.create(user, title, content);
        SupportInquiry savedInquiry = supportInquiryRepository.save(inquiry);
        return SupportInquiryDto.of(savedInquiry);
    }
}
