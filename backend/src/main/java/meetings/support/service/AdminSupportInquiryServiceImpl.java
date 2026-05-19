package meetings.support.service;

import lombok.RequiredArgsConstructor;
import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ResourceNotFoundException;
import meetings.support.entity.SupportInquiry;
import meetings.support.repository.SupportInquiryRepository;
import meetings.support.service.model.SupportInquiryAnswerRequestDto;
import meetings.support.service.model.SupportInquiryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AdminSupportInquiryServiceImpl implements AdminSupportInquiryService {

    private final SupportInquiryRepository supportInquiryRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<SupportInquiryDto> listInquiries(Pageable pageable) {
        Pageable effectivePageable = pageable;
        if (pageable.getSort().isUnsorted()) {
            effectivePageable = PageRequest.of(
                    pageable.getPageNumber(),
                    pageable.getPageSize(),
                    Sort.by(Sort.Direction.DESC, "createdAt"));
        }

        return supportInquiryRepository.findAll(effectivePageable)
                .map(SupportInquiryDto::of);
    }

    @Override
    @Transactional(readOnly = true)
    public SupportInquiryDto getInquiry(Long inquiryId) {
        SupportInquiry inquiry = supportInquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("SupportInquiry", inquiryId));
        return SupportInquiryDto.of(inquiry);
    }

    @Override
    @Transactional
    public SupportInquiryDto answerInquiry(Long adminUserId, Long inquiryId, SupportInquiryAnswerRequestDto request) {
        String answer = request.getAnswer() == null ? "" : request.getAnswer().trim();
        if (answer.isBlank()) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "answer must not be blank");
        }
        if (answer.length() > 5000) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "answer must be 5000 characters or less");
        }

        SupportInquiry inquiry = supportInquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("SupportInquiry", inquiryId));
        User adminUser = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", adminUserId));

        inquiry.answer(answer, adminUser, LocalDateTime.now());
        SupportInquiry savedInquiry = supportInquiryRepository.save(inquiry);
        return SupportInquiryDto.of(savedInquiry);
    }
}
