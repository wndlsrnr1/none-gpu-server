package meetings.notice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.accounts.entity.UserType;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.notice.entity.NoticeAudience;
import meetings.notice.entity.NoticeCategory;
import meetings.notice.service.NoticeService;
import meetings.notice.service.NoticeCategoryService;
import meetings.notice.service.model.NoticeCategoryDto;
import meetings.notice.service.model.NoticeDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("Notice public controller tests")
class NoticeControllerTest {

    private MockMvc mockMvc;

    @Mock
    private NoticeService noticeService;

    @Mock
    private NoticeCategoryService noticeCategoryService;

    @InjectMocks
    private NoticeController noticeController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(noticeController)
                .setControllerAdvice(new meetings.common.exception.ControllerExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();
    }

    @Test
    @DisplayName("listCategories: returns active notice category options")
    void listCategories_ReturnsActiveNoticeCategoryOptions() throws Exception {
        NoticeCategoryDto updateCategory = NoticeCategoryDto.builder()
                .id(1L)
                .code("UPDATE")
                .label("서비스 업데이트")
                .displayOrder(10)
                .isActive(true)
                .build();
        NoticeCategoryDto maintenanceCategory = NoticeCategoryDto.builder()
                .id(2L)
                .code("MAINTENANCE")
                .label("점검 안내")
                .displayOrder(20)
                .isActive(true)
                .build();

        when(noticeCategoryService.listPublicCategories())
                .thenReturn(List.of(updateCategory, maintenanceCategory));

        mockMvc.perform(get("/api/v1/notices/categories")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body[0].code").value("UPDATE"))
                .andExpect(jsonPath("$.body[0].label").value("서비스 업데이트"))
                .andExpect(jsonPath("$.body[0].displayOrder").value(10))
                .andExpect(jsonPath("$.body[0].isActive").value(true))
                .andExpect(jsonPath("$.body[1].code").value("MAINTENANCE"));
    }

    @Test
    @DisplayName("listNotices: returns PageResponse with React-compatible fields")
    void listNotices_ReturnsPageResponseWithReactCompatibleFields() throws Exception {
        NoticeDto notice = NoticeDto.builder()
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
        PageRequest pageable = PageRequest.of(0, 20);
        Page<NoticeDto> noticePage = new PageImpl<>(List.of(notice), pageable, 1);

        when(noticeService.listPublicNotices(eq("UPDATE"), eq("회의록"), eq(UserType.USER), any()))
                .thenReturn(noticePage);

        mockMvc.perform(get("/api/v1/notices")
                .param("category", "UPDATE")
                .param("keyword", "회의록")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.count").value(1))
                .andExpect(jsonPath("$.body.results[0].id").value("notice-template-refresh"))
                .andExpect(jsonPath("$.body.results[0].content[0]").value("첫 문단"))
                .andExpect(jsonPath("$.body.results[0].category").value("UPDATE"))
                .andExpect(jsonPath("$.body.results[0].categoryId").value(1L))
                .andExpect(jsonPath("$.body.results[0].categoryLabel").value("서비스 업데이트"))
                .andExpect(jsonPath("$.body.results[0].isPinned").value(true));
    }

    @Test
    @DisplayName("getNotice: maps missing notice to NOTICE_NOT_FOUND")
    void getNotice_MapsMissingNoticeToNoticeNotFound() throws Exception {
        when(noticeService.getPublicNotice("unknown-notice-id", UserType.USER))
                .thenThrow(new ClientException(ErrorCode.NOTICE_NOT_FOUND, "Notice not found"));

        mockMvc.perform(get("/api/v1/notices/unknown-notice-id")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NOTICE_NOT_FOUND"))
                .andExpect(jsonPath("$.errorMessage").value("공지 내용을 찾지 못했습니다."));
    }
}
