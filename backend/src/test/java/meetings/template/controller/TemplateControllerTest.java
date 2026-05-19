package meetings.template.controller;

import io.jsonwebtoken.Claims;
import com.fasterxml.jackson.databind.JsonNode;
import meetings.common.controller.RestResponse;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.accounts.service.TokenService;
import meetings.template.entity.LogoPosition;
import meetings.template.service.TemplateService;
import meetings.template.controller.model.TemplateCreateRequest;
import meetings.template.controller.model.TemplateUpdateRequest;
import meetings.template.service.model.TemplateCreateRequestDto;
import meetings.template.service.model.TemplateDto;
import meetings.template.service.model.TemplateUpdateRequestDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

@WebMvcTest(controllers = TemplateController.class, excludeAutoConfiguration = SecurityAutoConfiguration.class)
@AutoConfigureMockMvc(addFilters = false) // Disable security filters to simplify context
class TemplateControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @MockBean
        private TemplateService templateService;

        @MockBean
        private TokenService tokenService;

        // In WebMvcTest, we can pass Authentication via .principal()
        private Authentication authentication;

        @Autowired
        private TemplateController templateController;

        private Long userId;
        private Long templateId;

        @BeforeEach
        void setUp() {
                userId = 1L;
                templateId = 1L;
                authentication = mock(Authentication.class);
        }

        @Test
        void testDeleteTemplate_Success() {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);

                when(authentication.getDetails()).thenReturn(claims);
                doNothing().when(templateService).delete(anyLong(), anyLong());

                // When
                ResponseEntity<RestResponse<Void>> response = templateController.deleteTemplate(templateId,
                                authentication);

                // Then
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
                verify(templateService, times(1)).delete(userId, templateId);
        }

        @Test
        void testDeleteTemplate_TemplateNotFound() {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);

                when(authentication.getDetails()).thenReturn(claims);
                doThrow(new ClientException(ErrorCode.NOT_FOUND,
                                "Template not found. templateId=%s".formatted(templateId)))
                                .when(templateService).delete(anyLong(), anyLong());

                // When & Then
                ClientException exception = assertThrows(ClientException.class,
                                () -> templateController.deleteTemplate(templateId, authentication));

                assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                assertThat(exception.getMessage()).contains("Template not found");
                verify(templateService, times(1)).delete(userId, templateId);
        }

        @Test
        void testPatchTemplate_Success() {
                // Given
                meetings.template.controller.model.TemplateUpdateRequest request = meetings.template.controller.model.TemplateUpdateRequest
                                .builder()
                                .name("Updated Name")
                                .prompt("수정된 템플릿 유저 메시지")
                                .useMeetingOverview(true)
                                .build();

                meetings.template.service.model.TemplateDto responseDto = meetings.template.service.model.TemplateDto
                                .builder()
                                .id(templateId)
                                .name("Updated Name")
                                .prompt("수정된 템플릿 유저 메시지")
                                .useMeetingOverview(true)
                                .useMeetingContent(false)
                                .build();

                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                when(templateService.update(eq(userId), eq(templateId),
                                any(meetings.template.service.model.TemplateUpdateRequestDto.class), any()))
                                .thenReturn(responseDto);

                // When
                ResponseEntity<RestResponse<meetings.template.controller.model.TemplateResponse>> response = templateController
                                .patchTemplate(templateId, request, authentication);

                // Then
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getName()).isEqualTo("Updated Name");
                assertThat(response.getBody().getBody().getPrompt()).isEqualTo("수정된 템플릿 유저 메시지");
                assertThat(response.getBody().getBody().getUseMeetingOverview()).isTrue();
                assertThat(response.getBody().getBody().getUseMeetingContent()).isFalse();
                verify(templateService, times(1)).update(eq(userId), eq(templateId), any(), any());
        }

        @Test
        @DisplayName("PATCH 템플릿 - 빈 문자열 필드는 null로 변환되어 서비스로 전달됨 (기존 값 보존)")
        void testPatchTemplate_EmptyStringsConvertedToNull() throws Exception {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);

                when(authentication.getDetails()).thenReturn(claims);
                when(authentication.getName()).thenReturn("user");

                TemplateDto responseDto = TemplateDto.builder()
                                .id(templateId)
                                .name("Original Name")
                                .build();

                ArgumentCaptor<TemplateUpdateRequestDto> dtoCaptor = ArgumentCaptor
                                .forClass(TemplateUpdateRequestDto.class);

                when(templateService.update(eq(userId), eq(templateId), any(TemplateUpdateRequestDto.class), any()))
                                .thenReturn(responseDto);

                // When
                mockMvc.perform(multipart(HttpMethod.PATCH, "/api/v1/templates/{id}", templateId)
                                .principal(authentication)
                                .param("name", "") // Empty string -> InitBinder -> null
                                .param("description", "") // Empty string -> InitBinder -> null
                                .param("ordersJson", "   ")
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                                .andExpect(status().isOk());

                // Then
                verify(templateService).update(eq(userId), eq(templateId), dtoCaptor.capture(), any());

                TemplateUpdateRequestDto capturedDto = dtoCaptor.getValue();
                // Assert that empty strings were converted to NULL
                assertThat(capturedDto.getName()).isNull();
                assertThat(capturedDto.getDescription()).isNull();
                assertThat(capturedDto.getOrders()).isNull();
        }

        @Test
        @DisplayName("PATCH 템플릿 - ordersJson 특수문자 항목은 BAD_REQUEST를 반환함")
        void testPatchTemplate_InvalidSpecialCharacterInOrders_ReturnsBadRequest() throws Exception {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                when(templateService.update(eq(userId), eq(templateId), any(TemplateUpdateRequestDto.class), any()))
                                .thenThrow(new ClientException(ErrorCode.BAD_REQUEST,
                                                "Order entry contains invalid characters. value=회의@개요"));

                // When & Then
                mockMvc.perform(multipart(HttpMethod.PATCH, "/api/v1/templates/{id}", templateId)
                                .principal(authentication)
                                .param("ordersJson", "[\"회의@개요\"]")
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                                .andExpect(status().isBadRequest());
        }

        @Test
        void testCreateTemplate_ResponseContainsOrdersFromServiceDto() {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                TemplateCreateRequest request = TemplateCreateRequest.builder()
                                .name("새 템플릿")
                                .prompt("새 템플릿 유저 메시지")
                                .logPosition(LogoPosition.TOP_LEFT)
                                .ordersJson("[\"회의 개요\", \"결정 사항\"]")
                                .useMeetingOverview(true)
                                .useAuthor(true)
                                .useParticipants(true)
                                .useTitle(true)
                                .useSummary(true)
                                .useDecisions(true)
                                .useFutureSchedule(true)
                                .useMeetingDate(true)
                                .build();

                TemplateDto serviceDto = TemplateDto.builder()
                                .id(templateId)
                                .name("새 템플릿")
                                .prompt("새 템플릿 유저 메시지")
                                .useMeetingOverview(true)
                                .useMeetingContent(false)
                                .orders(java.util.List.of("회의 개요", "결정 사항"))
                                .build();

                when(templateService.createWithLogoFile(eq(userId), any(), any())).thenReturn(serviceDto);

                // When
                ResponseEntity<RestResponse<meetings.template.controller.model.TemplateResponse>> response = templateController
                                .createTemplate(request, authentication);

                // Then
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getPrompt()).isEqualTo("새 템플릿 유저 메시지");
                assertThat(response.getBody().getBody().getOrders()).containsExactly("회의 개요", "결정 사항");
                assertThat(response.getBody().getBody().getUseMeetingOverview()).isTrue();
                assertThat(response.getBody().getBody().getUseMeetingContent()).isFalse();
                verify(templateService).createWithLogoFile(eq(userId), any(), any());
        }

        @Test
        @DisplayName("POST 템플릿 - useMeetingOverview/useMeetingContent는 독립 필드로 서비스에 전달되어야 함")
        void testCreateTemplate_UseMeetingFieldsAreIndependentInServiceDto() throws Exception {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                TemplateDto serviceDto = TemplateDto.builder()
                                .id(templateId)
                                .name("Alias Template")
                                .useMeetingOverview(true)
                                .build();

                ArgumentCaptor<TemplateCreateRequestDto> dtoCaptor = ArgumentCaptor
                                .forClass(TemplateCreateRequestDto.class);

                when(templateService.createWithLogoFile(eq(userId), any(TemplateCreateRequestDto.class), any()))
                                .thenReturn(serviceDto);

                // When
                mockMvc.perform(multipart("/api/v1/templates")
                                .principal(authentication)
                                .param("name", "Alias Template")
                                .param("prompt", "Alias template user prompt")
                                .param("logPosition", "TOP_LEFT")
                .param("useMeetingContent", "true")
                                .param("useAuthor", "true")
                                .param("useParticipants", "true")
                                .param("useTitle", "true")
                                .param("useSummary", "true")
                                .param("useDecisions", "true")
                                .param("useFutureSchedule", "true")
                                .param("useMeetingDate", "true")
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                                .andExpect(status().isCreated());

                // Then
                verify(templateService).createWithLogoFile(eq(userId), dtoCaptor.capture(), any());
                assertThat(dtoCaptor.getValue().getPrompt()).isEqualTo("Alias template user prompt");
                assertThat(dtoCaptor.getValue().getUseMeetingOverview()).isNull();
                assertThat(dtoCaptor.getValue().getUseMeetingContent()).isTrue();
        }

        @Test
        @DisplayName("POST 템플릿 - 기본 필드 및 커스텀 필드 instruction이 서비스 DTO로 전달되어야 함")
        void testCreateTemplate_FieldInstructionsArePassedToServiceDto() throws Exception {
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                TemplateDto serviceDto = TemplateDto.builder()
                                .id(templateId)
                                .name("Instruction Template")
                                .build();

                ArgumentCaptor<TemplateCreateRequestDto> dtoCaptor = ArgumentCaptor
                                .forClass(TemplateCreateRequestDto.class);

                when(templateService.createWithLogoFile(eq(userId), any(TemplateCreateRequestDto.class), any()))
                                .thenReturn(serviceDto);

                mockMvc.perform(multipart("/api/v1/templates")
                                .principal(authentication)
                                .param("name", "Instruction Template")
                                .param("logPosition", "TOP_LEFT")
                                .param("useMeetingContent", "true")
                                .param("useAuthor", "true")
                                .param("useParticipants", "true")
                                .param("useTitle", "true")
                                .param("useSummary", "true")
                                .param("useDecisions", "true")
                                .param("useFutureSchedule", "true")
                                .param("useMeetingDate", "true")
                                .param("fieldInstructionsJson", """
                                                {"useSummary":"결론 기준으로 3줄 이내로 정리","useDecisions":"확정된 사항만 추출"}
                                                """)
                                .param("fieldsSchemaJsonString", """
                                                [{"name":"인사이트","type":"text","required":false,"instruction":"실행 가능한 개선 포인트만 정리"}]
                                                """)
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                                .andExpect(status().isCreated());

                verify(templateService).createWithLogoFile(eq(userId), dtoCaptor.capture(), any());

                JsonNode fieldInstructionsJson = dtoCaptor.getValue().getFieldInstructionsJson();
                assertThat(fieldInstructionsJson.path("useSummary").asText()).isEqualTo("결론 기준으로 3줄 이내로 정리");
                assertThat(fieldInstructionsJson.path("useDecisions").asText()).isEqualTo("확정된 사항만 추출");

                JsonNode fieldsSchemaJson = dtoCaptor.getValue().getFieldsSchemaJson();
                assertThat(fieldsSchemaJson.isArray()).isTrue();
                assertThat(fieldsSchemaJson.get(0).path("instruction").asText()).isEqualTo("실행 가능한 개선 포인트만 정리");
        }

        @Test
        @DisplayName("PATCH 템플릿 - useMeetingOverview/useMeetingContent는 독립 필드로 서비스에 전달되어야 함")
        void testPatchTemplate_UseMeetingFieldsAreIndependentInServiceDto() throws Exception {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                TemplateDto responseDto = TemplateDto.builder()
                                .id(templateId)
                                .name("Alias Updated")
                                .build();

                ArgumentCaptor<TemplateUpdateRequestDto> dtoCaptor = ArgumentCaptor
                                .forClass(TemplateUpdateRequestDto.class);

                when(templateService.update(eq(userId), eq(templateId), any(TemplateUpdateRequestDto.class), any()))
                                .thenReturn(responseDto);

                // When
                mockMvc.perform(multipart(HttpMethod.PATCH, "/api/v1/templates/{id}", templateId)
                                .principal(authentication)
                                .param("useMeetingContent", "true")
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                                .andExpect(status().isOk());

                // Then
                verify(templateService).update(eq(userId), eq(templateId), dtoCaptor.capture(), any());
                assertThat(dtoCaptor.getValue().getUseMeetingOverview()).isNull();
                assertThat(dtoCaptor.getValue().getUseMeetingContent()).isTrue();
        }

        @Test
        @DisplayName("GET 템플릿 목록 - 서비스 isDefault 값이 API 응답으로 보존되고 동일 응답 내 default는 1개 이하")
        void testListTemplates_MapsIsDefaultAndKeepsSingleDefaultInvariant() {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                Pageable pageable = PageRequest.of(0, 20);
                TemplateDto defaultTemplate = TemplateDto.builder()
                                .id(10L)
                                .name("기본 양식")
                                .isDefault(true)
                                .build();
                TemplateDto userTemplate = TemplateDto.builder()
                                .id(11L)
                                .name("사용자 양식")
                                .isDefault(false)
                                .build();
                Page<TemplateDto> templatePage = new PageImpl<>(List.of(defaultTemplate, userTemplate), pageable, 2);

                when(templateService.list(eq(userId), eq("keyword"), eq("개발팀"), eq((Long) null), eq(pageable))).thenReturn(templatePage);

                // When
                ResponseEntity<RestResponse<meetings.common.controller.PageResponse<meetings.template.controller.model.TemplateResponse>>> response = templateController
                                .listTemplates("keyword", "개발팀", null, pageable, authentication);

                // Then
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                List<meetings.template.controller.model.TemplateResponse> results = response.getBody().getBody().getResults();

                assertThat(results).hasSize(2);
                assertThat(results).extracting(meetings.template.controller.model.TemplateResponse::getIsDefault)
                                .containsExactly(true, false);
                assertThat(results.stream().filter(item -> Boolean.TRUE.equals(item.getIsDefault())).count()).isLessThanOrEqualTo(1L);

                verify(templateService).list(eq(userId), eq("keyword"), eq("개발팀"), eq((Long) null), eq(pageable));
        }

        @Test
        @DisplayName("PATCH 템플릿 - 서비스에서 승격된 default 상태가 API 응답에 반영됨")
        void testPatchTemplate_ResponseReflectsDefaultPromotion() {
                // Given
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                TemplateUpdateRequest request = TemplateUpdateRequest.builder().isDefault(true).build();
                TemplateDto responseDto = TemplateDto.builder()
                                .id(templateId)
                                .name("업데이트된 기본 양식")
                                .isDefault(true)
                                .build();

                when(templateService.update(eq(userId), eq(templateId), any(TemplateUpdateRequestDto.class), any()))
                                .thenReturn(responseDto);

                // When
                ResponseEntity<RestResponse<meetings.template.controller.model.TemplateResponse>> response = templateController
                                .patchTemplate(templateId, request, authentication);

                // Then
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(response.getBody()).isNotNull();
                assertThat(response.getBody().getBody()).isNotNull();
                assertThat(response.getBody().getBody().getIsDefault()).isTrue();
                verify(templateService).update(eq(userId), eq(templateId), any(TemplateUpdateRequestDto.class), any());
        }

        @Test
        @DisplayName("POST 템플릿 - 선택한 카테고리 ID를 서비스 DTO로 전달하고 응답에 카테고리를 포함한다")
        void testCreateTemplate_CategoryIdIsPassedAndReturned() throws Exception {
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                TemplateDto serviceDto = TemplateDto.builder()
                                .id(templateId)
                                .name("Category Template")
                                .categoryId(7L)
                                .categoryName("마플회의록")
                                .build();
                ArgumentCaptor<TemplateCreateRequestDto> dtoCaptor = ArgumentCaptor
                                .forClass(TemplateCreateRequestDto.class);

                when(templateService.createWithLogoFile(eq(userId), any(TemplateCreateRequestDto.class), any()))
                                .thenReturn(serviceDto);

                mockMvc.perform(multipart("/api/v1/templates")
                                .principal(authentication)
                                .param("name", "Category Template")
                                .param("categoryId", "7")
                                .param("logPosition", "TOP_LEFT")
                                .param("useMeetingContent", "true")
                                .param("useAuthor", "true")
                                .param("useParticipants", "true")
                                .param("useTitle", "true")
                                .param("useSummary", "true")
                                .param("useDecisions", "true")
                                .param("useFutureSchedule", "true")
                                .param("useMeetingDate", "true"))
                                .andExpect(status().isCreated());

                verify(templateService).createWithLogoFile(eq(userId), dtoCaptor.capture(), any());
                assertThat(dtoCaptor.getValue().getCategoryId()).isEqualTo(7L);
        }

        @Test
        @DisplayName("PATCH 템플릿 - 카테고리 변경과 해제 의도를 서비스 DTO로 전달한다")
        void testPatchTemplate_CategoryUpdateFieldsArePassed() throws Exception {
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                TemplateDto responseDto = TemplateDto.builder()
                                .id(templateId)
                                .name("Category Updated")
                                .categoryId(7L)
                                .categoryName("마플회의록")
                                .build();
                ArgumentCaptor<TemplateUpdateRequestDto> dtoCaptor = ArgumentCaptor
                                .forClass(TemplateUpdateRequestDto.class);

                when(templateService.update(eq(userId), eq(templateId), any(TemplateUpdateRequestDto.class), any()))
                                .thenReturn(responseDto);

                mockMvc.perform(multipart(HttpMethod.PATCH, "/api/v1/templates/{id}", templateId)
                                .principal(authentication)
                                .param("categoryId", "7")
                                .param("clearCategory", "false")
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                                .andExpect(status().isOk());

                verify(templateService).update(eq(userId), eq(templateId), dtoCaptor.capture(), any());
                assertThat(dtoCaptor.getValue().getCategoryId()).isEqualTo(7L);
                assertThat(dtoCaptor.getValue().getClearCategory()).isFalse();
        }

        @Test
        @DisplayName("GET 템플릿 목록 - 카테고리 필터를 서비스에 전달한다")
        void testListTemplates_CategoryFilterIsPassedToService() {
                Claims claims = mock(Claims.class);
                when(claims.get("user_id", Long.class)).thenReturn(userId);
                when(authentication.getDetails()).thenReturn(claims);

                Pageable pageable = PageRequest.of(0, 20);
                Page<TemplateDto> templatePage = new PageImpl<>(List.of(), pageable, 0);
                when(templateService.list(eq(userId), eq(null), eq(null), eq(7L), eq(pageable))).thenReturn(templatePage);

                ResponseEntity<RestResponse<meetings.common.controller.PageResponse<meetings.template.controller.model.TemplateResponse>>> response = templateController
                                .listTemplates(null, null, 7L, pageable, authentication);

                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                verify(templateService).list(userId, null, null, 7L, pageable);
        }
}
