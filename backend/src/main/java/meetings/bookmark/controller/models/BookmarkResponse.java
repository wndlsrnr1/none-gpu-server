package meetings.bookmark.controller.models;

import meetings.bookmark.service.models.BookmarkDto;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 컨트롤러 계층에서 HTTP 응답에 사용되는 북마크 응답 객체 / Bookmark response object used for HTTP responses in the controller layer.
 * 
 * <p>
 * 맥락: 서비스 계층에서 전달받은 DTO를 클라이언트에게 반환할 JSON 형식으로 정의합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>HTTP 응답 바디의 JSON 구조 정의</li>
 *   <li>서비스 계층의 DTO를 컨트롤러 응답 형식으로 변환</li>
 *   <li>클라이언트에게 필요한 데이터만 선택적으로 노출</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: BookmarkDto -> BookmarkResponse -> JSON (HTTP Body)
 *
 * <p>
 * 부작용: 클라이언트에게 노출되는 데이터 필드 결정
 * 
 * <p>
 * This class defines the data structure to be included in REST API response
 * bodies.
 * 
 * <p>
 * Response object responsibilities:
 * <ul>
 * <li>Defines JSON structure for HTTP response body</li>
 * <li>Converts service layer DTOs to controller response format</li>
 * <li>Exposes only necessary data to clients</li>
 * </ul>
 * 
 * <p>
 * This class receives {@link BookmarkDto} from the service layer and
 * converts it to controller response format. Reasons for this two-step
 * approach:
 * <ul>
 * <li>Separates responsibilities between service and controller layers</li>
 * <li>Allows independent management of data structures needed by each
 * layer</li>
 * <li>Only the controller layer needs modification when response format changes
 * in the future</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "북마크 응답 정보 / Bookmark response information")
public class BookmarkResponse {

    /** Unique identifier of the bookmark. */
    @Schema(description = "북마크 고유 식별자 / Unique identifier of the bookmark", example = "1")
    private Long id;

    /** ID of the user who registered the bookmark. */
    @Schema(description = "북마크를 등록한 사용자 ID / ID of the user who registered the bookmark", example = "123")
    private Long userId;

    /** ID of the product that was bookmarked. */
    @Schema(description = "북마크된 상품 ID / ID of the product that was bookmarked", example = "456")
    private Long productId;

    /** Time when the bookmark was created. */
    @Schema(description = "북마크 생성 시각 / Time when the bookmark was created", example = "2024-01-01T00:00:00")
    private LocalDateTime createdAt;

    /**
     * Static factory method that creates a controller response object from a
     * service layer DTO.
     * 
     * <p>
     * This method receives {@link BookmarkDto} from the service layer and
     * converts it to {@link BookmarkResponse} controller response format.
     * 
     * <p>
     * Conversion process:
     * <ul>
     * <li>Copies all fields from DTO to response object</li>
     * <li>Can perform data format conversion if needed</li>
     * </ul>
     * 
     * <p>
     * Usage example:
     * 
     * <pre>{@code
     * BookmarkDto dto = bookmarkService.registerBookmark(userId, productId);
     * BookmarkResponse response = BookmarkResponse.of(dto);
     * return RestResponse.success(response);
     * }</pre>
     * 
     * @param bookmarkDto Service layer DTO object to convert (must not be null)
     * @return Response object with copied DTO data (not null)
     */
    public static BookmarkResponse of(BookmarkDto bookmarkDto) {
        return BookmarkResponse.builder()
                .id(bookmarkDto.getId())
                .userId(bookmarkDto.getUserId())
                .productId(bookmarkDto.getProductId())
                .createdAt(bookmarkDto.getCreatedAt())
                .build();
    }
}
