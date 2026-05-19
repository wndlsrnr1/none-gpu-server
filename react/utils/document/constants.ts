import { AlignmentType } from "docx";

export const PAGE_SIZE = {
  MM_WIDTH: 210,
  MM_HEIGHT: 297,
  TWIPS_WIDTH: 11906,
  TWIPS_HEIGHT: 16838,
} as const;

export const PAGE_MARGINS = {
  DOCX_DEFAULT: {
    top: 1440,
    right: 1440,
    bottom: 1440,
    left: 1440,
  },
  PDF_DEFAULT_MM: 25,
  PDF_TOP_EXTRA_MM: 5,
} as const;

export const FONTS = {
  DEFAULT: "Malgun Gothic",
  FALLBACK: "Apple SD Gothic Neo",
  CODE: "Consolas",
} as const;

export const FONT_SIZES = {
  TITLE: 48,
  SECTION_TITLE: 28,
  SECTION_PREFIX: 24,
  META_DATE: 24,
  META_LABEL: 16,
  META_VALUE: 24,
  BODY: 22,
  SMALL: 20,
  FOOTER: 16,
  CODE: 20,
} as const;

export const COLORS = {
  BLACK: "111827",
  DARK_GRAY: "374151",
  GRAY: "6B7280",
  LIGHT_GRAY: "9CA3AF",
  BLUE: "3B82F6",
  LIGHT_BLUE_BG: "EFF6FF",
  CODE_BG: "F3F4F6",
  BORDER: "E5E7EB",
  WHITE: "FFFFFF",
} as const;

export const SPACING = {
  SECTION_BEFORE: 300,
  SECTION_AFTER: 200,
  PARAGRAPH: 100,
  LARGE_GAP: 400,
  BULLET: 50,
  INDENT: 100,
  CODE_INDENT: 200,
} as const;

export const LOGO_CONFIG = {
  DEFAULT_WIDTH: 80,
  DEFAULT_HEIGHT: 40,
  PDF_WIDTH_MM: 50,
  PDF_HEIGHT_MM: 25,
  PDF_OFFSET_MM: 10.6,
  TIMEOUT_MS: 10000,
} as const;

export const ALIGNMENT_MAP = {
  left: AlignmentType.LEFT,
  center: AlignmentType.CENTER,
  right: AlignmentType.RIGHT,
} as const;

export const DEFAULT_SECTIONS = [
  "참석자",
  "회의 개요",
  "주요 요약",
  "결정 사항",
  "향후 일정",
] as const;

export const DEFAULT_VALUES = {
  MISSING_DATA: "정보 없음",
  AUTHOR_FALLBACK: "정보 없음",
  GENERATED_BY: "Meeting Flow 자동 생성",
  DEFAULT_TITLE: "제목 없는 회의",
  DEFAULT_TEMPLATE: "회의록 보고서",
} as const;
