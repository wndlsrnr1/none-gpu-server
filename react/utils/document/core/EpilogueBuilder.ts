import { Paragraph, TextRun, BorderStyle } from 'docx';
import { DocumentSection, DocumentContext } from '../types';
import {
  FONTS,
  FONT_SIZES,
  COLORS,
  SPACING,
  DEFAULT_VALUES,
} from '../constants';

export interface EpilogueContent {
  generatedByText: string;
  templateName: string;
}

export class EpilogueBuilder implements DocumentSection {
  readonly id = 'epilogue';
  readonly title = '결미';

  private content: EpilogueContent;

  constructor(context: DocumentContext) {
    this.content = {
      generatedByText: DEFAULT_VALUES.GENERATED_BY,
      templateName: context.meeting.templateName || DEFAULT_VALUES.DEFAULT_TEMPLATE,
    };
  }

  /**
   * 구분선과 함께 자동 생성 문구를 렌더링합니다
   */
  private createEpilogueParagraph(): Paragraph {
    return new Paragraph({
      spacing: { before: SPACING.LARGE_GAP * 1.5, after: SPACING.PARAGRAPH },
      border: {
        top: {
          style: BorderStyle.SINGLE,
          size: 4,
          color: COLORS.BORDER,
        },
      },
      children: [
        new TextRun({
          text: this.content.generatedByText,
          size: FONT_SIZES.FOOTER,
          color: COLORS.LIGHT_GRAY,
          font: FONTS.DEFAULT,
        }),
        new TextRun({
          text: '\t',
          size: FONT_SIZES.FOOTER,
        }),
        new TextRun({
          text: this.content.templateName,
          size: FONT_SIZES.FOOTER,
          color: COLORS.LIGHT_GRAY,
          font: FONTS.DEFAULT,
        }),
      ],
      tabStops: [{ type: 'right', position: 9500 }],
    });
  }

  /**
   * DOCX 형식으로 결미 섹션을 렌더링합니다
   */
  renderDOCX(): Paragraph[] {
    const paragraphs: Paragraph[] = [];

    paragraphs.push(new Paragraph({ text: '', spacing: { after: 600 } }));
    paragraphs.push(this.createEpilogueParagraph());

    return paragraphs;
  }

  /**
   * HTML 형식으로 결미 섹션을 렌더링합니다
   */
  renderHTML(): string {
    return `
<div class="epilogue" style="margin-top: 60px; padding-top: 16px; border-top: 1px solid #${COLORS.BORDER};">
  <div style="color: #${COLORS.LIGHT_GRAY}; font-size: 12px;">
    <span>${this.content.generatedByText}</span>
    <span style="float: right;">${this.escapeHtml(this.content.templateName)}</span>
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
 * EpilogueBuilder를 생성하는 팩토리 함수
 */
export function createEpilogueBuilder(context: DocumentContext): EpilogueBuilder {
  return new EpilogueBuilder(context);
}
