package meetings.product.service;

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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ActiveProfiles("test")
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = { ProductServiceImpl.class })
public class ProductServiceTest {

    @MockBean
    private ProductRepository productRepository;

    @Autowired
    private ProductService productService;

    private Product product;

    @BeforeEach
    void setUp() {
        product = Product.builder()
                .id(1L)
                .name("Test Product")
                .amount(new BigDecimal("100"))
                .price(new BigDecimal("10000"))
                .resourceType(ResourceType.CREDIT)
                .build();
    }

    @Test
    void testGetProduct_Success() {
        // Given
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        // When
        ProductDto result = productService.getProduct(1L);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Test Product");
        verify(productRepository).findById(1L);
    }

    @Test
    void testGetProduct_NotFound() {
        // Given
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ClientException.class, () -> productService.getProduct(1L));
        verify(productRepository).findById(1L);
    }

    @Test
    void testSearchProducts_Success() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> productPage = new PageImpl<>(Collections.singletonList(product));
        when(productRepository.findAllWithFilters(any(), any(), eq(pageable))).thenReturn(productPage);

        // When
        Page<ProductDto> result = productService.searchProducts(null, null, pageable);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getName()).isEqualTo("Test Product");
        verify(productRepository).findAllWithFilters(null, null, pageable);
    }

    @Test
    void testSearchProducts_WithKeyword() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> productPage = new PageImpl<>(Collections.singletonList(product));
        when(productRepository.findAllWithFilters(eq("Test"), any(), eq(pageable))).thenReturn(productPage);

        // When
        Page<ProductDto> result = productService.searchProducts("Test", null, pageable);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(productRepository).findAllWithFilters("Test", null, pageable);
    }

    @Test
    void testSearchProducts_WithResourceType() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> productPage = new PageImpl<>(Collections.singletonList(product));
        when(productRepository.findAllWithFilters(any(), eq(ResourceType.CREDIT), eq(pageable))).thenReturn(productPage);

        // When
        Page<ProductDto> result = productService.searchProducts(null, ResourceType.CREDIT, pageable);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(productRepository).findAllWithFilters(null, ResourceType.CREDIT, pageable);
    }

    @Test
    void testSearchProducts_WithBothFilters() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> productPage = new PageImpl<>(Collections.singletonList(product));
        when(productRepository.findAllWithFilters(eq("Test"), eq(ResourceType.CREDIT), eq(pageable))).thenReturn(productPage);

        // When
        Page<ProductDto> result = productService.searchProducts("Test", ResourceType.CREDIT, pageable);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(productRepository).findAllWithFilters("Test", ResourceType.CREDIT, pageable);
    }

    @Test
    void testSearchProducts_EmptyResult() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> emptyPage = new PageImpl<>(Collections.emptyList());
        when(productRepository.findAllWithFilters(any(), any(), eq(pageable))).thenReturn(emptyPage);

        // When
        Page<ProductDto> result = productService.searchProducts("NonExistent", null, pageable);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getContent()).isEmpty();
        verify(productRepository).findAllWithFilters("NonExistent", null, pageable);
    }
}
