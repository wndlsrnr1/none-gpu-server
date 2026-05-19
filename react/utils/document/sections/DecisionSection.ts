import { Paragraph, TextRun } from 'docx';
import { BaseSection } from './BaseSection';
import { FONT_SIZES, COLORS, FONTS, SPACING } from '../constants';

/**
 * 결정 사항 섹션 - 회의에서 결정된 사항들을 불릿 리스트로 표시
 *
 * 각 결정 사항을 • 기호와 함께 렌더링합니다.
 */
export class DecisionSection extends BaseSection {
  id = 'decisions';
  title = '결정 사항';

  renderDOCX(): Paragraph[] {
    const paragraphs: Paragraph[] = [];
    paragraphs.push(this.createSectionTitle(this.title));

    const decisions = this.context.meeting.decisions;

    if (decisions && decisions.length > 0) {
      for (const decision of decisions) {
        paragraphs.push(
          new Paragraph({
            children: [
              new TextRun({
                text: '• ',
                size: FONT_SIZES.BODY,
                bold: true,
                color: COLORS.BLUE,
                font: FONTS.DEFAULT,
              }),
              new TextRun({
                text: decision,
                size: FONT_SIZES.BODY,
                color: COLORS.BLACK,
                font: FONTS.DEFAULT,
              }),
            ],
            spacing: { before: SPACING.BULLET, after: SPACING.BULLET },
            indent: { left: SPACING.INDENT },
          })
        );
      }
    } else {
      paragraphs.push(this.createEmptyStateParagraph());
    }

    paragraphs.push(new Paragraph({ text: '', spacing: { after: SPACING.LARGE_GAP } }));
    return paragraphs;
  }

  renderHTML(): string {
    const decisions = this.context.meeting.decisions;

    if (!decisions || decisions.length === 0) {
      return `
        <div class="section">
          <h2 class="section-title">${this.title}</h2>
          <p class="section-content empty">정보 없음</p>
        </div>
      `;
    }

    const listItems = decisions
      .map(decision => `<li>${this.escapeHtml(decision)}</li>`)
      .join('');

    return `
      <div class="section">
        <h2 class="section-title">${this.title}</h2>
        <ul class="section-content decision-list">
          ${listItems}
        </ul>
      </div>
    `;
  }

  private escapeHtml(text: string): string {
    return text
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;');
  }
}
