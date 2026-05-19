package meetings.admin.notice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.admin.notice.controller.model.AdminNoticeBulkDeleteRequest;
import meetings.admin.notice.controller.model.AdminNoticeCreateRequest;
import meetings.admin.notice.controller.model.AdminNoticeUpdateRequest;
import meetings.notice.entity.NoticeAudience;
import meetings.notice.service.NoticeService;
import meetings.notice.service.model.NoticeDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("Admin notice controller tests")
class AdminNoticeControllerTest {

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private NoticeService noticeService;

    @InjectMocks
    private AdminNoticeController adminNoticeController;

    private NoticeDto noticeDto;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(adminNoticeController)
                .setControllerAdvice(new meetings.common.exception.ControllerExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();

        noticeDto = NoticeDto.builder()
                .id("notice-template-refresh")
                .title("회의록 양식 추천 흐름이 더 빨라졌습니다")
                .summary("템플릿 선택 화면 응답성을 다듬었습니다.")
                .content(List.of("첫 문단", "둘째 문단"))
                .category("UPDATE")
                .categoryId(1L)
                .categoryLabel("서비스 업데이트")
                .audience(NoticeAudience.ALL)
                .isPinned(true)
                .isNew(true)
                .publishedAt(LocalDateTime.of(2026, 3, 31, 9, 0))
                .createdAt(LocalDateTime.of(2026, 3, 31, 9, 0))
                .updatedAt(LocalDateTime.of(2026, 3, 31, 9, 0))
                .build();
    }

    @Test
    @DisplayName("createNotice: accepts request without client provided notice ID")
    void createNotice_AcceptsRequestWithoutClientProvidedNoticeId() throws Exception {
        AdminNoticeCreateRequest request = AdminNoticeCreateRequest.builder()
                .title("회의록 양식 추천 흐름이 더 빨라졌습니다")
                .summary("템플릿 선택 화면 응답성을 다듬었습니다.")
                .content(List.of("첫 문단", "둘째 문단"))
                .categoryId(1L)
                .category("UPDATE")
                .audience(NoticeAudience.ALL)
                .isPinned(true)
                .isNew(true)
                .build();

        when(noticeService.create(any(), any())).thenReturn(noticeDto);
        ArgumentCaptor<meetings.notice.service.model.NoticeCreateRequestDto> requestCaptor =
                ArgumentCaptor.forClass(meetings.notice.service.model.NoticeCreateRequestDto.class);

        mockMvc.perform(post("/api/v1/admin/notices")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.body.id").value("notice-template-refresh"));

        verify(noticeService).create(requestCaptor.capture(), nullable(Long.class));
        assertThat(requestCaptor.getValue().getPublicId()).isNull();
    }

    @Test
    @DisplayName("listNotices: returns admin PageResponse")
    void listNotices_ReturnsAdminPageResponse() throws Exception {
        PageRequest pageable = PageRequest.of(0, 20);
        Page<NoticeDto> noticePage = new PageImpl<>(List.of(noticeDto), pageable, 1);
        when(noticeService.listAdminNotices(any(), any(), any(), any(), any()))
                .thenReturn(noticePage);

        mockMvc.perform(get("/api/v1/admin/notices")
                .param("category", "UPDATE")
                .param("audience", "ALL")
                .param("keyword", "회의록")
                .param("isPinned", "true")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.results[0].id").value("notice-template-refresh"))
                .andExpect(jsonPath("$.body.results[0].categoryId").value(1L))
                .andExpect(jsonPath("$.body.results[0].categoryLabel").value("서비스 업데이트"));
    }

    @Test
    @DisplayName("updateNotice: returns updated notice")
    void updateNotice_ReturnsUpdatedNotice() throws Exception {
        AdminNoticeUpdateRequest request = AdminNoticeUpdateRequest.builder()
                .title("수정된 공지")
                .summary("수정된 요약")
                .content(List.of("수정된 본문"))
                .categoryId(3L)
                .audience(NoticeAudience.USER)
                .isPinned(false)
                .isNew(false)
                .build();

        when(noticeService.update(anyString(), any(), nullable(Long.class))).thenReturn(noticeDto);

        mockMvc.perform(put("/api/v1/admin/notices/notice-template-refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.id").value("notice-template-refresh"));
    }

    @Test
    @DisplayName("deleteNotice: returns no content")
    void deleteNotice_ReturnsNoContent() throws Exception {
        doNothing().when(noticeService).delete("notice-template-refresh");

        mockMvc.perform(delete("/api/v1/admin/notices/notice-template-refresh"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("bulkDelete: accepts selected public IDs")
    void bulkDelete_AcceptsSelectedPublicIds() throws Exception {
        AdminNoticeBulkDeleteRequest request = AdminNoticeBulkDeleteRequest.builder()
                .ids(List.of("notice-one", "notice-two"))
                .build();

        doNothing().when(noticeService).bulkDelete(List.of("notice-one", "notice-two"));

        mockMvc.perform(post("/api/v1/admin/notices/bulk-delete")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());
    }
}
