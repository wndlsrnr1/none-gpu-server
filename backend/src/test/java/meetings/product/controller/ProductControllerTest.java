package meetings.product.controller;

import meetings.common.exception.ControllerExceptionHandler;
import meetings.global.enums.ResourceType;
import meetings.product.service.ProductService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
public class ProductControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ProductService productService;

    @InjectMocks
    private ProductController productController;

    private ProductDto productDto;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(productController)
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
    void testGetProduct_Success() throws Exception {
        // Given
        when(productService.getProduct(1L)).thenReturn(productDto);

        // When & Then
        mockMvc.perform(get("/api/v1/products/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.id").value(1L))
                .andExpect(jsonPath("$.body.name").value("Test Product"));
    }

    @Test
    void testGetProduct_NotFound() throws Exception {
        // Given
        when(productService.getProduct(1L))
                .thenThrow(new meetings.common.exception.ClientException(meetings.common.exception.ErrorCode.NOT_FOUND, "Product not found"));

        // When & Then
        mockMvc.perform(get("/api/v1/products/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void testGetProducts_WithFilters() throws Exception {
        // Given
        Pageable pageable = PageRequest.of(0, 20);
        Page<ProductDto> productPage = new PageImpl<>(Collections.singletonList(productDto));
        when(productService.searchProducts(eq("Test"), eq(ResourceType.CREDIT), any())).thenReturn(productPage);

        // When & Then
        mockMvc.perform(get("/api/v1/products")
                .param("keyword", "Test")
                .param("resourceType", "CREDIT")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.results[0].name").value("Test Product"));
    }

    @Test
    void testGetProducts_Success() throws Exception {
        // Given
        Pageable pageable = PageRequest.of(0, 20);
        Page<ProductDto> productPage = new PageImpl<>(Collections.singletonList(productDto));
        when(productService.searchProducts(any(), any(), any())).thenReturn(productPage);

        // When & Then
        mockMvc.perform(get("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.results[0].name").value("Test Product"));
    }
}
