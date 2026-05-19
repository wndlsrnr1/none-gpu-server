import { Paragraph } from 'docx';
import { BaseSection } from './BaseSection';
import { DocumentContext } from '../types';

/**
 * 사용자 정의 필드 섹션 - 템플릿에 정의된 사용자 정의 필드를 표시
 *
 * 문자열 값만 지원하며, 단순 텍스트 형태로 렌더링합니다.
 */
export class CustomFieldSection extends BaseSection {
  id: string;
  title: string;

  constructor(context: DocumentContext, fieldName: string) {
    super(context);
    this.id = `custom_${fieldName}`;
    this.title = fieldName;
  }

  renderDOCX(): Paragraph[] {
    const paragraphs: Paragraph[] = [];
    paragraphs.push(this.createSectionTitle(this.title));

    const customFields = this.context.meeting.customFields;
    const value = customFields?.[this.title];
    const normalizedValue = this.normalizeCustomField(value);

    paragraphs.push(this.createTextParagraph(normalizedValue));

    return paragraphs;
  }

  renderHTML(): string {
    const customFields = this.context.meeting.customFields;
    const value = customFields?.[this.title];
    const normalizedValue = this.normalizeCustomField(value);

    return `
      <div class="section custom-field">
        <h2 class="section-title">${this.escapeHtml(this.title)}</h2>
        <p class="section-content">${this.escapeHtml(normalizedValue)}</p>
      </div>
    `;
  }

  private normalizeCustomField(value: unknown): string {
    if (value === undefined || value === null) {
      return '정보 없음';
    }

    if (typeof value === 'string') {
      return value;
    }

    if (typeof value === 'number' || typeof value === 'boolean') {
      return String(value);
    }

    if (Array.isArray(value)) {
      return value.join(', ');
    }

    if (typeof value === 'object') {
      return JSON.stringify(value);
    }

    return '정보 없음';
  }

  private escapeHtml(text: string): string {
    return text
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;');
  }
}
