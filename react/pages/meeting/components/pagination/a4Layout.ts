import { CSSProperties } from "react";
import { MEETING_LAYOUT_CONTRACT } from "./layoutContract";

export const A4_WIDTH_MM = MEETING_LAYOUT_CONTRACT.page.widthMm;
export const A4_HEIGHT_MM = MEETING_LAYOUT_CONTRACT.page.heightMm;
export const A4_PAGE_GAP_MM = MEETING_LAYOUT_CONTRACT.page.gapMm;

export const A4_PADDING_X_MM = MEETING_LAYOUT_CONTRACT.page.margin.leftMm;
export const A4_PADDING_TOP_MM = MEETING_LAYOUT_CONTRACT.page.margin.topMm;
export const A4_PADDING_BOTTOM_MM = MEETING_LAYOUT_CONTRACT.page.margin.bottomMm;

export const A4_CONTENT_HEIGHT_MM =
  A4_HEIGHT_MM - A4_PADDING_TOP_MM - A4_PADDING_BOTTOM_MM;

// Estimated vertical space used by title/date/author block on first page.
export const FIRST_PAGE_HEADER_RESERVED_MM =
  MEETING_LAYOUT_CONTRACT.pagination.firstPageHeaderReservedMm;

// Estimated vertical space used by footer on the last page.
export const LAST_PAGE_FOOTER_RESERVED_MM =
  MEETING_LAYOUT_CONTRACT.pagination.lastPageFooterReservedMm;

export const FIRST_PAGE_SECTION_CAPACITY_MM =
  A4_CONTENT_HEIGHT_MM - FIRST_PAGE_HEADER_RESERVED_MM;
export const NEXT_PAGE_SECTION_CAPACITY_MM =
  A4_CONTENT_HEIGHT_MM - LAST_PAGE_FOOTER_RESERVED_MM;

export const getZoomStyle = (zoomLevel: number): CSSProperties => ({
  transform: `scale(${zoomLevel})`,
  transformOrigin: "top center",
});
