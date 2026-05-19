import { Paragraph, TextRun } from 'docx';
import { DocumentSection, DocumentContext } from '../types';
import { FONTS, FONT_SIZES, COLORS, SPACING } from '../constants';

/**
 * BaseSection - 모든 섹션의 추상 기본 클래스
 *
 * 공통 유틸리티와 인터페이스 구현을 제공합니다.
 */
export abstract class BaseSection implements DocumentSection {
  abstract id: string;
  abstract title: string;

  protected context: DocumentContext;

  constructor(context: DocumentContext) {
    this.context = context;
  }

  /**
   * 섹션 제목을 위한 Paragraph 생성
   */
  protected createSectionTitle(title: string): Paragraph {
    return new Paragraph({
      children: [
        new TextRun({
          text: title,
          bold: true,
          size: FONT_SIZES.SECTION_TITLE,
          color: COLORS.BLACK,
          font: FONTS.DEFAULT,
        }),
      ],
      spacing: { before: SPACING.SECTION_BEFORE, after: SPACING.SECTION_AFTER },
    });
  }

  /**
   * 빈 상태(정보 없음)를 표시하는 Paragraph 생성
   */
  protected createEmptyStateParagraph(): Paragraph {
    return new Paragraph({
      children: [
        new TextRun({
          text: '정보 없음',
          size: FONT_SIZES.BODY,
          color: COLORS.LIGHT_GRAY,
          italics: true,
          font: FONTS.DEFAULT,
        }),
      ],
      spacing: { after: SPACING.LARGE_GAP },
      indent: { left: SPACING.INDENT },
    });
  }

  /**
   * 일반 텍스트 Paragraph 생성
   */
  protected createTextParagraph(
    text: string,
    options: {
      bold?: boolean;
      color?: string;
      size?: number;
      spacing?: { before?: number; after?: number };
    } = {}
  ): Paragraph {
    const { bold = false, color = COLORS.DARK_GRAY, size = FONT_SIZES.BODY, spacing = { after: SPACING.LARGE_GAP } } = options;

    return new Paragraph({
      children: [
        new TextRun({
          text,
          size,
          color,
          bold,
          font: FONTS.DEFAULT,
        }),
      ],
      spacing,
      indent: { left: SPACING.INDENT },
    });
  }

  /**
   * DOCX 형식으로 섹션 렌더링
   */
  abstract renderDOCX(): Paragraph[];

  /**
   * HTML 형식으로 섹션 렌더링
   */
  abstract renderHTML(): string;
}
