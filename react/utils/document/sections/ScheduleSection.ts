import { Paragraph, TextRun } from 'docx';
import { BaseSection } from './BaseSection';
import { FONT_SIZES, COLORS, FONTS, SPACING } from '../constants';
import { Schedule } from '../../../types';

/**
 * 향후 일정 섹션 - 회의에서 논의된 향후 일정을 특수 형식으로 표시
 *
 * 각 일정은 "[일정] 이름 (기한: 날짜 | 담당: 담당자)" 형식으로 렌더링됩니다.
 */
export class ScheduleSection extends BaseSection {
  id = 'schedules';
  title = '향후 일정';

  renderDOCX(): Paragraph[] {
    const paragraphs: Paragraph[] = [];
    paragraphs.push(this.createSectionTitle(this.title));

    const schedules = this.context.meeting.schedules;

    if (schedules && schedules.length > 0) {
      for (const schedule of schedules) {
        paragraphs.push(this.createScheduleParagraph(schedule));
      }
    } else {
      paragraphs.push(this.createEmptyStateParagraph());
    }

    paragraphs.push(new Paragraph({ spacing: { after: SPACING.LARGE_GAP } }));
    return paragraphs;
  }

  private createScheduleParagraph(schedule: Schedule): Paragraph {
    const children: TextRun[] = [
      new TextRun({
        text: '[일정] ',
        size: FONT_SIZES.BODY,
        bold: true,
        color: COLORS.BLUE,
        font: FONTS.DEFAULT,
      }),
      new TextRun({
        text: schedule.name,
        size: FONT_SIZES.BODY,
        bold: true,
        color: COLORS.BLACK,
        font: FONTS.DEFAULT,
      }),
    ];

    const metaParts: string[] = [];
    if (schedule.dueAt) {
      metaParts.push(`기한: ${schedule.dueAt}`);
    }
    if (schedule.assignee) {
      metaParts.push(`담당: ${schedule.assignee}`);
    }

    if (metaParts.length > 0) {
      children.push(
        new TextRun({
          text: `  (${metaParts.join(' | ')})`,
          size: FONT_SIZES.SMALL,
          color: COLORS.GRAY,
          font: FONTS.DEFAULT,
        })
      );
    }

    return new Paragraph({
      children,
      spacing: { before: SPACING.PARAGRAPH, after: SPACING.PARAGRAPH },
      indent: { left: SPACING.INDENT },
    });
  }

  renderHTML(): string {
    const schedules = this.context.meeting.schedules;

    if (!schedules || schedules.length === 0) {
      return `
        <div class="section">
          <h2 class="section-title">${this.title}</h2>
          <p class="section-content empty">정보 없음</p>
        </div>
      `;
    }

    const scheduleItems = schedules
      .map(schedule => {
        const formattedDueAt = this.formatDueAt(schedule.dueAt);
        const dueBadge = schedule.dueAt
          ? `<span class="schedule-badge">기한 ${this.escapeHtml(formattedDueAt)}</span>`
          : '';
        const assigneeBadge = schedule.assignee
          ? `<span class="schedule-badge">담당 ${this.escapeHtml(schedule.assignee)}</span>`
          : '';
        const badgeHtml = dueBadge || assigneeBadge
          ? `<div class="schedule-badges">${dueBadge}${assigneeBadge}</div>`
          : '';

        return `
          <div class="schedule-item">
            <div class="schedule-main">
              <span class="schedule-icon-box"><span class="schedule-icon">📅</span></span>
              <span class="schedule-name">${this.escapeHtml(schedule.name)}</span>
            </div>
            ${badgeHtml}
          </div>
        `;
      })
      .join('');

    return `
      <div class="section">
        <h2 class="section-title">${this.title}</h2>
        <div class="section-content schedule-list">
          ${scheduleItems}
        </div>
      </div>
    `;
  }

  private escapeHtml(text: string): string {
    return text
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;');
  }

  private formatDueAt(dueAt: string | null | undefined): string {
    if (!dueAt) {
      return '';
    }

    const parsedDate = new Date(dueAt);
    if (isNaN(parsedDate.getTime())) {
      return dueAt;
    }

    return parsedDate.toLocaleString('ko-KR', {
      year: 'numeric',
      month: 'numeric',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      hour12: false,
    });
  }
}
