package meetings.admin.product.service;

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
 * 관리자용 상품 서비스 구현체
 *
 * <p>
 * 맥락: AdminProductService 인터페이스의 구현체로, 관리자용 상품 관리 비즈니스 로직을 처리합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>상품 명 중복 체크 등 비즈니스 제약 조건 검증</li>
 *   <li>Repository를 통한 상품 엔티티의 영속성 관리</li>
 *   <li>검색 필터가 포함된 상품 목록 조회 쿼리 실행</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Controller -> AdminProductServiceImpl -> ProductRepository -> DB
 *
 * <p>
 * 부작용: DB의 상품 데이터 CUD 발생
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AdminProductServiceImpl implements AdminProductService {

    private final ProductRepository productRepository;

    @Override
    public ProductDto createProduct(ProductDto productDto) {
        if (productRepository.existsByName(productDto.getName())) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "Product name already exists: " + productDto.getName());
        }

        Product product = Product.builder()
                .name(productDto.getName())
                .amount(productDto.getAmount())
                .price(productDto.getPrice())
                .resourceType(productDto.getResourceType())
                .build();

        Product savedProduct = productRepository.save(product);
        return ProductDto.of(savedProduct);
    }

    @Override
    public ProductDto updateProduct(Long id, ProductDto productDto) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND, "Product not found: " + id));

        // Check name duplication if name is changed
        if (!product.getName().equals(productDto.getName()) && productRepository.existsByName(productDto.getName())) {
            throw new ClientException(ErrorCode.BAD_REQUEST, "Product name already exists: " + productDto.getName());
        }

        product.update(
                productDto.getName(),
                productDto.getAmount(),
                productDto.getPrice(),
                productDto.getResourceType()
        );

        return ProductDto.of(product);
    }

    @Override
    public void deleteProduct(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ClientException(ErrorCode.NOT_FOUND, "Product not found: " + id);
        }
        productRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDto getProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ClientException(ErrorCode.NOT_FOUND, "Product not found: " + id));
        return ProductDto.of(product);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDto> listProducts(String keyword, ResourceType resourceType, Pageable pageable) {
        return productRepository.findAllWithFilters(keyword, resourceType, pageable)
                .map(ProductDto::of);
    }
}
