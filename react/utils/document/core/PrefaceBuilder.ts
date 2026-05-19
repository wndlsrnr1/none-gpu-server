import { Paragraph, TextRun, AlignmentType, BorderStyle } from 'docx';
import { DocumentSection, DocumentContext, TextStyleOptions } from '../types';
import {
  FONTS,
  FONT_SIZES,
  COLORS,
  SPACING,
  DEFAULT_VALUES,
  ALIGNMENT_MAP,
} from '../constants';
import { formatDate } from '../helpers/dateHelper';

export interface PrefaceContent {
  title: string;
  meetingDate: string;
  departmentName?: string;
  authorName: string;
  logoPosition?: string;
}

export class PrefaceBuilder implements DocumentSection {
  readonly id = 'preface';
  readonly title = '머리말';

  private content: PrefaceContent;

  constructor(context: DocumentContext) {
    this.content = {
      title: context.meeting.title || DEFAULT_VALUES.DEFAULT_TITLE,
      meetingDate: context.formattedDate,
      departmentName: context.meeting.departmentName,
      authorName: context.authorName,
      logoPosition: context.meeting.logoPosition,
    };
  }

  /**
   * 회의 제목을 렌더링합니다 (중앙 정렬, 큰 폰트)
   */
  private createTitleParagraph(): Paragraph {
    return new Paragraph({
      alignment: AlignmentType.CENTER,
      spacing: { after: SPACING.LARGE_GAP },
      children: [
        new TextRun({
          text: this.content.title,
          size: FONT_SIZES.TITLE,
          bold: true,
          color: COLORS.BLACK,
          font: FONTS.DEFAULT,
        }),
      ],
    });
  }

  /**
   * 부서명을 렌더링합니다 (우측 정렬, 브랜드 색상)
   */
  private createDepartmentParagraph(): Paragraph | null {
    if (!this.content.departmentName) {
      return null;
    }

    return new Paragraph({
      alignment: AlignmentType.RIGHT,
      spacing: { after: SPACING.PARAGRAPH },
      children: [
        new TextRun({
          text: this.content.departmentName,
          size: FONT_SIZES.SMALL,
          bold: true,
          color: COLORS.BLUE,
          font: FONTS.DEFAULT,
        }),
      ],
    });
  }

  /**
   * 날짜와 작성자 정보를 렌더링합니다 (하단 테두리 포함)
   */
  private createMetaParagraph(): Paragraph {
    const children: TextRun[] = [
      new TextRun({
        text: this.content.meetingDate,
        size: FONT_SIZES.META_DATE,
        bold: true,
        color: COLORS.BLACK,
        font: FONTS.DEFAULT,
      }),
      new TextRun({
        text: '\t',
        size: FONT_SIZES.META_DATE,
      }),
      new TextRun({
        text: '작성자: ',
        size: FONT_SIZES.META_LABEL,
        bold: true,
        color: COLORS.LIGHT_GRAY,
        font: FONTS.DEFAULT,
      }),
      new TextRun({
        text: this.content.authorName,
        size: FONT_SIZES.META_VALUE,
        bold: true,
        color: COLORS.BLACK,
        font: FONTS.DEFAULT,
      }),
    ];

    return new Paragraph({
      spacing: { after: SPACING.LARGE_GAP },
      border: {
        bottom: {
          style: BorderStyle.SINGLE,
          size: 12,
          color: COLORS.BLACK,
        },
      },
      children,
      tabStops: [{ type: 'right', position: 9500 }],
    });
  }

  /**
   * DOCX 형식으로 머리말 섹션을 렌더링합니다
   */
  renderDOCX(): Paragraph[] {
    const paragraphs: Paragraph[] = [];

    paragraphs.push(this.createTitleParagraph());

    const departmentParagraph = this.createDepartmentParagraph();
    if (departmentParagraph) {
      paragraphs.push(departmentParagraph);
    }

    paragraphs.push(this.createMetaParagraph());

    return paragraphs;
  }

  /**
   * HTML 형식으로 머리말 섹션을 렌더링합니다
   */
  renderHTML(): string {
    const departmentHtml = this.content.departmentName
      ? `<div style="text-align: right; margin-bottom: 8px; color: #${COLORS.BLUE}; font-weight: bold; font-size: 14px;">${this.content.departmentName}</div>`
      : '';

    return `
<div class="preface" style="margin-bottom: 40px;">
  <h1 style="text-align: center; font-size: 28px; font-weight: bold; color: #${COLORS.BLACK}; margin-bottom: 24px;">
    ${this.escapeHtml(this.content.title)}
  </h1>
  ${departmentHtml}
  <div style="border-bottom: 2px solid #${COLORS.BLACK}; padding-bottom: 12px; margin-bottom: 16px;">
    <span style="font-size: 16px; font-weight: bold; color: #${COLORS.BLACK};">${this.content.meetingDate}</span>
    <span style="float: right;">
      <span style="font-size: 12px; color: #${COLORS.LIGHT_GRAY}; font-weight: bold;">작성자: </span>
      <span style="font-size: 16px; font-weight: bold; color: #${COLORS.BLACK};">${this.escapeHtml(this.content.authorName)}</span>
    </span>
    <div style="clear: both;"></div>
  </div>
</div>
    `.trim();
  }

  /**
   * HTML 특수 문자를 이스케이프합니다
   */
  private escapeHtml(text: string): string {
    return text
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }
}

/**
 * PrefaceBuilder를 생성하는 팩토리 함수
 */
export function createPrefaceBuilder(context: DocumentContext): PrefaceBuilder {
  return new PrefaceBuilder(context);
}
