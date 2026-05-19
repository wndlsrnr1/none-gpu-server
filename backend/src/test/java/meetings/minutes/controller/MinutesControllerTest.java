package meetings.minutes.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import meetings.accounts.entity.User;
import meetings.accounts.filter.JwtAuthenticationFilter;
import meetings.accounts.repository.UserRepository;
import meetings.common.controller.RestResponse;
import meetings.common.document.DocumentSeparatorStyle;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.common.exception.ResourceNotFoundException;
import meetings.config.SecurityConfig;
import meetings.minutes.entity.MinutesDocumentFormat;
import meetings.minutes.controller.model.MinutesUpdateRequest;
import meetings.minutes.controller.model.ScheduleUpdateRequest;
import meetings.minutes.service.MinutesDocumentEmailService;
import meetings.minutes.service.MinutesDocumentService;
import meetings.minutes.service.MinutesService;
import meetings.minutes.service.model.MinutesDocumentEmailSendResultDto;
import meetings.minutes.service.model.MinutesDocumentResultDto;
import meetings.minutes.service.model.ScheduleDto;
import meetings.minutes.service.model.MinutesResultDto;
import meetings.minutes.service.model.MinutesUpdateRequestDto;
import meetings.storage.service.FileStorageService;
import meetings.storage.service.model.FileDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = MinutesController.class, excludeAutoConfiguration = SecurityAutoConfiguration.class, excludeFilters = {
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class),
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class)
})
@AutoConfigureMockMvc(addFilters = false)
class MinutesControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @MockBean
        private MinutesService minutesService;

        @MockBean
        private MinutesDocumentService minutesDocumentService;

        @MockBean
        private MinutesDocumentEmailService minutesDocumentEmailService;

        @MockBean
        private FileStorageService fileStorageService;

        @MockBean
        private UserRepository userRepository;

        private Authentication authentication;

        @BeforeEach
        void setUp() {
                User user = User.builder()
                                .email("user@example.com")
                                .username("TestUser")
                                .build();
                when(userRepository.findById(any())).thenReturn(Optional.of(user));

                // Mock Claims and Authentication for JwtAuthenticationUtils.getUserId()
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(1L);
                when(claims.getSubject()).thenReturn("user@example.com");

                authentication = mock(Authentication.class);
                when(authentication.getDetails()).thenReturn(claims);
        }

        @Test
        @DisplayName("Generate Minutes: Sync endpoint contract remains unchanged")
        void generateMinutes_SyncContractRegression() throws Exception {
                String requestJson = """
                                {
                                  "sessionId": 1,
                                  "templateId": 1,
                                  "meetingDateTime": "2026-02-07T10:00:00"
                                }
                                """;

                MinutesResultDto resultDto = MinutesResultDto.builder()
                                .id(11L)
                                .sessionId(1L)
                                .createdById(1L)
                                .title("회의 제목")
                                .summary("요약")
                                .fullContent("전체")
                                .templateName("템플릿")
                                .meetingAt(LocalDateTime.of(2026, 2, 7, 10, 0))
                                .participants(List.of("A", "B"))
                                .schedules(List.of(ScheduleDto.builder().name("Action").build()))
                                .build();

                when(minutesService.generateMinutes(any(), any())).thenReturn(resultDto);

                mockMvc.perform(post("/api/v1/minutes")
                                .principal(authentication)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.errorCode").value(nullValue()))
                                .andExpect(jsonPath("$.body.id").value(11L))
                                .andExpect(jsonPath("$.body.sessionId").value(1L))
                                .andExpect(jsonPath("$.body.title").value("회의 제목"))
                                .andExpect(jsonPath("$.body.summary").value("요약"));
        }

        @Test
        @DisplayName("List Minutes: 문서 캐시 용량을 함께 반환한다")
        void listMinutes_includesDocumentSizeBytes() throws Exception {
                MinutesResultDto resultDto = MinutesResultDto.builder()
                                .id(11L)
                                .sessionId(1L)
                                .createdById(1L)
                                .title("문서 용량 회의")
                                .summary("요약")
                                .templateName("템플릿")
                                .meetingAt(LocalDateTime.of(2026, 4, 28, 10, 0))
                                .documentSizeBytes(1536L)
                                .build();
                when(minutesService.list(
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any()))
                                .thenReturn(new PageImpl<>(List.of(resultDto), PageRequest.of(0, 20), 1));

                mockMvc.perform(get("/api/v1/minutes")
                                .principal(authentication)
                                .param("page", "0")
                                .param("size", "20"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.body.results[0].id").value(11L))
                                .andExpect(jsonPath("$.body.results[0].documentSizeBytes").value(1536L));
        }

        @Test
        @DisplayName("List Minutes: 카테고리 ID 요청 파라미터를 서비스에 전달한다")
        void listMinutes_passesCategoryIdToService() throws Exception {
                when(minutesService.list(
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                eq(7L),
                                any()))
                                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

                mockMvc.perform(get("/api/v1/minutes")
                                .principal(authentication)
                                .param("categoryId", "7")
                                .param("page", "0")
                                .param("size", "20"))
                                .andExpect(status().isOk());

                verify(minutesService).list(
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                any(),
                                eq(7L),
                                any());
        }

        @Test
        @DisplayName("Update Minutes: Validation Failure - Title too long")
        void updateMinutes_TitleTooLong() throws Exception {
                String longTitle = "a".repeat(501);
                MinutesUpdateRequest request = MinutesUpdateRequest.builder()
                                .title(longTitle)
                                .build();

                mockMvc.perform(patch("/api/v1/minutes/1")
                                .principal(authentication)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.errorCode").value(ErrorCode.BAD_REQUEST.name()));
        }

        @Test
        @DisplayName("Update Minutes: Validation Failure - Schedule Name too long")
        void updateMinutes_ScheduleNameTooLong() throws Exception {
                String longName = "a".repeat(256);
                ScheduleUpdateRequest schedule = ScheduleUpdateRequest.builder()
                                .name(longName)
                                .build();

                MinutesUpdateRequest request = MinutesUpdateRequest.builder()
                                .schedules(List.of(schedule))
                                .build();

                mockMvc.perform(patch("/api/v1/minutes/1")
                                .principal(authentication)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.errorCode").value(ErrorCode.BAD_REQUEST.name()));
        }

        @Test
        @DisplayName("Update Minutes: Success")
        void updateMinutes_Success() throws Exception {
                MinutesUpdateRequest request = MinutesUpdateRequest.builder()
                                .title("Valid Title")
                                .companyHeaderCenterText("플레이콘 회의 기록 문서")
                                .documentSeparatorStyle(DocumentSeparatorStyle.DASH_DOT_DOT)
                                .build();

                MinutesResultDto resultDto = MinutesResultDto.builder()
                                .id(1L)
                                .title("Valid Title")
                                .companyHeaderCenterText("플레이콘 회의 기록 문서")
                                .documentSeparatorStyle(DocumentSeparatorStyle.DASH_DOT_DOT)
                                .build();

                when(minutesService.updateMinutes(any(), eq(1L), any())).thenReturn(resultDto);

                mockMvc.perform(patch("/api/v1/minutes/1")
                                .principal(authentication)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.body.title").value("Valid Title"))
                                .andExpect(jsonPath("$.body.companyHeaderCenterText").value("플레이콘 회의 기록 문서"))
                                .andExpect(jsonPath("$.body.documentSeparatorStyle").value("DASH_DOT_DOT"));

                ArgumentCaptor<MinutesUpdateRequestDto> requestCaptor = ArgumentCaptor.forClass(MinutesUpdateRequestDto.class);
                verify(minutesService).updateMinutes(any(), eq(1L), requestCaptor.capture());
                assertThat(requestCaptor.getValue().getCompanyHeaderCenterText()).isEqualTo("플레이콘 회의 기록 문서");
                assertThat(requestCaptor.getValue().getDocumentSeparatorStyle()).isEqualTo(DocumentSeparatorStyle.DASH_DOT_DOT);
        }

        @Test
        @DisplayName("Delete Minutes: Success")
        void deleteMinutes_Success() throws Exception {
                // Given
                doNothing().when(minutesService).delete(any(), eq(1L));

                // When & Then
                mockMvc.perform(delete("/api/v1/minutes/1")
                                .principal(authentication))
                                .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("Delete Minutes: Not Found")
        void deleteMinutes_NotFound() throws Exception {
                // Given
                doThrow(new ResourceNotFoundException("Minutes", 1L))
                                .when(minutesService).delete(any(), eq(1L));

                // When & Then
                mockMvc.perform(delete("/api/v1/minutes/1")
                                .principal(authentication))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.errorCode").value(ErrorCode.NOT_FOUND.name()));
        }

        @Test
        @DisplayName("Delete Minutes: Forbidden - Different Company")
        void deleteMinutes_Forbidden() throws Exception {
                // Given
                doThrow(new ClientException(ErrorCode.FORBIDDEN,
                                "Only minutes belonging to the user's company can be deleted. minutesId=1, userCompanyId=10, minutesCompanyId=20"))
                                .when(minutesService).delete(any(), eq(1L));

                // When & Then
                mockMvc.perform(delete("/api/v1/minutes/1")
                                .principal(authentication))
                                .andExpect(status().isForbidden())
                                .andExpect(jsonPath("$.errorCode").value(ErrorCode.FORBIDDEN.name()));
        }

        @Test
        @DisplayName("Download Minutes Document: 요청 포맷을 재생성한 뒤 attachment 바이너리로 반환한다")
        void downloadMinutesDocument_AttachmentBinary() throws Exception {
                byte[] payload = "regenerated-pdf-bytes".getBytes();
                MinutesDocumentResultDto result = MinutesDocumentResultDto.builder()
                                .id(10L)
                                .sessionId(1L)
                                .minutesId(1L)
                                .format(MinutesDocumentFormat.PDF)
                                .fileId(77L)
                                .filePath("sessions/1/minutes-documents/regenerated.pdf")
                                .mediaUrl("/media/sessions/1/minutes-documents/regenerated.pdf")
                                .build();
                FileDto file = FileDto.builder()
                                .id(77L)
                                .sizeBytes((long) payload.length)
                                .extension("pdf")
                                .build();

                when(minutesDocumentService.putByMinutesId(any(), eq(1L), eq(MinutesDocumentFormat.PDF)))
                                .thenReturn(result);
                when(fileStorageService.getFile(77L)).thenReturn(file);
                when(fileStorageService.getFileContent(77L)).thenReturn(new ByteArrayResource(payload));

                mockMvc.perform(get("/api/v1/minutes/1/documents")
                                .principal(authentication)
                                .param("format", "PDF"))
                                .andExpect(status().isOk())
                                .andExpect(header().string("Content-Disposition", "attachment; filename=\"minutes-1.pdf\""))
                                .andExpect(content().contentType(MediaType.APPLICATION_PDF_VALUE))
                                .andExpect(content().bytes(payload));

                verify(minutesDocumentService).putByMinutesId(any(), eq(1L), eq(MinutesDocumentFormat.PDF));
                verify(minutesDocumentService, never()).getOrCreateByMinutesId(any(), any(), any());
        }

        @Test
        @DisplayName("Download Minutes Document: HWP 포맷을 attachment 바이너리로 반환한다")
        void downloadMinutesDocument_HwpAttachmentBinary() throws Exception {
                byte[] payload = "regenerated-hwp-bytes".getBytes();
                MinutesDocumentResultDto result = MinutesDocumentResultDto.builder()
                                .id(11L)
                                .sessionId(1L)
                                .minutesId(1L)
                                .format(MinutesDocumentFormat.HWP)
                                .fileId(78L)
                                .filePath("sessions/1/minutes-documents/regenerated.hwp")
                                .mediaUrl("/media/sessions/1/minutes-documents/regenerated.hwp")
                                .build();
                FileDto file = FileDto.builder()
                                .id(78L)
                                .sizeBytes((long) payload.length)
                                .extension("hwp")
                                .build();

                when(minutesDocumentService.putByMinutesId(any(), eq(1L), eq(MinutesDocumentFormat.HWP)))
                                .thenReturn(result);
                when(fileStorageService.getFile(78L)).thenReturn(file);
                when(fileStorageService.getFileContent(78L)).thenReturn(new ByteArrayResource(payload));

                mockMvc.perform(get("/api/v1/minutes/1/documents")
                                .principal(authentication)
                                .param("format", "HWP"))
                                .andExpect(status().isOk())
                                .andExpect(header().string("Content-Disposition", "attachment; filename=\"minutes-1.hwp\""))
                                .andExpect(content().contentType("application/x-hwp"))
                                .andExpect(content().bytes(payload));

                verify(minutesDocumentService).putByMinutesId(any(), eq(1L), eq(MinutesDocumentFormat.HWP));
                verify(minutesDocumentService, never()).getOrCreateByMinutesId(any(), any(), any());
        }

        @Test
        @DisplayName("Download Minutes Document: 권한 오류는 403을 반환한다")
        void downloadMinutesDocument_Forbidden() throws Exception {
                when(minutesDocumentService.putByMinutesId(any(), eq(1L), eq(MinutesDocumentFormat.DOCX)))
                                .thenThrow(new ClientException(ErrorCode.FORBIDDEN, "forbidden"));

                mockMvc.perform(get("/api/v1/minutes/1/documents")
                                .principal(authentication)
                                .param("format", "DOCX"))
                                .andExpect(status().isForbidden())
                                .andExpect(jsonPath("$.errorCode").value(ErrorCode.FORBIDDEN.name()));
        }

        @Test
        @DisplayName("Download Minutes Document: TXT 포맷은 전사 원본 전용 API를 사용하도록 400을 반환한다")
        void downloadMinutesDocument_RejectsTxtFormat() throws Exception {
                when(minutesDocumentService.putByMinutesId(any(), eq(1L), eq(MinutesDocumentFormat.TXT)))
                                .thenThrow(new ClientException(ErrorCode.BAD_REQUEST,
                                                "Transcript source must be downloaded from transcript-source endpoint"));

                mockMvc.perform(get("/api/v1/minutes/1/documents")
                                .principal(authentication)
                                .param("format", "TXT"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.errorCode").value(ErrorCode.BAD_REQUEST.name()));

                verify(minutesDocumentService).putByMinutesId(any(), eq(1L), eq(MinutesDocumentFormat.TXT));
        }

        @Test
        @DisplayName("Download Transcript Source: TXT attachment 바이너리로 반환한다")
        void downloadTranscriptSource_AttachmentText() throws Exception {
                byte[] payload = "SPEAKER_00: 회의를 시작합니다.".getBytes(StandardCharsets.UTF_8);
                MinutesDocumentResultDto result = MinutesDocumentResultDto.builder()
                                .id(12L)
                                .sessionId(1L)
                                .minutesId(1L)
                                .format(MinutesDocumentFormat.TXT)
                                .fileId(79L)
                                .filePath("sessions/1/minutes-documents/minutes-1-transcript.txt")
                                .mediaUrl("/media/sessions/1/minutes-documents/minutes-1-transcript.txt")
                                .build();
                FileDto file = FileDto.builder()
                                .id(79L)
                                .sizeBytes((long) payload.length)
                                .extension("txt")
                                .build();

                when(minutesDocumentService.getOrCreateTranscriptSourceByMinutesId(any(), eq(1L)))
                                .thenReturn(result);
                when(fileStorageService.getFile(79L)).thenReturn(file);
                when(fileStorageService.getFileContent(79L)).thenReturn(new ByteArrayResource(payload));

                mockMvc.perform(get("/api/v1/minutes/1/transcript-source")
                                .principal(authentication))
                                .andExpect(status().isOk())
                                .andExpect(header().string("Content-Disposition", "attachment; filename=\"minutes-1-transcript.txt\""))
                                .andExpect(content().contentType("text/plain;charset=UTF-8"))
                                .andExpect(content().bytes(payload));

                verify(minutesDocumentService).getOrCreateTranscriptSourceByMinutesId(any(), eq(1L));
        }

        @Test
        @DisplayName("Download Transcript Source: 권한 오류는 403을 반환한다")
        void downloadTranscriptSource_Forbidden() throws Exception {
                when(minutesDocumentService.getOrCreateTranscriptSourceByMinutesId(any(), eq(1L)))
                                .thenThrow(new ClientException(ErrorCode.FORBIDDEN, "forbidden"));

                mockMvc.perform(get("/api/v1/minutes/1/transcript-source")
                                .principal(authentication))
                                .andExpect(status().isForbidden())
                                .andExpect(jsonPath("$.errorCode").value(ErrorCode.FORBIDDEN.name()));
        }

        @Test
        @DisplayName("Get Minutes: 저장된 이메일 수신자를 함께 반환한다")
        void getMinutes_includesEmailRecipients() throws Exception {
                MinutesResultDto resultDto = MinutesResultDto.builder()
                                .id(1L)
                                .sessionId(10L)
                                .title("회의 제목")
                                .emailRecipients(List.of("a@test.com", "b@test.com"))
                                .build();
                when(minutesService.getMinutes(any(), eq(1L))).thenReturn(resultDto);

                mockMvc.perform(get("/api/v1/minutes/1")
                                .principal(authentication))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.body.id").value(1L))
                                .andExpect(jsonPath("$.body.emailRecipients[0]").value("a@test.com"))
                                .andExpect(jsonPath("$.body.emailRecipients[1]").value("b@test.com"));
        }

        @Test
        @DisplayName("Send Minutes Documents Email: recipients 배열로 요청하면 부분성공 결과를 반환한다")
        void sendMinutesDocumentsEmail_returnsPartialResult() throws Exception {
                MinutesDocumentEmailSendResultDto result = MinutesDocumentEmailSendResultDto.builder()
                                .requestedRecipients(List.of("a@test.com", "b@test.com"))
                                .sentRecipients(List.of("a@test.com"))
                                .failedRecipients(List.of("b@test.com"))
                                .build();
                when(minutesDocumentEmailService.sendByMinutesId(any(), eq(1L), eq(List.of("a@test.com", "b@test.com"))))
                                .thenReturn(result);

                mockMvc.perform(post("/api/v1/minutes/1/documents/email")
                                .principal(authentication)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"recipients\":[\"a@test.com\",\"b@test.com\"]}"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.body.requestedCount").value(2))
                                .andExpect(jsonPath("$.body.sentCount").value(1))
                                .andExpect(jsonPath("$.body.failedCount").value(1))
                                .andExpect(jsonPath("$.body.failedRecipients[0]").value("b@test.com"));
        }

        @Test
        @DisplayName("Send Minutes Documents Email: recipients가 비어 있으면 400을 반환한다")
        void sendMinutesDocumentsEmail_badRequest_whenRecipientsEmpty() throws Exception {
                mockMvc.perform(post("/api/v1/minutes/1/documents/email")
                                .principal(authentication)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"recipients\":[]}"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.errorCode").value(ErrorCode.BAD_REQUEST.name()));
        }
}
