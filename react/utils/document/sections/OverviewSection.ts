import { Paragraph } from 'docx';
import { BaseSection } from './BaseSection';

/**
 * 회의 개요 섹션 - 회의의 전반적인 개요를 표시
 *
 * 간단한 텍스트 형태로 회의 개요를 렌더링합니다.
 */
export class OverviewSection extends BaseSection {
  id = 'overview';
  title = '회의 개요';

  renderDOCX(): Paragraph[] {
    const paragraphs: Paragraph[] = [];
    paragraphs.push(this.createSectionTitle(this.title));

    const overviewText = this.context.meeting.meetingOverview || '정보 없음';
    paragraphs.push(this.createTextParagraph(overviewText));

    return paragraphs;
  }

  renderHTML(): string {
    const overviewText = this.context.meeting.meetingOverview || '정보 없음';

    return `
      <div class="section">
        <h2 class="section-title">${this.title}</h2>
        <p class="section-content">${this.escapeHtml(overviewText)}</p>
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
