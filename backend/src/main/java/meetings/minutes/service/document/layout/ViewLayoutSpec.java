package meetings.minutes.service.document.layout;

import meetings.minutes.service.document.layout.contract.LayoutContract;
import meetings.minutes.service.document.layout.contract.LayoutContractLoader;

/**
 * 뷰 SSOT 기준 문서 레이아웃 상수를 모아둔 유틸 클래스다.
 *
 * <p>호출자/맥락: {@code ViewPaginationEngine}, {@code PdfHtmlTemplateBuilder},
 * DOCX/PDF 렌더러가 공통 규격(A4/여백/용량)을 참조한다.
 *
 * <p>책임:
 * <ul>
 *   <li>A4 크기, 여백, 페이지 간격 등 고정 수치를 단일 소스로 제공한다.</li>
 *   <li>첫 페이지/다음 페이지 섹션 가용 높이 계산식을 제공한다.</li>
 *   <li>장문 섹션 분할 문자 수 한계를 정의한다.</li>
 * </ul>
 *
 * <p>데이터 흐름: 상수 참조 -> 페이지네이션/템플릿 빌더 계산 -> 최종 렌더 결과 반영
 *
 * <p>부작용: 없음
 *
 * <p>아주 친절한 설명: 숫자가 여러 클래스에 흩어지면 프론트와 백엔드 레이아웃이 쉽게 어긋난다.
 * 이 클래스는 규격 값을 한곳으로 모아 변경 비용과 오타 위험을 줄인다.
 */
public final class ViewLayoutSpec {

    private ViewLayoutSpec() {
    }

    private static final LayoutContract CONTRACT = LayoutContractLoader.loadDefault();

    /** A4 페이지 너비(mm)다. */
    public static final int A4_WIDTH_MM = CONTRACT.page().widthMm();
    /** A4 페이지 높이(mm)다. */
    public static final int A4_HEIGHT_MM = CONTRACT.page().heightMm();
    /** 본문 좌우 여백(mm)이다. */
    public static final int A4_PADDING_X_MM = CONTRACT.page().margin().leftMm();
    /** 본문 상단 여백(mm)이다. */
    public static final int A4_PADDING_TOP_MM = CONTRACT.page().margin().topMm();
    /** 본문 하단 여백(mm)이다. */
    public static final int A4_PADDING_BOTTOM_MM = CONTRACT.page().margin().bottomMm();
    /** 페이지 카드 간 시각적 간격(mm)이다. */
    public static final int A4_PAGE_GAP_MM = CONTRACT.page().gapMm();

    /** 첫 페이지 상단 헤더/메타 예약 높이(mm)다. */
    public static final int FIRST_PAGE_HEADER_RESERVED_MM = CONTRACT.pagination().firstPageMetaReservedMm();
    /** 마지막 페이지 하단 푸터 예약 높이(mm)다. */
    public static final int LAST_PAGE_FOOTER_RESERVED_MM = CONTRACT.pagination().lastPageFooterReservedMm();

    /** 일반 페이지 본문 가용 높이(mm)다. */
    public static final int A4_CONTENT_HEIGHT_MM = A4_HEIGHT_MM - A4_PADDING_TOP_MM - A4_PADDING_BOTTOM_MM;
    /** 첫 페이지 섹션 가용 높이(mm)다. */
    public static final int FIRST_PAGE_SECTION_CAPACITY_MM = A4_CONTENT_HEIGHT_MM - FIRST_PAGE_HEADER_RESERVED_MM;
    /** 두 번째 페이지 이후 섹션 가용 높이(mm)다. */
    public static final int NEXT_PAGE_SECTION_CAPACITY_MM = A4_CONTENT_HEIGHT_MM - LAST_PAGE_FOOTER_RESERVED_MM;

    /** 장문 섹션 청크 분할의 기본 문자 한도다. */
    public static final int SECTION_CHUNK_CHAR_LIMIT = CONTRACT.pagination().sectionChunkCharLimit();
}
