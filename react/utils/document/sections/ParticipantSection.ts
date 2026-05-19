import { Paragraph } from 'docx';
import { BaseSection } from './BaseSection';

/**
 * 참석자 섹션 - 회의 참석자 목록을 표시
 *
 * 참석자 배열을 쉼표로 구분하여 렌더링합니다.
 */
export class ParticipantSection extends BaseSection {
  id = 'participants';
  title = '참석자';

  renderDOCX(): Paragraph[] {
    const paragraphs: Paragraph[] = [];
    paragraphs.push(this.createSectionTitle(this.title));

    const participants = this.context.meeting.participants;
    let participantsText = '정보 없음';

    if (participants && participants.length > 0) {
      participantsText = participants.join(', ');
    }

    paragraphs.push(this.createTextParagraph(participantsText));
    return paragraphs;
  }

  renderHTML(): string {
    const participants = this.context.meeting.participants;
    let participantsText = '정보 없음';

    if (participants && participants.length > 0) {
      participantsText = participants.join(', ');
    }

    return `
      <div class="section">
        <h2 class="section-title">${this.title}</h2>
        <p class="section-content">${this.escapeHtml(participantsText)}</p>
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
