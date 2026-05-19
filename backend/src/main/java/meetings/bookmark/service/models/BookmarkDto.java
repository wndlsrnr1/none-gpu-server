package meetings.bookmark.service.models;

import meetings.bookmark.repository.models.Bookmark;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 서비스 계층에서 사용되는 북마크 데이터 전송 객체 (DTO) / Bookmark Data Transfer Object (DTO) used in the service layer.
 * 
 * <p>
 * 맥락: 서비스 계층 내부에서 데이터를 전달하거나 컨트롤러 계층으로 결과를 반환할 때 사용됩니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>엔티티와 서비스 계층 간의 결합도 감소</li>
 *   <li>필요한 데이터만 선택적으로 전달</li>
 *   <li>엔티티 구조 변경이 상위 계층에 미치는 영향 방지</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Entity -> BookmarkDto -> Controller/Response
 *
 * <p>
 * 부작용: 없음 (순수 데이터 전달 객체)
 * 
 * <p>
 * This DTO is used to transfer data within the service layer.
 * Using DTOs instead of entity objects directly:
 * <ul>
 * <li>Reduces coupling between entities and the service layer</li>
 * <li>Allows selective transfer of only necessary data</li>
 * <li>Prevents changes to entity internal structure from affecting the service
 * layer</li>
 * </ul>
 * 
 * <p>
 * This DTO is only used in the service layer; controllers use
 * {@link meetings.bookmark.controller.models.BookmarkResponse}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookmarkDto {

    /** Unique identifier of the bookmark. */
    private Long id;

    /** ID of the user who registered the bookmark. */
    private Long userId;

    /** ID of the product that was bookmarked. */
    private Long productId;

    /** Time when the bookmark was created. */
    private LocalDateTime createdAt;

    /**
     * Static factory method that creates a DTO object from an entity object.
     * 
     * <p>
     * This method copies all fields from the entity to the DTO.
     * 
     * <p>
     * Design principles:
     * <ul>
     * <li>Ensures domain entity ({@link Bookmark}) does not depend on DTO</li>
     * <li>Handles conversion logic from entity to DTO</li>
     * <li>Maintains correct dependency direction (domain → DTO)</li>
     * </ul>
     * 
     * <p>
     * Usage example:
     * 
     * <pre>{@code
     * Bookmark bookmark = bookmarkRepository.findById(1L).orElseThrow();
     * BookmarkDto dto = BookmarkDto.of(bookmark);
     * }</pre>
     * 
     * @param bookmark Bookmark entity object to convert (must not be null)
     * @return DTO object with copied entity data (not null)
     */
    public static BookmarkDto of(Bookmark bookmark) {
        return BookmarkDto.builder()
                .id(bookmark.getId())
                .userId(bookmark.getUserId())
                .productId(bookmark.getProductId())
                .createdAt(bookmark.getCreatedAt())
                .build();
    }
}
