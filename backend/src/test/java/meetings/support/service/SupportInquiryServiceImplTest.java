package meetings.support.service;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.UserRepository;
import meetings.common.exception.ClientException;
import meetings.common.exception.ResourceNotFoundException;
import meetings.support.entity.SupportInquiry;
import meetings.support.entity.SupportInquiryStatus;
import meetings.support.repository.SupportInquiryRepository;
import meetings.support.service.model.SupportInquiryCreateRequestDto;
import meetings.support.service.model.SupportInquiryDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SupportInquiryServiceImplTest {

    @Mock
    private SupportInquiryRepository supportInquiryRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SupportInquiryServiceImpl supportInquiryService;

    private Long userId;
    private User user;

    @BeforeEach
    void setUp() {
        userId = 1L;
        user = User.builder()
                .email("user@example.com")
                .username("User")
                .password("encoded")
                .type(UserType.USER)
                .isActive(true)
                .build();
        user.setId(userId);
    }

    @Test
    void createInquiry_savesPendingInquiryWithTrimmedTitleAndContent() {
        SupportInquiryCreateRequestDto request = new SupportInquiryCreateRequestDto("  문의 제목  ", "  문의 내용  ");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(supportInquiryRepository.save(any(SupportInquiry.class))).thenAnswer(invocation -> {
            SupportInquiry inquiry = invocation.getArgument(0);
            inquiry.setId(10L);
            inquiry.setCreatedAt(LocalDateTime.of(2026, 4, 27, 10, 0));
            return inquiry;
        });

        SupportInquiryDto result = supportInquiryService.createInquiry(userId, request);

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getTitle()).isEqualTo("문의 제목");
        assertThat(result.getContent()).isEqualTo("문의 내용");
        assertThat(result.getStatus()).isEqualTo(SupportInquiryStatus.PENDING);
        assertThat(result.getAnswer()).isNull();

        ArgumentCaptor<SupportInquiry> captor = ArgumentCaptor.forClass(SupportInquiry.class);
        verify(supportInquiryRepository).save(captor.capture());
        assertThat(captor.getValue().getUser().getId()).isEqualTo(userId);
        assertThat(captor.getValue().getStatus()).isEqualTo(SupportInquiryStatus.PENDING);
    }

    @Test
    void listMyInquiries_returnsOnlyAuthenticatedUsersInquiriesInLatestOrder() {
        Pageable pageable = PageRequest.of(0, 20);
        SupportInquiry inquiry = SupportInquiry.create(user, "문의 제목", "문의 내용");
        inquiry.setId(10L);
        inquiry.setCreatedAt(LocalDateTime.of(2026, 4, 27, 10, 0));
        Page<SupportInquiry> page = new PageImpl<>(List.of(inquiry), pageable, 1);

        when(supportInquiryRepository.findByUserId(
                userId,
                PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt"))))
                .thenReturn(page);

        Page<SupportInquiryDto> result = supportInquiryService.listMyInquiries(userId, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo(10L);
        verify(supportInquiryRepository).findByUserId(
                userId,
                PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @Test
    void getMyInquiry_throwsNotFoundWhenInquiryBelongsToAnotherUser() {
        Long inquiryId = 99L;
        when(supportInquiryRepository.findByIdAndUserId(inquiryId, userId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> supportInquiryService.getMyInquiry(userId, inquiryId));

        assertThat(exception.getMessage()).contains("SupportInquiry not found");
    }

    @Test
    void createInquiry_rejectsBlankTitle() {
        SupportInquiryCreateRequestDto request = new SupportInquiryCreateRequestDto("   ", "문의 내용");

        ClientException exception = assertThrows(
                ClientException.class,
                () -> supportInquiryService.createInquiry(userId, request));

        assertThat(exception.getMessage()).contains("title must not be blank");
    }
}
