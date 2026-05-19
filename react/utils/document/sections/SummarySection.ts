import { Paragraph } from 'docx';
import { BaseSection } from './BaseSection';
import { parseMarkdownToParagraphs, parseMarkdownToHTML } from '../helpers/markdownHelper';

/**
 * 주요 요약 섹션 - 회의 내용의 주요 요약을 마크다운 형식으로 표시
 *
 * 마크다운 지원을 통해 서식이 있는 텍스트를 렌더링합니다.
 */
export class SummarySection extends BaseSection {
  id = 'summary';
  title = '주요 요약';

  renderDOCX(): Paragraph[] {
    const paragraphs: Paragraph[] = [];
    paragraphs.push(this.createSectionTitle(this.title));

    const summaryText = this.context.meeting.summary || '';
    const markdownParagraphs = parseMarkdownToParagraphs(summaryText);
    paragraphs.push(...markdownParagraphs);

    return paragraphs;
  }

  renderHTML(): string {
    const summaryText = this.context.meeting.summary || '';
    const htmlContent = parseMarkdownToHTML(summaryText);

    return `
      <div class="section">
        <h2 class="section-title">${this.title}</h2>
        <div class="section-content markdown-content">
          ${htmlContent}
        </div>
      </div>
    `;
  }
}
