package meetings.product.service;

import lombok.RequiredArgsConstructor;
import meetings.common.exception.ClientException;
import meetings.common.exception.ErrorCode;
import meetings.global.enums.ResourceType;
import meetings.product.entity.Product;
import meetings.product.repository.ProductRepository;
import meetings.product.service.model.ProductDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementation of ProductService.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    @Override
    public ProductDto getProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND, "Product not found: " + id));
        return ProductDto.of(product);
    }

    @Override
    public Page<ProductDto> searchProducts(String keyword, ResourceType resourceType, Pageable pageable) {
        return productRepository.findAllWithFilters(keyword, resourceType, pageable)
                .map(ProductDto::of);
    }
}
