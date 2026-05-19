package meetings.minutes.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.accounts.repository.UserRepository;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.config.FileUploadConfig;
import meetings.minutes.client.model.AiMinutesResponse;
import meetings.minutes.client.model.MinutesGenerationResponse;
import meetings.minutes.entity.Minutes;
import meetings.minutes.repository.MinutesRepository;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.minutes.validator.MinutesValidator;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import meetings.storage.config.StoragePaths;
import meetings.storage.service.FileStorageService;
import meetings.template.entity.LogoPosition;
import meetings.template.service.TemplateService;
import meetings.template.service.model.TemplateDto;
import meetings.wallet.service.WalletCreditService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinutesPersistenceServiceDisplaySnapshotTest {

    @Mock
    private FileUploadConfig fileUploadConfig;

    @Mock
    private MinutesRepository minutesRepository;

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private TemplateService templateService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletCreditService walletCreditService;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private StoragePaths storagePaths;

    @Mock
    private MinutesValidator minutesValidator;

    @Mock
    private MinutesDocumentService minutesDocumentService;

    @InjectMocks
    private MinutesPersistenceService minutesPersistenceService;

    @Test
    @DisplayName("회의록 생성 - 템플릿 문서 표시 설정을 minutes 스냅샷으로 복사한다")
    void saveMinutes_CopiesTemplateDocumentDisplaySettings() {
        Long userId = 7L;
        Long sessionId = 30L;
        Long templateId = 90L;
        LocalDateTime meetingAt = LocalDateTime.of(2026, 5, 15, 10, 0);

        Company company = Company.builder().name("플레이콘").build();
        company.setId(9L);

        User user = User.builder()
                .email("owner@playcon.co.kr")
                .username("주인국")
                .password("pw")
                .build();
        user.setId(userId);

        Session session = Session.builder()
                .company(company)
                .createdBy(user)
                .build();
        session.setId(sessionId);

        TemplateDto templateDto = TemplateDto.builder()
                .id(templateId)
                .name("검색 플랫폼 회의")
                .departmentName("개발팀")
                .logPosition(LogoPosition.TOP_CENTER)
                .companyHeaderCenterText("플레이콘 회의 기록 문서")
                .documentSeparatorStyle(DocumentSeparatorStyle.DASH_DOT_DOT)
                .useAuthor(true)
                .orders(List.of("참석자"))
                .build();

        AiMinutesResponse parsed = AiMinutesResponse.builder()
                .title("검색 플랫폼 및 AI 서비스 활용 경험 및 사용성 비교 논의")
                .summary("검색 플랫폼 비교")
                .participants(List.of("표현준", "김유럽"))
                .build();
        MinutesGenerationResponse aiResponse = MinutesGenerationResponse.builder()
                .parsed(true)
                .parsedResponse(parsed)
                .rawContent("raw")
                .build();

        when(sessionRepository.getReferenceById(sessionId)).thenReturn(session);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(templateService.retrieve(userId, templateId)).thenReturn(templateDto);
        when(minutesValidator.validateSectionOrders(templateDto.getOrders())).thenReturn(List.of("참석자"));
        when(minutesRepository.save(any(Minutes.class))).thenAnswer(invocation -> {
            Minutes minutes = invocation.getArgument(0);
            minutes.setId(401L);
            return minutes;
        });
        doNothing().when(walletCreditService).deductCreditForSession(sessionId, company.getId());
        when(minutesDocumentService.putAllByMinutesId(user, 401L)).thenReturn(List.of());

        MinutesResultDto result = minutesPersistenceService.saveMinutes(
                userId,
                sessionId,
                meetingAt,
                "전사 본문",
                templateId,
                aiResponse
        );

        ArgumentCaptor<Minutes> minutesCaptor = ArgumentCaptor.forClass(Minutes.class);
        verify(minutesRepository).save(minutesCaptor.capture());
        Minutes savedMinutes = minutesCaptor.getValue();

        assertThat(savedMinutes.getCompanyHeaderCenterText()).isEqualTo("플레이콘 회의 기록 문서");
        assertThat(savedMinutes.getDocumentSeparatorStyle()).isEqualTo(DocumentSeparatorStyle.DASH_DOT_DOT);
        assertThat(result.getCompanyHeaderCenterText()).isEqualTo("플레이콘 회의 기록 문서");
        assertThat(result.getDocumentSeparatorStyle()).isEqualTo(DocumentSeparatorStyle.DASH_DOT_DOT);
    }
}
