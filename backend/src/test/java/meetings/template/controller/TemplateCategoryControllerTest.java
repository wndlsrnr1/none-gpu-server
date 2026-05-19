package meetings.template.controller;

import io.jsonwebtoken.Claims;
import meetings.accounts.service.TokenService;
import meetings.common.controller.PageResponse;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.template.controller.model.TemplateCategoryCreateRequest;
import meetings.template.controller.model.TemplateCategoryResponse;
import meetings.template.controller.model.TemplateCategoryUpdateRequest;
import meetings.template.service.TemplateCategoryService;
import meetings.template.service.model.TemplateCategoryCreateRequestDto;
import meetings.template.service.model.TemplateCategoryDto;
import meetings.template.service.model.TemplateCategoryUpdateRequestDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TemplateCategoryController.class, excludeAutoConfiguration = SecurityAutoConfiguration.class)
@AutoConfigureMockMvc(addFilters = false)
class TemplateCategoryControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private TemplateCategoryController templateCategoryController;

        @MockBean
        private TemplateCategoryService templateCategoryService;

        @MockBean
        private TokenService tokenService;

        private Authentication authentication;
        private Long userId;
        private Long companyId;

        @BeforeEach
        void setUp() {
                userId = 1L;
                companyId = 10L;
                authentication = mock(Authentication.class);

                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);
        }

        @Test
        @DisplayName("POST 카테고리 - 인증 사용자 회사에 카테고리를 생성한다")
        void createCategory_UsesAuthenticatedUserCompany() {
                TemplateCategoryCreateRequest request = TemplateCategoryCreateRequest.builder()
                                .name("마플회의록")
                                .build();
                TemplateCategoryDto serviceDto = TemplateCategoryDto.builder()
                                .id(5L)
                                .companyId(companyId)
                                .name("마플회의록")
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();
                ArgumentCaptor<TemplateCategoryCreateRequestDto> requestCaptor = ArgumentCaptor
                                .forClass(TemplateCategoryCreateRequestDto.class);

                when(templateCategoryService.create(eq(userId), any(TemplateCategoryCreateRequestDto.class)))
                                .thenReturn(serviceDto);

                ResponseEntity<RestResponse<TemplateCategoryResponse>> response = templateCategoryController
                                .createCategory(request, authentication);

                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getCompanyId()).isEqualTo(companyId);
                assertThat(response.getBody().getBody().getName()).isEqualTo("마플회의록");

                verify(templateCategoryService, times(1)).create(eq(userId), requestCaptor.capture());
                assertThat(requestCaptor.getValue().getName()).isEqualTo("마플회의록");
        }

        @Test
        @DisplayName("GET 카테고리 목록 - 회사 카테고리를 페이지네이션으로 반환한다")
        void listCategories_ReturnsPaginatedCompanyCategories() {
                Pageable pageable = PageRequest.of(0, 20);
                TemplateCategoryDto firstCategory = TemplateCategoryDto.builder()
                                .id(5L)
                                .companyId(companyId)
                                .name("마플회의록")
                                .build();
                TemplateCategoryDto secondCategory = TemplateCategoryDto.builder()
                                .id(6L)
                                .companyId(companyId)
                                .name("사업제안")
                                .build();
                Page<TemplateCategoryDto> categoryPage = new PageImpl<>(
                                List.of(firstCategory, secondCategory), pageable, 2);

                when(templateCategoryService.list(eq(userId), eq(pageable))).thenReturn(categoryPage);

                ResponseEntity<RestResponse<PageResponse<TemplateCategoryResponse>>> response = templateCategoryController
                                .listCategories(pageable, authentication);

                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getCount()).isEqualTo(2L);
                assertThat(response.getBody().getBody().getResults())
                                .extracting(TemplateCategoryResponse::getName)
                                .containsExactly("마플회의록", "사업제안");

                verify(templateCategoryService, times(1)).list(userId, pageable);
        }

        @Test
        @DisplayName("POST 카테고리 - 회사 안에서 이름이 중복되면 409 예외를 유지한다")
        void createCategory_DuplicateNameRaisesConflict() {
                TemplateCategoryCreateRequest request = TemplateCategoryCreateRequest.builder()
                                .name("마플회의록")
                                .build();

                when(templateCategoryService.create(eq(userId), any(TemplateCategoryCreateRequestDto.class)))
                                .thenThrow(new ClientException(ErrorCode.TEMPLATE_CATEGORY_NAME_DUPLICATE,
                                                "Template category name already exists. companyId=10, name=마플회의록"));

                ClientException exception = assertThrows(ClientException.class,
                                () -> templateCategoryController.createCategory(request, authentication));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.TEMPLATE_CATEGORY_NAME_DUPLICATE);
        }

        @Test
        @DisplayName("POST 카테고리 - 빈 이름은 검증 오류를 반환한다")
        void createCategory_BlankNameReturnsBadRequest() throws Exception {
                mockMvc.perform(post("/api/v1/template-categories")
                                .principal(authentication)
                                .contentType("application/json")
                                .content("{\"name\":\"   \"}"))
                                .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("PATCH 카테고리 - 인증 사용자 회사의 카테고리 이름을 수정한다")
        void updateCategory_UsesAuthenticatedUserCompany() {
                Long categoryId = 5L;
                TemplateCategoryUpdateRequest request = TemplateCategoryUpdateRequest.builder()
                                .name("운영 회의")
                                .build();
                TemplateCategoryDto serviceDto = TemplateCategoryDto.builder()
                                .id(categoryId)
                                .companyId(companyId)
                                .name("운영 회의")
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();
                ArgumentCaptor<TemplateCategoryUpdateRequestDto> requestCaptor = ArgumentCaptor
                                .forClass(TemplateCategoryUpdateRequestDto.class);

                when(templateCategoryService.update(eq(userId), eq(categoryId), any(TemplateCategoryUpdateRequestDto.class)))
                                .thenReturn(serviceDto);

                ResponseEntity<RestResponse<TemplateCategoryResponse>> response = templateCategoryController
                                .updateCategory(categoryId, request, authentication);

                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getId()).isEqualTo(categoryId);
                assertThat(response.getBody().getBody().getName()).isEqualTo("운영 회의");

                verify(templateCategoryService, times(1)).update(eq(userId), eq(categoryId), requestCaptor.capture());
                assertThat(requestCaptor.getValue().getName()).isEqualTo("운영 회의");
        }

        @Test
        @DisplayName("DELETE 카테고리 - 인증 사용자 회사의 카테고리를 단일 삭제한다")
        void deleteCategory_UsesAuthenticatedUserCompany() {
                Long categoryId = 5L;

                ResponseEntity<RestResponse<Void>> response = templateCategoryController
                                .deleteCategory(categoryId, authentication);

                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
                verify(templateCategoryService, times(1)).delete(userId, categoryId);
        }

        @Test
        @DisplayName("PATCH 카테고리 - 빈 이름은 검증 오류를 반환한다")
        void updateCategory_BlankNameReturnsBadRequest() throws Exception {
                mockMvc.perform(patch("/api/v1/template-categories/5")
                                .principal(authentication)
                                .contentType("application/json")
                                .content("{\"name\":\"   \"}"))
                                .andExpect(status().isBadRequest());
        }
}
