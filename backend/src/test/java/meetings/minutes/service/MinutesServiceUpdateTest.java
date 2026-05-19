package meetings.minutes.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.accounts.service.MembershipQueryService;
import meetings.common.exception.ResourceNotFoundException;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.MinutesSchedule;
import meetings.minutes.repository.MinutesRepository;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.minutes.service.model.MinutesUpdateRequestDto;
import meetings.minutes.service.model.ScheduleUpdateRequestDto;
import meetings.session.entity.Session;
import meetings.session.repository.SessionRepository;
import meetings.stt.service.SttService;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.FileLifecycleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MinutesServiceUpdateTest {

        @Mock
        private MinutesRepository minutesRepository;

        @Mock
        private SessionRepository sessionRepository;

        @Mock
        private SttService sttService;

        @Mock
        private MinutesPromptService minutesPromptService;

        @Mock
        private VendorConfigService vendorConfigService;

        @Mock
        private meetings.template.service.TemplateQueryService templateQueryService;

        @Mock
        private MinutesAiService minutesAiService;

        @Mock
        private ObjectMapper objectMapper;

        @Mock
        private MinutesDocumentService minutesDocumentService;

        @Mock
        private MembershipQueryService membershipQueryService;

        @Mock
        private FileLifecycleService fileLifecycleService;

        @Mock
        private FileStorageService fileStorageService;

        @InjectMocks
        private MinutesServiceImpl minutesService;

        private User user;
        private User otherUser;
        private Minutes minutes;
        private Long minutesId = 1L;

        @BeforeEach
        void setUp() {
                user = User.builder()
                                .email("user@example.com")
                                .username("Test User")
                                .build();
                ReflectionTestUtils.setField(user, "id", 1L);

                otherUser = User.builder()
                                .email("other@example.com")
                                .username("Other User")
                                .build();
                ReflectionTestUtils.setField(otherUser, "id", 2L);

                Company company = Company.builder().name("Core Company").build();
                ReflectionTestUtils.setField(company, "id", 100L);

                Session session = Session.builder()
                                .company(company)
                                .build();
                ReflectionTestUtils.setField(session, "id", 1L);

                minutes = Minutes.builder()
                                .session(session)
                                .createdBy(user)
                                .title("Original Title")
                                .summary("Original Summary")
                                .fullContent("Original Content")
                                .templateName("Original Template")
                                .meetingAt(LocalDateTime.of(2023, 1, 1, 10, 0))
                                .departmentName("Dev Team")
                                .logPosition("TOP_LEFT")
                                .author("Test User")
                                .meetingOverview("Original Overview")
                                .remarks("Original Remarks")
                                .participantsJson(new ArrayList<>(List.of("A", "B")))
                                .decisionsJson(new ArrayList<>(List.of("Decision 1")))
                                .build();
                ReflectionTestUtils.setField(minutes, "id", minutesId);

                // Add a schedule
                MinutesSchedule schedule = MinutesSchedule.builder()
                                .name("Task 1")
                                .build();
                minutes.addSchedule(schedule);

                lenient().when(membershipQueryService.getCompanyIdFromUser(1L)).thenReturn(100L);
                lenient().when(membershipQueryService.getCompanyIdFromUser(2L)).thenReturn(100L);
        }

        @Test
        @DisplayName("Get Minutes: Deleted logo file is not exposed")
        void getMinutes_DeletedLogoFile_NotExposed() {
                // Given
                Long logoFileId = 333L;
                minutes.setLogoFileId(logoFileId);
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));
                when(fileLifecycleService.findAvailableFile(logoFileId))
                                .thenReturn(Optional.empty());

                // When
                MinutesResultDto result = minutesService.getMinutes(user, minutesId);

                // Then
                assertThat(result.getLogoFileUrl()).isNull();
                verify(fileStorageService, never()).getMediaUrl(any());
        }

        @Test
        @DisplayName("Partial Update: Update single field (Title)")
        void updateMinutes_SingleField() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder()
                                .title("Updated Title")
                                .build();

                // When
                MinutesResultDto result = minutesService.updateMinutes(user, minutesId, request);

                // Then
                assertThat(minutes.getTitle()).isEqualTo("Updated Title");
                assertThat(minutes.getSummary()).isEqualTo("Original Summary"); // Unchanged
                verify(minutesDocumentService).putAllByMinutesId(user, minutesId);
        }

        @Test
        @DisplayName("Partial Update: Update multiple fields")
        void updateMinutes_MultipleFields() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder()
                                .title("Updated Title")
                                .summary("Updated Summary")
                                .participants(List.of("C", "D"))
                                .build();

                // When
                minutesService.updateMinutes(user, minutesId, request);

                // Then
                assertThat(minutes.getTitle()).isEqualTo("Updated Title");
                assertThat(minutes.getSummary()).isEqualTo("Updated Summary");
                assertThat(minutes.getParticipantsJson()).containsExactly("C", "D");
                assertThat(minutes.getFullContent()).isEqualTo("Original Content"); // Unchanged
                verify(minutesDocumentService).putAllByMinutesId(user, minutesId);
        }

        @Test
        @DisplayName("비고는 커스텀 필드가 아니라 기본 필드로 수정된다")
        void updateMinutes_UpdatesRemarksAsBasicField() {
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));

                ObjectMapper realMapper = new ObjectMapper();
                ObjectNode customFields = realMapper.createObjectNode();
                customFields.put("비고", "커스텀 비고가 아님");

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder()
                                .remarks("회의 종료 후 별도 공유 필요")
                                .additionalFieldsJson(customFields)
                                .build();

                MinutesResultDto result = minutesService.updateMinutes(user, minutesId, request);

                assertThat(minutes.getRemarks()).isEqualTo("회의 종료 후 별도 공유 필요");
                assertThat(result.getRemarks()).isEqualTo("회의 종료 후 별도 공유 필요");
                assertThat(minutes.getAdditionalFieldsJson()).isEqualTo(customFields);
                verify(minutesDocumentService).putAllByMinutesId(user, minutesId);
        }

        @Test
        @DisplayName("문서 중앙 문구와 구분선 스타일을 수정한다")
        void updateMinutes_UpdatesDocumentDisplaySettings() {
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder()
                                .companyHeaderCenterText("플레이콘 회의 기록 문서")
                                .documentSeparatorStyle(DocumentSeparatorStyle.valueOf("DASH_DOT_DOT"))
                                .build();

                MinutesResultDto result = minutesService.updateMinutes(user, minutesId, request);

                assertThat(minutes.getCompanyHeaderCenterText()).isEqualTo("플레이콘 회의 기록 문서");
                assertThat(minutes.getDocumentSeparatorStyle()).isEqualTo(DocumentSeparatorStyle.valueOf("DASH_DOT_DOT"));
                assertThat(result.getCompanyHeaderCenterText()).isEqualTo("플레이콘 회의 기록 문서");
                assertThat(result.getDocumentSeparatorStyle()).isEqualTo(DocumentSeparatorStyle.valueOf("DASH_DOT_DOT"));
                verify(minutesDocumentService).putAllByMinutesId(user, minutesId);
        }

        @Test
        @DisplayName("Null fields should be ignored")
        void updateMinutes_IgnoreNullFields() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder()
                                .title(null)
                                .summary(null)
                                .build();

                // When
                minutesService.updateMinutes(user, minutesId, request);

                // Then
                assertThat(minutes.getTitle()).isEqualTo("Original Title");
                assertThat(minutes.getSummary()).isEqualTo("Original Summary");
        }

        @Test
        @DisplayName("Empty/Blank strings should be ignored")
        void updateMinutes_IgnoreEmptyStrings() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder()
                                .title("")
                                .summary("   ")
                                .build();

                // When
                minutesService.updateMinutes(user, minutesId, request);

                // Then
                assertThat(minutes.getTitle()).isEqualTo("Original Title");
                assertThat(minutes.getSummary()).isEqualTo("Original Summary");
        }

        @Test
        @DisplayName("Empty lists should be ignored")
        void updateMinutes_IgnoreEmptyLists() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder()
                                .participants(List.of())
                                .decisions(List.of())
                                .build();

                // When
                minutesService.updateMinutes(user, minutesId, request);

                // Then
                assertThat(minutes.getParticipantsJson()).containsExactly("A", "B");
                assertThat(minutes.getDecisionsJson()).containsExactly("Decision 1");
        }

        @Test
        @DisplayName("Custom Fields: Overwrite existing")
        void updateMinutes_CustomFields_Overwrite() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));

                ObjectMapper realMapper = new ObjectMapper();
                ObjectNode newCustomFields = realMapper.createObjectNode();
                newCustomFields.put("NewKey", "NewValue");

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder()
                                .additionalFieldsJson(newCustomFields)
                                .build();

                // When
                minutesService.updateMinutes(user, minutesId, request);

                // Then
                assertThat(minutes.getAdditionalFieldsJson()).isEqualTo(newCustomFields);
        }

        @Test
        @DisplayName("Custom Fields: Empty JSON object ignored")
        void updateMinutes_CustomFields_IgnoreEmpty() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));

                ObjectMapper realMapper = new ObjectMapper();
                ObjectNode emptyNode = realMapper.createObjectNode();

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder()
                                .additionalFieldsJson(emptyNode)
                                .build();

                // When
                minutesService.updateMinutes(user, minutesId, request);

                // Then (Assuming original had no custom fields or checking logic)
                // Since we didn't set custom fields in setup, let's verify it remains null or
                // unchanged
                assertThat(minutes.getAdditionalFieldsJson()).isNull();
        }

        @Test
        @DisplayName("Schedules: Replace All strategy")
        void updateMinutes_Schedules_ReplaceAll() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));

                ScheduleUpdateRequestDto newSchedule = ScheduleUpdateRequestDto.builder()
                                .name("New Task")
                                .build();

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder()
                                .schedules(List.of(newSchedule))
                                .build();

                // When
                minutesService.updateMinutes(user, minutesId, request);

                // Then
                assertThat(minutes.getSchedules()).hasSize(1);
                assertThat(minutes.getSchedules().get(0).getName()).isEqualTo("New Task");
        }

        @Test
        @DisplayName("Schedules: Clear all if empty list provided (Actually, empty list usually means ignore, but for schedules replacement logic check implementation)")
        void updateMinutes_Schedules_Clear() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));

                // In MinutesServiceImpl, we check if(request.getSchedules() != null).
                // If list is empty, loop won't run, but clear() WILL run.
                // So passing empty list should clear schedules.

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder()
                                .schedules(List.of())
                                .build();

                // When
                minutesService.updateMinutes(user, minutesId, request);

                // Then
                assertThat(minutes.getSchedules()).isEmpty();
                verify(minutesDocumentService).putAllByMinutesId(user, minutesId);
        }

        @Test
        @DisplayName("Same company member can update minutes even when not creator")
        void updateMinutes_AllowsSameCompanyMember() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder()
                                .title("Updated by Company Member")
                                .build();

                // When
                minutesService.updateMinutes(otherUser, minutesId, request);

                // Then
                assertThat(minutes.getTitle()).isEqualTo("Updated by Company Member");
                verify(minutesDocumentService).putAllByMinutesId(otherUser, minutesId);
        }

        @Test
        @DisplayName("Minutes not found")
        void updateMinutes_NotFound() {
                // Given
                when(minutesRepository.findById(999L)).thenReturn(Optional.empty());

                MinutesUpdateRequestDto request = MinutesUpdateRequestDto.builder().build();

                // When & Then
                assertThrows(ResourceNotFoundException.class, () -> minutesService.updateMinutes(user, 999L, request));
                verify(minutesDocumentService, never()).putAllByMinutesId(any(), any());
        }
}
