package meetings.common.controller;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

/**
 * Django 스타일의 페이지네이션 응답 래퍼 / Django-style pagination response wrapper.
 * 
 * <p>
 * 맥락: Spring Data JPA의 {@link Page} 객체를 클라이언트가 사용하기 쉬운 JSON 형식(count, next, previous, results)으로 변환합니다.
 *
 * <p>
 * 책임:
 * <ul>
 *   <li>사용자 친화적인 페이지네이션 응답 구조 정의</li>
 *   <li>다음/이전 페이지 URL 자동 생성</li>
 *   <li>전체 아이템 개수 및 현재 페이지 데이터 포함</li>
 * </ul>
 *
 * <p>
 * 데이터 흐름: Page<Entity> -> List<Dto> -> PageResponse -> JSON
 *
 * <p>
 * 부작용: 현재 요청 URL을 기반으로 다음/이전 페이지 링크 생성
 * 
 * <p>
 * This class provides a simple and intuitive pagination response format similar
 * to
 * Django REST Framework's pagination.
 * It wraps Spring Data's Page<T> into a more user-friendly format with count,
 * next, previous, and results fields.
 * 
 * <p>
 * Response structure:
 * <ul>
 * <li>count: Total number of items</li>
 * <li>next: URL to the next page (null if last page)</li>
 * <li>previous: URL to the previous page (null if first page)</li>
 * <li>results: List of items in the current page</li>
 * </ul>
 * 
 * <p>
 * Usage example:
 * 
 * <pre>{@code
 * Page<UserDetailDto> page = userService.listUsers(...);
 * List<UserListResponse> results = page.getContent().stream()
 *     .map(UserListResponse::of)
 *     .collect(Collectors.toList());
 * PageResponse<UserListResponse> response = PageResponse.of(page, results, request);
 * return RestResponse.success(response);
 * }</pre>
 * 
 * @param <T> Type of items in the results list
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {

    /** Total number of items across all pages. */
    private Long count;

    /** URL to the next page (null if this is the last page). */
    private String next;

    /** URL to the previous page (null if this is the first page). */
    private String previous;

    /** List of items in the current page. */
    private List<T> results;

    /**
     * Creates a PageResponse from Spring Data Page and converted results.
     * 
     * <p>
     * This method converts Spring Data's Page<T> into Django-style pagination
     * response.
     * The results list should already be converted to the desired DTO type.
     * 
     * <p>
     * URL generation:
     * <ul>
     * <li>Uses ServletUriComponentsBuilder to build URLs from the current
     * request</li>
     * <li>Preserves all query parameters from the original request</li>
     * <li>Only updates the page parameter for next/previous URLs</li>
     * </ul>
     * 
     * @param <S>     Source type from Page
     * @param <T>     Target type for results
     * @param page    Spring Data Page object (must not be null)
     * @param results Converted results list (must not be null, size should match
     *                page content)
     * @return PageResponse instance with Django-style pagination format
     */
    public static <S, T> PageResponse<T> of(Page<S> page, List<T> results) {
        return PageResponse.<T>builder()
                .count(page.getTotalElements())
                .next(page.hasNext() ? buildNextUrl(page.getNumber() + 1) : null)
                .previous(page.hasPrevious() ? buildPreviousUrl(page.getNumber() - 1) : null)
                .results(results)
                .build();
    }

    /**
     * Builds the next page URL.
     * 
     * <p>
     * This method constructs the URL for the next page by preserving all current
     * query parameters
     * and updating only the page parameter.
     * 
     * @param nextPageNumber Next page number (0-based)
     * @return URL string for the next page
     */
    private static String buildNextUrl(int nextPageNumber) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .replaceQueryParam("page", nextPageNumber)
                .build()
                .toUriString();
    }

    /**
     * Builds the previous page URL.
     * 
     * <p>
     * This method constructs the URL for the previous page by preserving all
     * current
     * query parameters
     * and updating only the page parameter.
     * 
     * @param previousPageNumber Previous page number (0-based)
     * @return URL string for the previous page
     */
    private static String buildPreviousUrl(int previousPageNumber) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .replaceQueryParam("page", previousPageNumber)
                .build()
                .toUriString();
    }
}
