package meetings.minutes.service.document.layout;

import meetings.minutes.service.document.layout.contract.LayoutContract;
import meetings.minutes.service.document.layout.contract.LayoutContractLoader;

/**
 * PDF 전용 페이지 레이아웃 SSOT 상수다.
 *
 * <p>페이지 여백, 첫 페이지 메타 예약 높이, 헤더/푸터 예약 높이를
 * PDF 페이지네이션과 HTML 빌더에서 공통으로 사용한다.
 */
public final class PdfLayoutSpec {

    private PdfLayoutSpec() {
    }

    private static final LayoutContract CONTRACT = LayoutContractLoader.loadDefault();

    public static final int A4_WIDTH_MM = CONTRACT.page().widthMm();
    public static final int A4_HEIGHT_MM = CONTRACT.page().heightMm();

    public static final int PAGE_MARGIN_LEFT_RIGHT_MM = CONTRACT.page().margin().leftMm();
    public static final int PAGE_MARGIN_TOP_MM = CONTRACT.page().margin().topMm();
    public static final int PAGE_MARGIN_BOTTOM_MM = CONTRACT.page().margin().bottomMm();

    public static final int FIRST_PAGE_META_RESERVED_MM = CONTRACT.pagination().firstPageMetaReservedMm();
    public static final int PAGE_HEADER_RESERVED_MM = 10;
    public static final int PAGE_FOOTER_RESERVED_MM = CONTRACT.pagination().lastPageFooterReservedMm();

    public static final int CONTENT_HEIGHT_MM = A4_HEIGHT_MM - PAGE_MARGIN_TOP_MM - PAGE_MARGIN_BOTTOM_MM;
    public static final int FIRST_PAGE_SECTION_CAPACITY_MM = CONTENT_HEIGHT_MM - FIRST_PAGE_META_RESERVED_MM;
    public static final int NEXT_PAGE_SECTION_CAPACITY_MM = CONTENT_HEIGHT_MM;
    public static final int PAGINATION_SAFETY_BUFFER_MM = 2;

    public static final int SECTION_CHUNK_CHAR_LIMIT = CONTRACT.pagination().sectionChunkCharLimit();

    public static final int TITLE_FONT_SIZE_PX = CONTRACT.typography().titlePx();
    public static final int AUTHOR_FONT_SIZE_PX = CONTRACT.typography().authorPx();

    public static final int PDF_LOGO_HEIGHT_MM = CONTRACT.logo().heightMm();
    public static final int PDF_LOGO_MAX_WIDTH_MM = CONTRACT.logo().widthMm();
    public static final int PDF_LOGO_TOP_ADJUSTMENT_MM = 8;

    public static final int BODY_TEXT_BASE_MM = 18;
    public static final int BODY_TEXT_CHARS_PER_LINE = 52;
    public static final int BODY_TEXT_LINE_HEIGHT_MM = 5;
    public static final int BODY_TEXT_MAX_MM = 170;

    public static final int MEETING_OVERVIEW_BASE_MM = 20;
    public static final int MEETING_OVERVIEW_MAX_MM = 120;

    public static final int PARTICIPANTS_BASE_MM = 16;
    public static final int PARTICIPANTS_ROW_MM = 8;
    public static final int PARTICIPANTS_PER_ROW = 4;

    public static final int DECISION_BASE_MM = 11;
    public static final int DECISION_CHARS_PER_LINE = 56;
    public static final int DECISION_LINE_HEIGHT_MM = 4;
    public static final int DECISION_MAX_MM = 24;

    public static final int SCHEDULE_TITLE_BASE_MM = 13;
    public static final int SCHEDULE_TITLE_CHARS_PER_LINE = 40;
    public static final int SCHEDULE_TITLE_LINE_HEIGHT_MM = 4;
    public static final int SCHEDULE_TITLE_MAX_MM = 34;
    public static final int SCHEDULE_METADATA_ITEM_MM = 4;
    public static final int SCHEDULE_CARD_PADDING_MM = 6;
    public static final int SCHEDULE_MIN_MM = 24;
    public static final int SCHEDULE_MAX_MM = 48;
}
