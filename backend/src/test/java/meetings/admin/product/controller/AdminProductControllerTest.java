package meetings.admin.product.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import meetings.admin.product.controller.model.AdminProductCreateRequest;
import meetings.admin.product.controller.model.AdminProductUpdateRequest;
import meetings.admin.product.service.AdminProductService;
import meetings.common.exception.ControllerExceptionHandler;
import meetings.global.enums.ResourceType;
import meetings.product.service.model.ProductDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
public class AdminProductControllerTest {

    private MockMvc mockMvc;

    private ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AdminProductService adminProductService;

    @InjectMocks
    private AdminProductController adminProductController;

    private ProductDto productDto;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(adminProductController)
                .setControllerAdvice(new ControllerExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();

        productDto = ProductDto.builder()
                .id(1L)
                .name("Test Product")
                .amount(new BigDecimal("100"))
                .price(new BigDecimal("10000"))
                .resourceType(ResourceType.CREDIT)
                .build();
    }

    @Test
    void testCreateProduct_Success() throws Exception {
        // Given
        AdminProductCreateRequest request = AdminProductCreateRequest.builder()
                .name("Test Product")
                .amount(new BigDecimal("100"))
                .price(new BigDecimal("10000"))
                .resourceType(ResourceType.CREDIT)
                .build();

        when(adminProductService.createProduct(any())).thenReturn(productDto);

        // When & Then
        mockMvc.perform(post("/api/v1/admin/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.body.name").value("Test Product"));
    }

    @Test
    void testUpdateProduct_Success() throws Exception {
        // Given
        AdminProductUpdateRequest request = AdminProductUpdateRequest.builder()
                .name("Updated Product")
                .amount(new BigDecimal("200"))
                .price(new BigDecimal("20000"))
                .resourceType(ResourceType.STORAGE_BYTE)
                .build();

        when(adminProductService.updateProduct(eq(1L), any())).thenReturn(productDto);

        // When & Then
        mockMvc.perform(put("/api/v1/admin/products/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.name").value("Test Product"));
    }

    @Test
    void testDeleteProduct_Success() throws Exception {
        // When & Then
        mockMvc.perform(delete("/api/v1/admin/products/1"))
                .andExpect(status().isOk());
    }

    @Test
    void testCreateProduct_ValidationFailure() throws Exception {
        // Given
        AdminProductCreateRequest request = AdminProductCreateRequest.builder()
                .name("") // Invalid: blank name
                .amount(new BigDecimal("-100")) // Invalid: negative amount
                .price(null) // Invalid: null price
                .build();

        // When & Then
        mockMvc.perform(post("/api/v1/admin/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testUpdateProduct_NotFound() throws Exception {
        // Given
        AdminProductUpdateRequest request = AdminProductUpdateRequest.builder()
                .name("Updated Product")
                .amount(new BigDecimal("200"))
                .price(new BigDecimal("20000"))
                .resourceType(ResourceType.STORAGE_BYTE)
                .build();

        when(adminProductService.updateProduct(eq(1L), any()))
                .thenThrow(new meetings.common.exception.ClientException(meetings.common.exception.ErrorCode.NOT_FOUND, "Product not found"));

        // When & Then
        mockMvc.perform(put("/api/v1/admin/products/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void testDeleteProduct_NotFound() throws Exception {
        // Given
        doThrow(new meetings.common.exception.ClientException(meetings.common.exception.ErrorCode.NOT_FOUND, "Product not found"))
                .when(adminProductService).deleteProduct(1L);

        // When & Then
        mockMvc.perform(delete("/api/v1/admin/products/1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testListProducts_Success() throws Exception {
        // Given
        Pageable pageable = PageRequest.of(0, 20);
        Page<ProductDto> productPage = new PageImpl<>(Collections.singletonList(productDto));
        when(adminProductService.listProducts(any(), any(), any())).thenReturn(productPage);

        // When & Then
        mockMvc.perform(get("/api/v1/admin/products")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.results[0].name").value("Test Product"));
    }
}
