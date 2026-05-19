package meetings.support.service;

import meetings.accounts.entity.User;
import meetings.accounts.entity.UserType;
import meetings.accounts.repository.UserRepository;
import meetings.support.entity.SupportInquiry;
import meetings.support.entity.SupportInquiryStatus;
import meetings.support.repository.SupportInquiryRepository;
import meetings.support.service.model.SupportInquiryAnswerRequestDto;
import meetings.support.service.model.SupportInquiryDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminSupportInquiryServiceImplTest {

    @Mock
    private SupportInquiryRepository supportInquiryRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdminSupportInquiryServiceImpl adminSupportInquiryService;

    private Long inquiryId;
    private Long adminUserId;
    private User user;
    private User adminUser;

    @BeforeEach
    void setUp() {
        inquiryId = 10L;
        adminUserId = 99L;

        user = User.builder()
                .email("user@example.com")
                .username("User")
                .password("encoded")
                .type(UserType.USER)
                .isActive(true)
                .build();
        user.setId(1L);

        adminUser = User.builder()
                .email("admin@example.com")
                .username("Admin")
                .password("encoded")
                .type(UserType.ADMIN)
                .isActive(true)
                .build();
        adminUser.setId(adminUserId);
    }

    @Test
    void answerInquiry_marksInquiryAnsweredWithAdminAndTrimmedAnswer() {
        SupportInquiry inquiry = SupportInquiry.create(user, "문의 제목", "문의 내용");
        inquiry.setId(inquiryId);
        inquiry.setCreatedAt(LocalDateTime.of(2026, 4, 27, 10, 0));

        when(supportInquiryRepository.findById(inquiryId)).thenReturn(Optional.of(inquiry));
        when(userRepository.findById(adminUserId)).thenReturn(Optional.of(adminUser));
        when(supportInquiryRepository.save(any(SupportInquiry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SupportInquiryDto result = adminSupportInquiryService.answerInquiry(
                adminUserId,
                inquiryId,
                new SupportInquiryAnswerRequestDto("  답변 내용  "));

        assertThat(result.getStatus()).isEqualTo(SupportInquiryStatus.ANSWERED);
        assertThat(result.getAnswer()).isEqualTo("답변 내용");
        assertThat(result.getAnsweredByUserId()).isEqualTo(adminUserId);
        assertThat(result.getAnsweredAt()).isNotNull();
    }
}
