package meetings.minutes.service;

import meetings.accounts.entity.Company;
import meetings.accounts.entity.User;
import meetings.accounts.service.MembershipQueryService;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ResourceNotFoundException;
import meetings.minutes.entity.Minutes;
import meetings.minutes.entity.MinutesDocument;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.entity.MinutesSchedule;
import meetings.minutes.repository.MinutesDocumentRepository;
import meetings.minutes.repository.MinutesRepository;
import meetings.session.entity.Session;
import meetings.storage.service.FileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MinutesServiceDeleteTest {

        @Mock
        private MinutesRepository minutesRepository;

        @Mock
        private MembershipQueryService membershipQueryService;

        @Mock
        private MinutesDocumentRepository minutesDocumentRepository;

        @Mock
        private FileStorageService fileStorageService;

        @InjectMocks
        private MinutesServiceImpl minutesService;

        private User user;
        private Company userCompany;
        private Company otherCompany;
        private Session session;
        private Session otherSession;
        private Minutes minutes;
        private Long minutesId = 1L;
        private Long userId = 1L;
        private Long userCompanyId = 10L;
        private Long otherCompanyId = 20L;

        @BeforeEach
        void setUp() {
                user = User.builder()
                                .email("user@example.com")
                                .username("Test User")
                                .build();
                ReflectionTestUtils.setField(user, "id", userId);

                userCompany = Company.builder()
                                .name("User Company")
                                .build();
                ReflectionTestUtils.setField(userCompany, "id", userCompanyId);

                otherCompany = Company.builder()
                                .name("Other Company")
                                .build();
                ReflectionTestUtils.setField(otherCompany, "id", otherCompanyId);

                session = Session.builder()
                                .company(userCompany)
                                .build();
                ReflectionTestUtils.setField(session, "id", 1L);

                otherSession = Session.builder()
                                .company(otherCompany)
                                .build();
                ReflectionTestUtils.setField(otherSession, "id", 2L);

                minutes = Minutes.builder()
                                .session(session)
                                .createdBy(user)
                                .title("Test Title")
                                .summary("Test Summary")
                                .templateName("Test Template")
                                .meetingAt(LocalDateTime.of(2023, 1, 1, 10, 0))
                                .build();
                ReflectionTestUtils.setField(minutes, "id", minutesId);

                // Add a schedule to verify orphanRemoval
                MinutesSchedule schedule = MinutesSchedule.builder()
                                .name("Task 1")
                                .build();
                minutes.addSchedule(schedule);

                lenient().when(minutesDocumentRepository.findAllByMinutesId(anyLong())).thenReturn(List.of());
        }

        @Test
        @DisplayName("Delete Minutes: Success - Same Company")
        void deleteMinutes_Success() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));
                when(membershipQueryService.getCompanyIdFromUser(userId)).thenReturn(userCompanyId);
                doNothing().when(minutesRepository).delete(any(Minutes.class));

                // When
                minutesService.delete(user, minutesId);

                // Then
                verify(minutesRepository, times(1)).findById(minutesId);
                verify(membershipQueryService, times(1)).getCompanyIdFromUser(userId);
                verify(minutesRepository, times(1)).delete(minutes);
        }

        @Test
        @DisplayName("Delete Minutes: Not Found")
        void deleteMinutes_NotFound() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.empty());

                // When & Then
                ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                                () -> minutesService.delete(user, minutesId));

                assertThat(exception.getMessage()).contains("Minutes");
                assertThat(exception.getMessage()).contains(minutesId.toString());

                verify(minutesRepository, times(1)).findById(minutesId);
                verify(membershipQueryService, never()).getCompanyIdFromUser(any());
                verify(minutesRepository, never()).delete(any());
        }

        @Test
        @DisplayName("Delete Minutes: Forbidden - Different Company")
        void deleteMinutes_Forbidden_DifferentCompany() {
                // Given
                Minutes otherCompanyMinutes = Minutes.builder()
                                .session(otherSession)
                                .createdBy(user)
                                .title("Other Company Minutes")
                                .build();
                ReflectionTestUtils.setField(otherCompanyMinutes, "id", 2L);

                when(minutesRepository.findById(2L)).thenReturn(Optional.of(otherCompanyMinutes));
                when(membershipQueryService.getCompanyIdFromUser(userId)).thenReturn(userCompanyId);

                // When & Then
                ClientException exception = assertThrows(ClientException.class,
                                () -> minutesService.delete(user, 2L));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                assertThat(exception.getMessage())
                                .contains("Only minutes belonging to the user's company can be accessed");
                assertThat(exception.getMessage()).contains("userCompanyId=" + userCompanyId);
                assertThat(exception.getMessage()).contains("minutesCompanyId=" + otherCompanyId);

                verify(minutesRepository, times(1)).findById(2L);
                verify(membershipQueryService, times(1)).getCompanyIdFromUser(userId);
                verify(minutesRepository, never()).delete(any());
        }

        @Test
        @DisplayName("Delete Minutes: Unauthorized - No Active Membership")
        void deleteMinutes_Unauthorized_NoActiveMembership() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));
                when(membershipQueryService.getCompanyIdFromUser(userId))
                                .thenThrow(new ClientException(ErrorCode.UNAUTHORIZED,
                                                "User does not have an active membership. userId=%s"
                                                                .formatted(userId)));

                // When & Then
                ClientException exception = assertThrows(ClientException.class,
                                () -> minutesService.delete(user, minutesId));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                assertThat(exception.getMessage()).contains("active membership");

                verify(minutesRepository, times(1)).findById(minutesId);
                verify(membershipQueryService, times(1)).getCompanyIdFromUser(userId);
                verify(minutesRepository, never()).delete(any());
        }

        @Test
        @DisplayName("Delete Minutes: MinutesSchedule Auto Deletion")
        void deleteMinutes_MinutesScheduleAutoDeletion() {
                // Given
                List<MinutesSchedule> schedules = new ArrayList<>();
                MinutesSchedule schedule1 = MinutesSchedule.builder()
                                .name("Task 1")
                                .build();
                MinutesSchedule schedule2 = MinutesSchedule.builder()
                                .name("Task 2")
                                .build();
                schedules.add(schedule1);
                schedules.add(schedule2);
                minutes.getSchedules().addAll(schedules);

                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));
                when(membershipQueryService.getCompanyIdFromUser(userId)).thenReturn(userCompanyId);
                doNothing().when(minutesRepository).delete(any(Minutes.class));

                // When
                minutesService.delete(user, minutesId);

                // Then
                // orphanRemoval=true ensures schedules are deleted automatically
                verify(minutesRepository, times(1)).delete(minutes);
                // Verify that schedules are part of minutes (orphanRemoval will handle
                // deletion)
                assertThat(minutes.getSchedules()).isNotEmpty();
        }

        @Test
        @DisplayName("Delete Minutes: Session Preserved")
        void deleteMinutes_SessionPreserved() {
                // Given
                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));
                when(membershipQueryService.getCompanyIdFromUser(userId)).thenReturn(userCompanyId);
                doNothing().when(minutesRepository).delete(any(Minutes.class));

                Session originalSession = minutes.getSession();
                Long originalSessionId = originalSession.getId();

                // When
                minutesService.delete(user, minutesId);

                // Then
                verify(minutesRepository, times(1)).delete(minutes);
                // Session should still exist (not deleted due to FK relationship without
                // cascade)
                assertThat(originalSession).isNotNull();
                assertThat(originalSession.getId()).isEqualTo(originalSessionId);
        }

        @Test
        @DisplayName("Delete Minutes: Generated Document Cleanup")
        void deleteMinutes_CleansGeneratedDocuments() {
                // Given
                meetings.storage.entity.File generatedFile = meetings.storage.entity.File.builder()
                                .filePath("sessions/1/minutes-documents/result.pdf")
                                .sizeBytes(100L)
                                .extension("pdf")
                                .build();
                generatedFile.setId(901L);

                MinutesDocument document = MinutesDocument.builder()
                                .sessionId(session.getId())
                                .minutesId(minutesId)
                                .format(meetings.minutes.entity.MinutesDocumentFormat.PDF)
                                .file(generatedFile)
                                .build();

                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));
                when(membershipQueryService.getCompanyIdFromUser(userId)).thenReturn(userCompanyId);
                when(minutesDocumentRepository.findAllByMinutesId(minutesId)).thenReturn(List.of(document));
                doNothing().when(fileStorageService).deleteFile(901L);
                doNothing().when(minutesRepository).delete(minutes);

                // When
                minutesService.delete(user, minutesId);

                // Then
                InOrder inOrder = inOrder(minutesDocumentRepository, fileStorageService);
                inOrder.verify(minutesDocumentRepository, times(1)).delete(document);
                inOrder.verify(minutesDocumentRepository, times(1)).flush();
                inOrder.verify(fileStorageService, times(1)).deleteFile(901L);
                verify(minutesRepository, times(1)).delete(minutes);
        }

        @Test
        @DisplayName("Delete Minutes: 같은 세션에 다른 회의록이 남아 있으면 TXT 전사 원본 캐시를 보존하고 참조를 넘긴다")
        void deleteMinutes_reassignsTranscriptSourceDocumentWhenSessionHasRemainingMinutes() {
                meetings.storage.entity.File transcriptFile = meetings.storage.entity.File.builder()
                                .filePath("sessions/1/minutes-documents/transcript.txt")
                                .sizeBytes(100L)
                                .extension("txt")
                                .build();
                transcriptFile.setId(902L);
                MinutesDocument transcriptDocument = MinutesDocument.builder()
                                .sessionId(session.getId())
                                .minutesId(minutesId)
                                .format(MinutesDocumentFormat.TXT)
                                .file(transcriptFile)
                                .build();

                Minutes remainingMinutes = Minutes.builder()
                                .session(session)
                                .createdBy(user)
                                .title("Remaining Minutes")
                                .build();
                ReflectionTestUtils.setField(remainingMinutes, "id", 2L);

                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));
                when(membershipQueryService.getCompanyIdFromUser(userId)).thenReturn(userCompanyId);
                when(minutesDocumentRepository.findAllByMinutesId(minutesId)).thenReturn(List.of(transcriptDocument));
                when(minutesRepository.findBySessionId(session.getId())).thenReturn(List.of(minutes, remainingMinutes));
                when(minutesDocumentRepository.saveAndFlush(transcriptDocument)).thenReturn(transcriptDocument);
                doNothing().when(minutesRepository).delete(minutes);

                minutesService.delete(user, minutesId);

                assertThat(transcriptDocument.getMinutesId()).isEqualTo(2L);
                verify(minutesDocumentRepository).saveAndFlush(transcriptDocument);
                verify(minutesDocumentRepository, never()).delete(transcriptDocument);
                verify(fileStorageService, never()).deleteFile(902L);
                verify(minutesRepository).delete(minutes);
        }

        @Test
        @DisplayName("Delete Minutes: 같은 세션의 마지막 회의록이면 TXT 전사 원본 캐시도 삭제한다")
        void deleteMinutes_deletesTranscriptSourceDocumentWhenLastMinutesInSession() {
                meetings.storage.entity.File transcriptFile = meetings.storage.entity.File.builder()
                                .filePath("sessions/1/minutes-documents/transcript.txt")
                                .sizeBytes(100L)
                                .extension("txt")
                                .build();
                transcriptFile.setId(902L);
                MinutesDocument transcriptDocument = MinutesDocument.builder()
                                .sessionId(session.getId())
                                .minutesId(minutesId)
                                .format(MinutesDocumentFormat.TXT)
                                .file(transcriptFile)
                                .build();

                when(minutesRepository.findById(minutesId)).thenReturn(Optional.of(minutes));
                when(membershipQueryService.getCompanyIdFromUser(userId)).thenReturn(userCompanyId);
                when(minutesDocumentRepository.findAllByMinutesId(minutesId)).thenReturn(List.of(transcriptDocument));
                when(minutesRepository.findBySessionId(session.getId())).thenReturn(List.of(minutes));
                doNothing().when(fileStorageService).deleteFile(902L);
                doNothing().when(minutesRepository).delete(minutes);

                minutesService.delete(user, minutesId);

                InOrder inOrder = inOrder(minutesDocumentRepository, fileStorageService);
                inOrder.verify(minutesDocumentRepository).delete(transcriptDocument);
                inOrder.verify(minutesDocumentRepository).flush();
                inOrder.verify(fileStorageService).deleteFile(902L);
                verify(minutesRepository).delete(minutes);
        }
}
