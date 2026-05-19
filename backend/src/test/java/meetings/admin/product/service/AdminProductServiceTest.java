package meetings.admin.product.service;

import meetings.common.exception.ClientException;
import meetings.global.enums.ResourceType;
import meetings.product.entity.Product;
import meetings.product.repository.ProductRepository;
import meetings.product.service.model.ProductDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ActiveProfiles("test")
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = { AdminProductServiceImpl.class })
public class AdminProductServiceTest {

    @MockBean
    private ProductRepository productRepository;

    @Autowired
    private AdminProductService adminProductService;

    private Product product;
    private ProductDto productDto;

    @BeforeEach
    void setUp() {
        product = Product.builder()
                .id(1L)
                .name("Test Product")
                .amount(new BigDecimal("100"))
                .price(new BigDecimal("10000"))
                .resourceType(ResourceType.CREDIT)
                .build();

        productDto = ProductDto.builder()
                .name("Test Product")
                .amount(new BigDecimal("100"))
                .price(new BigDecimal("10000"))
                .resourceType(ResourceType.CREDIT)
                .build();
    }

    @Test
    void testCreateProduct_Success() {
        // Given
        when(productRepository.existsByName(any())).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenReturn(product);

        // When
        ProductDto result = adminProductService.createProduct(productDto);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo(productDto.getName());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void testCreateProduct_DuplicateName() {
        // Given
        when(productRepository.existsByName(any())).thenReturn(true);

        // When & Then
        assertThrows(ClientException.class, () -> adminProductService.createProduct(productDto));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void testUpdateProduct_Success() {
        // Given
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.existsByName(any())).thenReturn(false);

        ProductDto updateDto = ProductDto.builder()
                .name("Updated Product")
                .amount(new BigDecimal("200"))
                .price(new BigDecimal("20000"))
                .resourceType(ResourceType.STORAGE_BYTE)
                .build();

        // When
        ProductDto result = adminProductService.updateProduct(1L, updateDto);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Updated Product");
        verify(productRepository).findById(1L);
    }

    @Test
    void testUpdateProduct_SameName_NoDuplicateCheck() {
        // Given
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        
        // Same name as existing product
        ProductDto updateDto = ProductDto.builder()
                .name("Test Product") 
                .amount(new BigDecimal("200"))
                .price(new BigDecimal("20000"))
                .resourceType(ResourceType.CREDIT)
                .build();

        // When
        ProductDto result = adminProductService.updateProduct(1L, updateDto);

        // Then
        assertThat(result).isNotNull();
        // Should not call existsByName because name is not changed
        verify(productRepository, never()).existsByName(any());
        verify(productRepository).findById(1L);
    }

    @Test
    void testUpdateProduct_DuplicateNameWhenChanged() {
        // Given
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.existsByName("New Duplicate Name")).thenReturn(true);

        ProductDto updateDto = ProductDto.builder()
                .name("New Duplicate Name")
                .amount(new BigDecimal("200"))
                .price(new BigDecimal("20000"))
                .resourceType(ResourceType.CREDIT)
                .build();

        // When & Then
        assertThrows(ClientException.class, () -> adminProductService.updateProduct(1L, updateDto));
        verify(productRepository).findById(1L);
        verify(productRepository).existsByName("New Duplicate Name");
    }

    @Test
    void testUpdateProduct_NotFound() {
        // Given
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        ProductDto updateDto = ProductDto.builder()
                .name("Updated Product")
                .build();

        // When & Then
        assertThrows(ClientException.class, () -> adminProductService.updateProduct(1L, updateDto));
        verify(productRepository).findById(1L);
    }

    @Test
    void testDeleteProduct_Success() {
        // Given
        when(productRepository.existsById(1L)).thenReturn(true);

        // When
        adminProductService.deleteProduct(1L);

        // Then
        verify(productRepository).deleteById(1L);
    }

    @Test
    void testDeleteProduct_NotFound() {
        // Given
        when(productRepository.existsById(1L)).thenReturn(false);

        // When & Then
        assertThrows(ClientException.class, () -> adminProductService.deleteProduct(1L));
        verify(productRepository).existsById(1L);
        verify(productRepository, never()).deleteById(any());
    }

    @Test
    void testListProducts_Success() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> productPage = new PageImpl<>(Collections.singletonList(product));
        when(productRepository.findAllWithFilters(any(), any(), eq(pageable))).thenReturn(productPage);

        // When
        Page<ProductDto> result = adminProductService.listProducts(null, null, pageable);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(productRepository).findAllWithFilters(null, null, pageable);
    }

    @Test
    void testListProducts_WithPagination() {
        // Given
        int pageSize = 5;
        Pageable pageable = PageRequest.of(1, pageSize); // 2nd page
        Page<Product> productPage = new PageImpl<>(Collections.singletonList(product));
        when(productRepository.findAllWithFilters(any(), any(), eq(pageable))).thenReturn(productPage);

        // When
        Page<ProductDto> result = adminProductService.listProducts(null, null, pageable);

        // Then
        assertThat(result).isNotNull();
        verify(productRepository).findAllWithFilters(null, null, pageable);
    }
}
