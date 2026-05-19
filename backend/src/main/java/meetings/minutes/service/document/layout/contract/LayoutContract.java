package meetings.minutes.service.document.layout.contract;

import java.util.List;

/**
 * 프론트 view 기준 문서 레이아웃 계약 모델이다.
 */
public record LayoutContract(
        String version,
        Page page,
        Pagination pagination,
        Typography typography,
        Logo logo
) {

    public record Page(
            int widthMm,
            int heightMm,
            int gapMm,
            Margin margin
    ) {
    }

    public record Margin(
            int leftMm,
            int rightMm,
            int topMm,
            int bottomMm
    ) {
    }

    public record Pagination(
            int firstPageMetaReservedMm,
            int lastPageFooterReservedMm,
            int sectionChunkCharLimit
    ) {
    }

    public record Typography(
            int titlePx,
            int authorPx
    ) {
    }

    public record Logo(
            int widthMm,
            int heightMm,
            List<String> allowedPositions
    ) {
    }
}
