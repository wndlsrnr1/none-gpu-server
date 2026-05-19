package meetings.admin.notice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.admin.notice.controller.model.AdminNoticeCategoryCreateRequest;
import meetings.admin.notice.controller.model.AdminNoticeCategoryDisplayOrderRequest;
import meetings.admin.notice.controller.model.AdminNoticeCategoryUpdateRequest;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.notice.service.NoticeCategoryService;
import meetings.notice.service.model.NoticeCategoryDto;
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
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("Admin notice category controller tests")
class AdminNoticeCategoryControllerTest {

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private NoticeCategoryService noticeCategoryService;

    @InjectMocks
    private AdminNoticeCategoryController adminNoticeCategoryController;

    private NoticeCategoryDto categoryDto;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(adminNoticeCategoryController)
                .setControllerAdvice(new meetings.common.exception.ControllerExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();

        categoryDto = NoticeCategoryDto.builder()
                .id(1L)
                .code("UPDATE")
                .label("서비스 업데이트")
                .displayOrder(10)
                .isActive(true)
                .createdAt(LocalDateTime.of(2026, 4, 1, 10, 0))
                .updatedAt(LocalDateTime.of(2026, 4, 1, 10, 0))
                .build();
    }

    @Test
    @DisplayName("createCategory: returns created notice category")
    void createCategory_ReturnsCreatedNoticeCategory() throws Exception {
        AdminNoticeCategoryCreateRequest request = AdminNoticeCategoryCreateRequest.builder()
                .code("UPDATE")
                .label("서비스 업데이트")
                .displayOrder(10)
                .isActive(true)
                .build();

        when(noticeCategoryService.create(any())).thenReturn(categoryDto);

        mockMvc.perform(post("/api/v1/admin/notice-categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.body.id").value(1L))
                .andExpect(jsonPath("$.body.code").value("UPDATE"))
                .andExpect(jsonPath("$.body.label").value("서비스 업데이트"));
    }

    @Test
    @DisplayName("listCategories: returns filtered PageResponse")
    void listCategories_ReturnsFilteredPageResponse() throws Exception {
        PageRequest pageable = PageRequest.of(0, 20);
        Page<NoticeCategoryDto> categoryPage = new PageImpl<>(List.of(categoryDto), pageable, 1);

        when(noticeCategoryService.list(eq("업데이트"), eq(true), any())).thenReturn(categoryPage);

        mockMvc.perform(get("/api/v1/admin/notice-categories")
                .param("keyword", "업데이트")
                .param("isActive", "true")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.count").value(1))
                .andExpect(jsonPath("$.body.results[0].code").value("UPDATE"))
                .andExpect(jsonPath("$.body.results[0].isActive").value(true));
    }

    @Test
    @DisplayName("getCategory: returns notice category detail")
    void getCategory_ReturnsNoticeCategoryDetail() throws Exception {
        when(noticeCategoryService.get(1L)).thenReturn(categoryDto);

        mockMvc.perform(get("/api/v1/admin/notice-categories/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.id").value(1L))
                .andExpect(jsonPath("$.body.code").value("UPDATE"));
    }

    @Test
    @DisplayName("updateCategory: updates mutable fields")
    void updateCategory_UpdatesMutableFields() throws Exception {
        AdminNoticeCategoryUpdateRequest request = AdminNoticeCategoryUpdateRequest.builder()
                .label("제품 업데이트")
                .displayOrder(15)
                .isActive(false)
                .build();
        NoticeCategoryDto updatedCategory = NoticeCategoryDto.builder()
                .id(1L)
                .code("UPDATE")
                .label("제품 업데이트")
                .displayOrder(15)
                .isActive(false)
                .build();

        when(noticeCategoryService.update(eq(1L), any())).thenReturn(updatedCategory);

        mockMvc.perform(put("/api/v1/admin/notice-categories/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.label").value("제품 업데이트"))
                .andExpect(jsonPath("$.body.displayOrder").value(15))
                .andExpect(jsonPath("$.body.isActive").value(false));
    }

    @Test
    @DisplayName("updateDisplayOrder: returns categories in requested order")
    void updateDisplayOrder_ReturnsCategoriesInRequestedOrder() throws Exception {
        AdminNoticeCategoryDisplayOrderRequest request = AdminNoticeCategoryDisplayOrderRequest.builder()
                .categoryIds(List.of(2L, 1L))
                .build();
        NoticeCategoryDto maintenanceCategory = NoticeCategoryDto.builder()
                .id(2L)
                .code("MAINTENANCE")
                .label("점검 안내")
                .displayOrder(10)
                .isActive(true)
                .build();
        NoticeCategoryDto updateCategory = NoticeCategoryDto.builder()
                .id(1L)
                .code("UPDATE")
                .label("서비스 업데이트")
                .displayOrder(20)
                .isActive(true)
                .build();

        when(noticeCategoryService.reorder(List.of(2L, 1L)))
                .thenReturn(List.of(maintenanceCategory, updateCategory));

        mockMvc.perform(put("/api/v1/admin/notice-categories/display-order")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body[0].id").value(2L))
                .andExpect(jsonPath("$.body[0].displayOrder").value(10))
                .andExpect(jsonPath("$.body[1].id").value(1L))
                .andExpect(jsonPath("$.body[1].displayOrder").value(20));
    }

    @Test
    @DisplayName("deleteCategory: deactivates notice category")
    void deleteCategory_DeactivatesNoticeCategory() throws Exception {
        doNothing().when(noticeCategoryService).delete(1L);

        mockMvc.perform(delete("/api/v1/admin/notice-categories/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("getCategory: maps missing category to NOTICE_CATEGORY_NOT_FOUND")
    void getCategory_MapsMissingCategoryToNoticeCategoryNotFound() throws Exception {
        when(noticeCategoryService.get(999L))
                .thenThrow(new ClientException(ErrorCode.NOTICE_CATEGORY_NOT_FOUND, "Notice category not found"));

        mockMvc.perform(get("/api/v1/admin/notice-categories/999")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NOTICE_CATEGORY_NOT_FOUND"))
                .andExpect(jsonPath("$.errorMessage").value("공지 카테고리를 찾지 못했습니다."));
    }
}
