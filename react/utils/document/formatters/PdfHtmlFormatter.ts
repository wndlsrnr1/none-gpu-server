import { DocumentBuilder } from '../core/DocumentBuilder';
import { DocumentGenerationOptions } from '../types';
import {
  PAGE_SIZE,
  PAGE_MARGINS,
  LOGO_CONFIG,
  FONTS,
  COLORS,
  DEFAULT_VALUES,
} from '../constants';
import { fetchLogoAsDataUrl } from '../helpers/logoHelper';
import { getMediaUrl } from '../../../utils/mediaUrl';
import { Meeting, LogoPosition } from '../../../types';

export interface PdfHtmlFormatterOptions {
  includeLogo?: boolean;
  pageBreaks?: boolean;
  sectionOrder?: string[];
}

function normalizeLogoPosition(position?: string): LogoPosition | undefined {
  if (!position) return undefined;

  const normalized = position.toLowerCase().replace(/_/g, '-') as LogoPosition;
  const validPositions: LogoPosition[] = [
    'top-left',
    'top-center',
    'top-right',
    'bottom-left',
    'bottom-center',
    'bottom-right',
  ];

  return validPositions.includes(normalized) ? normalized : undefined;
}

function getLogoPositionStyle(position?: string): string {
  const normalizedPosition = normalizeLogoPosition(position);
  const verticalOffset = `${LOGO_CONFIG.PDF_OFFSET_MM}mm`;
  const contentSideOffset = `${PAGE_MARGINS.PDF_DEFAULT_MM}mm`;

  switch (normalizedPosition) {
    case 'top-left':
      return `top: ${verticalOffset}; left: ${contentSideOffset};`;
    case 'top-center':
      return `top: ${verticalOffset}; left: 50%; transform: translateX(-50%);`;
    case 'top-right':
    default:
      return `top: ${verticalOffset}; right: ${contentSideOffset};`;
    case 'bottom-left':
      return `bottom: ${verticalOffset}; left: ${contentSideOffset};`;
    case 'bottom-center':
      return `bottom: ${verticalOffset}; left: 50%; transform: translateX(-50%);`;
    case 'bottom-right':
      return `bottom: ${verticalOffset}; right: ${contentSideOffset};`;
  }
}

export class PdfHtmlFormatter {
  private options: Required<PdfHtmlFormatterOptions>;

  constructor(options: PdfHtmlFormatterOptions = {}) {
    this.options = {
      includeLogo: options.includeLogo ?? true,
      pageBreaks: options.pageBreaks ?? true,
      sectionOrder: options.sectionOrder ?? [],
    };
  }

  async format(meeting: Meeting, authorName: string): Promise<string> {
    const logoBase64 = await this.fetchLogoDataUrl(meeting);

    const builderOptions: DocumentGenerationOptions = {
      includeLogo: this.options.includeLogo,
      pageBreaks: this.options.pageBreaks,
      sectionOrder: this.options.sectionOrder.length > 0
        ? this.options.sectionOrder
        : undefined,
    };

    const builder = new DocumentBuilder(meeting, authorName, builderOptions);
    const bodyContent = this.renderBodySections(builder);

    const meetingDate = this.formatDate(meeting.date || meeting.meetingAt);
    const title = meeting.title || DEFAULT_VALUES.DEFAULT_TITLE;
    const departmentName = meeting.departmentName || '';
    const templateName = meeting.templateName || DEFAULT_VALUES.DEFAULT_TEMPLATE;

    const normalizedLogoPosition = normalizeLogoPosition(meeting.logoPosition);
    const isTopLogo = normalizedLogoPosition?.includes('top') ?? true;
    const logoAlignment = normalizedLogoPosition?.includes('left')
      ? 'left'
      : normalizedLogoPosition?.includes('center')
        ? 'center'
        : 'right';

    const logoHtml = this.options.includeLogo && logoBase64
      ? `<div class="pdf-logo pdf-logo-${logoAlignment}" style="text-align: ${logoAlignment}; margin-bottom: 16px;">
           <img src="${logoBase64}" style="height: ${LOGO_CONFIG.PDF_HEIGHT_MM}mm; object-fit: contain; max-width: ${LOGO_CONFIG.PDF_WIDTH_MM}mm;" />
         </div>`
      : '';

    return this.generateFullHTML({
      title,
      meetingDate,
      authorName,
      departmentName,
      templateName,
      bodyContent,
      logoHtml,
      isTopLogo,
    });
  }

  async formatPages(meeting: Meeting, authorName: string, marginMm: number): Promise<string[]> {
    const logoBase64 = await this.fetchLogoDataUrl(meeting);

    const builderOptions: DocumentGenerationOptions = {
      includeLogo: this.options.includeLogo,
      pageBreaks: this.options.pageBreaks,
      sectionOrder: this.options.sectionOrder.length > 0
        ? this.options.sectionOrder
        : undefined,
    };

    const builder = new DocumentBuilder(meeting, authorName, builderOptions);
    const bodyContent = this.renderBodySections(builder);

    const meetingDate = this.formatDate(meeting.date || meeting.meetingAt);
    const title = meeting.title || DEFAULT_VALUES.DEFAULT_TITLE;
    const departmentName = meeting.departmentName || '';
    const templateName = meeting.templateName || DEFAULT_VALUES.DEFAULT_TEMPLATE;

    const normalizedLogoPosition = normalizeLogoPosition(meeting.logoPosition);
    const isTopLogo = normalizedLogoPosition?.includes('top') ?? true;
    const logoAlignment = normalizedLogoPosition?.includes('left')
      ? 'left'
      : normalizedLogoPosition?.includes('center')
        ? 'center'
        : 'right';

    const logoHtml = this.options.includeLogo && logoBase64
      ? `<div class="pdf-logo pdf-logo-${logoAlignment}">
           <img src="${logoBase64}" style="height: ${LOGO_CONFIG.PDF_HEIGHT_MM}mm; object-fit: contain; max-width: ${LOGO_CONFIG.PDF_WIDTH_MM}mm;" />
         </div>`
      : '';

    const a4HeightMm = 297;
    const a4WidthMm = 210;
    const contentHeightMm = a4HeightMm - marginMm * 2;
    const contentWidthMm = a4WidthMm - marginMm * 2;

    const headerHtml = this.generatePageHeader({
      title,
      meetingDate,
      authorName,
      departmentName,
      logoHtml,
      isTopLogo,
    });

    const footerHtml = this.generatePageFooter(templateName);

    const tempContainer = document.createElement('div');
    tempContainer.style.position = 'absolute';
    tempContainer.style.top = '0';
    tempContainer.style.left = '-9999px';
    tempContainer.style.width = `${contentWidthMm}mm`;
    tempContainer.innerHTML = `
      <div class="pdf-page-content">
        ${headerHtml}
        <div class="pdf-body">${bodyContent}</div>
        ${footerHtml}
      </div>
      <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        .pdf-page-content {
          font-family: '${FONTS.DEFAULT}', '${FONTS.FALLBACK}', sans-serif;
          line-height: 1.8;
          color: #${COLORS.BLACK};
          background: white;
          padding: 0;
        }
        .pdf-top-border {
          height: 6px;
          background: linear-gradient(to right, #${COLORS.BLACK}, #${COLORS.DARK_GRAY}, #${COLORS.BLACK});
          margin-bottom: 16px;
        }
        .pdf-header {
          text-align: center;
          margin-bottom: 24px;
        }
        .pdf-title {
          font-size: 28px;
          font-weight: 900;
          color: #${COLORS.BLACK};
          line-height: 1.2;
          word-break: keep-all;
          margin: 0;
        }
        .pdf-meta-grid {
          display: flex;
          justify-content: space-between;
          align-items: flex-end;
          border-bottom: 2px solid #${COLORS.BLACK};
          padding-bottom: 12px;
          margin-bottom: 24px;
        }
        .pdf-meta-left, .pdf-meta-right {
          display: flex;
          flex-direction: column;
          gap: 4px;
        }
        .pdf-meta-right {
          text-align: right;
        }
        .pdf-meta-label {
          font-size: 10px;
          font-weight: 800;
          color: #${COLORS.LIGHT_GRAY};
          text-transform: uppercase;
          letter-spacing: 0.1em;
        }
        .pdf-meta-value {
          font-size: 14px;
          font-weight: 700;
          color: #${COLORS.BLACK};
        }
        .pdf-department {
          font-size: 11px;
          font-weight: 800;
          color: #${COLORS.BLUE};
        }
        .pdf-logo {
          margin-bottom: 12px;
        }
        .pdf-logo-left { text-align: left; }
        .pdf-logo-center { text-align: center; }
        .pdf-logo-right { text-align: right; }
        .pdf-body {
          flex: 1;
        }
        .pdf-footer {
          margin-top: 24px;
          padding-top: 16px;
          border-top: 1px solid #${COLORS.BORDER};
          display: flex;
          justify-content: space-between;
          align-items: center;
          font-size: 10px;
          color: #${COLORS.LIGHT_GRAY};
          font-weight: 700;
          text-transform: uppercase;
          letter-spacing: 0.2em;
        }
        .pdf-footer-left {
          display: flex;
          align-items: center;
          gap: 8px;
        }
        .pdf-footer-dot {
          width: 8px;
          height: 8px;
          border-radius: 50%;
          background: #${COLORS.BLUE};
        }
        .section {
          margin-bottom: 24px;
        }
        .section-title {
          font-size: 16px;
          font-weight: 700;
          color: #${COLORS.BLACK};
          margin-bottom: 8px;
          display: flex;
          align-items: center;
          gap: 8px;
        }
        .section-title::before {
          content: '';
          width: 6px;
          height: 16px;
          background: #${COLORS.BLUE};
          border-radius: 3px;
        }
        .section-content {
          font-size: 15px;
          color: #${COLORS.DARK_GRAY};
          line-height: 1.8;
          padding-left: 14px;
          border-left: 2px solid #${COLORS.LIGHT_BLUE_BG};
          white-space: pre-line;
          word-wrap: break-word;
        }
        .schedule-item {
          border: 1px solid #${COLORS.BORDER};
          border-radius: 14px;
          background: #FFFFFF;
          box-shadow: 0 1px 2px rgba(17, 24, 39, 0.04);
          padding: 14px 16px;
          margin-bottom: 12px;
        }
        .schedule-main {
          display: flex;
          align-items: center;
          gap: 10px;
        }
        .schedule-icon {
          font-size: 16px;
          line-height: 1;
        }
        .schedule-name {
          color: #${COLORS.BLACK};
          font-weight: 700;
          font-size: 16px;
        }
        .schedule-badges {
          margin-top: 8px;
          display: flex;
          gap: 8px;
          flex-wrap: wrap;
        }
        .schedule-badge {
          display: inline-flex;
          align-items: center;
          padding: 4px 10px;
          border-radius: 999px;
          background: #F3F4F6;
          color: #${COLORS.GRAY};
          font-size: 13px;
          font-weight: 700;
        }
        .decision-list { list-style: none; padding: 0; }
        .decision-list li {
          margin-bottom: 8px;
          display: flex;
          gap: 12px;
          align-items: flex-start;
        }
        .decision-list li::before {
          content: '•';
          color: #${COLORS.BLUE};
          font-weight: 700;
        }
      </style>
    `;
    document.body.appendChild(tempContainer);

    await new Promise((resolve) => setTimeout(resolve, 100));

    const bodyElement = tempContainer.querySelector('.pdf-body') as HTMLElement;
    const headerElement = tempContainer.querySelector('.pdf-header-section') as HTMLElement;
    const footerElement = tempContainer.querySelector('.pdf-footer') as HTMLElement;

    const headerHeight = headerElement?.offsetHeight || 0;
    const footerHeight = footerElement?.offsetHeight || 0;
    const availableBodyHeight = (contentHeightMm * 3.78) - headerHeight - footerHeight - 20;

    const sections = bodyElement?.children || [];
    const pages: string[] = [];
    let currentPageSections: string[] = [];
    let currentPageHeight = 0;

    for (let i = 0; i < sections.length; i += 1) {
      const section = sections[i] as HTMLElement;
      const sectionHeight = section.offsetHeight + 20;

      if (currentPageHeight + sectionHeight > availableBodyHeight && currentPageSections.length > 0) {
        pages.push(this.assemblePage(headerHtml, currentPageSections.join(''), footerHtml));
        currentPageSections = [];
        currentPageHeight = 0;
      }

      currentPageSections.push(section.outerHTML);
      currentPageHeight += sectionHeight;
    }

    if (currentPageSections.length > 0) {
      pages.push(this.assemblePage(headerHtml, currentPageSections.join(''), footerHtml));
    }

    document.body.removeChild(tempContainer);

    return pages.length > 0 ? pages : [this.assemblePage(headerHtml, bodyContent, footerHtml)];
  }

  private assemblePage(header: string, body: string, footer: string): string {
    return `
      <div class="pdf-page">
        ${header}
        <div class="pdf-body">${body}</div>
        ${footer}
      </div>
    `;
  }

  private generatePageHeader(params: {
    title: string;
    meetingDate: string;
    authorName: string;
    departmentName: string;
    logoHtml: string;
    isTopLogo: boolean;
  }): string {
    const { title, meetingDate, authorName, departmentName, logoHtml, isTopLogo } = params;
    const topLogoHtml = isTopLogo ? logoHtml : '';

    return `
      <div class="pdf-header-section">
        <div class="pdf-top-border"></div>
        ${topLogoHtml}
        <div class="pdf-header">
          <h1 class="pdf-title">${this.escapeHtml(title)}</h1>
        </div>
        <div class="pdf-meta-grid">
          <div class="pdf-meta-left">
            <span class="pdf-meta-label">회의 일시</span>
            <span class="pdf-meta-value">${meetingDate}</span>
          </div>
          <div class="pdf-meta-right">
            ${departmentName ? `<div class="pdf-department">${this.escapeHtml(departmentName)}</div>` : ''}
            <span class="pdf-meta-label">작성자</span>
            <span class="pdf-meta-value">${this.escapeHtml(authorName)}</span>
          </div>
        </div>
      </div>
    `;
  }

  private generatePageFooter(templateName: string): string {
    return `
      <div class="pdf-footer">
        <div class="pdf-footer-left">
          <div class="pdf-footer-dot"></div>
          <span>${DEFAULT_VALUES.GENERATED_BY}</span>
        </div>
        <span>${this.escapeHtml(templateName)}</span>
      </div>
    `;
  }

  private renderBodySections(builder: DocumentBuilder): string {
    const document = builder.build();
    return document.structure.sections.map((section) => section.renderHTML()).join('\n');
  }

  private async fetchLogoDataUrl(meeting: Meeting): Promise<string | null> {
    if (!meeting.logoFileUrl || !this.options.includeLogo) {
      return null;
    }

    const logoUrl = getMediaUrl(meeting.logoFileUrl) || meeting.logoFileUrl;
    return await fetchLogoAsDataUrl(logoUrl);
  }

  private formatDate(dateInput: string | number | Date | undefined): string {
    if (!dateInput) {
      return new Date().toLocaleDateString('ko-KR', {
        year: 'numeric',
        month: 'long',
        day: 'numeric',
      });
    }

    const date = new Date(dateInput);
    if (isNaN(date.getTime())) {
      return new Date().toLocaleDateString('ko-KR', {
        year: 'numeric',
        month: 'long',
        day: 'numeric',
      });
    }

    return date.toLocaleDateString('ko-KR', {
      year: 'numeric',
      month: 'long',
      day: 'numeric',
    });
  }

  private generateFullHTML(params: {
    title: string;
    meetingDate: string;
    authorName: string;
    departmentName: string;
    templateName: string;
    bodyContent: string;
    logoHtml: string;
    isTopLogo: boolean;
  }): string {
    const { title, meetingDate, authorName, departmentName, templateName, bodyContent, logoHtml, isTopLogo } = params;

    const topLogoHtml = isTopLogo ? logoHtml : '';
    const bottomLogoHtml = !isTopLogo && logoHtml ? logoHtml : '';

    return `<!DOCTYPE html>
<html>
<head>
  <meta charset="UTF-8">
  <title>${this.escapeHtml(title)}</title>
  <style>
    * { margin: 0; padding: 0; box-sizing: border-box; }

    body {
      font-family: '${FONTS.DEFAULT}', '${FONTS.FALLBACK}', sans-serif;
      line-height: 1.8;
      color: #${COLORS.BLACK};
      -webkit-font-smoothing: antialiased;
      background: white;
    }

    .container {
      width: ${PAGE_SIZE.MM_WIDTH}mm;
      min-height: ${PAGE_SIZE.MM_HEIGHT}mm;
      padding: ${PAGE_MARGINS.PDF_DEFAULT_MM}mm;
      padding-top: ${PAGE_MARGINS.PDF_DEFAULT_MM + PAGE_MARGINS.PDF_TOP_EXTRA_MM}mm;
      margin: 0 auto;
      position: relative;
      background: white;
    }

    .pdf-logo {
      margin-bottom: 20px;
    }

    .pdf-logo-left {
      text-align: left;
    }

    .pdf-logo-center {
      text-align: center;
    }

    .pdf-logo-right {
      text-align: right;
    }

    .top-border {
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      height: 6px;
      background: linear-gradient(to right, #${COLORS.BLACK}, #${COLORS.DARK_GRAY}, #${COLORS.BLACK});
    }

    .header {
      text-align: center;
      margin-bottom: 32px;
      margin-top: 8px;
    }

    .title {
      font-size: 32px;
      font-weight: 900;
      color: #${COLORS.BLACK};
      line-height: 1.2;
      word-break: keep-all;
    }

    .meta-grid {
      display: flex;
      justify-content: space-between;
      align-items: flex-end;
      border-bottom: 2px solid #${COLORS.BLACK};
      padding-bottom: 16px;
      margin-bottom: 32px;
    }

    .meta-left {
      display: flex;
      flex-direction: column;
      gap: 4px;
    }

    .meta-label {
      font-size: 10px;
      font-weight: 800;
      color: #${COLORS.LIGHT_GRAY};
      text-transform: uppercase;
      letter-spacing: 0.1em;
    }

    .meta-value {
      font-size: 15px;
      font-weight: 700;
      color: #${COLORS.BLACK};
    }

    .meta-right {
      text-align: right;
      display: flex;
      flex-direction: column;
      gap: 4px;
    }

    .department {
      font-size: 11px;
      font-weight: 800;
      color: #${COLORS.BLUE};
      margin-bottom: 2px;
    }

    .section {
      margin-bottom: 28px;
      margin-top: 28px;
    }

    .section:first-child {
      margin-top: 0;
    }

    .section-title {
      font-size: 16px;
      font-weight: 700;
      color: #${COLORS.BLACK};
      margin-bottom: 6px;
      display: flex;
      align-items: center;
      gap: 8px;
    }

    .section-title::before {
      content: '';
      width: 6px;
      height: 16px;
      background: #${COLORS.BLUE};
      border-radius: 3px;
    }

    .section-content {
      font-size: 15px;
      color: #${COLORS.DARK_GRAY};
      line-height: 1.8;
      padding-left: 14px;
      border-left: 2px solid #${COLORS.LIGHT_BLUE_BG};
      white-space: pre-line;
      word-wrap: break-word;
    }

    .markdown-content,
    .decision-list,
    .schedule-list {
      white-space: normal;
    }

    .section-content p {
      margin-bottom: 8px;
    }

    .section-content ul {
      list-style: none;
      padding: 0;
    }

    .section-content li {
      margin-bottom: 8px;
      display: flex;
      gap: 12px;
      align-items: flex-start;
    }

    .decision-list li::before {
      content: '•';
      color: #${COLORS.BLUE};
      font-weight: 700;
    }

    .schedule-list {
      padding-left: 0;
      border-left: none;
    }

    .schedule-item {
      border: 1px solid #${COLORS.BORDER};
      border-radius: 14px;
      background: #FFFFFF;
      box-shadow: 0 1px 2px rgba(17, 24, 39, 0.04);
      padding: 14px 16px;
      margin-bottom: 12px;
    }

    .schedule-main {
      display: flex;
      align-items: center;
      gap: 10px;
    }

    .schedule-icon {
      font-size: 16px;
      line-height: 1;
    }

    .schedule-name {
      color: #${COLORS.BLACK};
      font-weight: 700;
      font-size: 21px;
    }

    .schedule-badges {
      margin-top: 8px;
      display: flex;
      gap: 8px;
      flex-wrap: wrap;
    }

    .schedule-badge {
      display: inline-flex;
      align-items: center;
      padding: 4px 10px;
      border-radius: 999px;
      background: #F3F4F6;
      color: #${COLORS.GRAY};
      font-size: 13px;
      font-weight: 700;
    }

    .section-content h1 {
      font-size: 20px;
      font-weight: 800;
      color: #${COLORS.BLACK};
      margin: 24px 0 12px;
    }

    .section-content h2 {
      font-size: 18px;
      font-weight: 700;
      color: #${COLORS.BLACK};
      margin: 20px 0 10px;
    }

    .section-content h3 {
      font-size: 16px;
      font-weight: 700;
      color: #${COLORS.BLACK};
      margin: 16px 0 8px;
    }

    .section-content strong {
      font-weight: 800;
      color: #${COLORS.BLACK};
    }

    .section-content em {
      font-style: italic;
    }

    .section-content code {
      font-family: '${FONTS.CODE}', monospace;
      background: #${COLORS.CODE_BG};
      padding: 2px 6px;
      border-radius: 3px;
      font-size: 13px;
    }

    .footer {
      margin-top: 60px;
      padding-top: 24px;
      border-top: 1px solid #${COLORS.BORDER};
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 10px;
      color: #${COLORS.LIGHT_GRAY};
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.2em;
    }

    .footer-left {
      display: flex;
      align-items: center;
      gap: 8px;
    }

    .footer-dot {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      background: #${COLORS.BLUE};
    }

    .preface {
      margin-bottom: 40px;
    }

    .preface h1 {
      text-align: center;
      font-size: 28px;
      font-weight: bold;
      color: #${COLORS.BLACK};
      margin-bottom: 24px;
    }

    .epilogue {
      margin-top: 60px;
      padding-top: 16px;
      border-top: 1px solid #${COLORS.BORDER};
    }
  </style>
</head>
<body>
  <div class="container">
    <div class="top-border"></div>
    ${topLogoHtml}

    <div class="header">
      <h1 class="title">${this.escapeHtml(title)}</h1>
    </div>

    <div class="meta-grid">
      <div class="meta-left">
        <span class="meta-label">회의 일시</span>
        <span class="meta-value">${meetingDate}</span>
      </div>
      <div class="meta-right">
        ${departmentName ? `<div class="department">${this.escapeHtml(departmentName)}</div>` : ''}
        <span class="meta-label">작성자</span>
        <span class="meta-value">${this.escapeHtml(authorName)}</span>
      </div>
    </div>

    ${bodyContent}

    <div class="footer">
      <div class="footer-left">
        <div class="footer-dot"></div>
        <span>${DEFAULT_VALUES.GENERATED_BY}</span>
      </div>
      <span>${this.escapeHtml(templateName)}</span>
    </div>
    ${bottomLogoHtml}
  </div>
</body>
</html>`;
  }

  private escapeHtml(text: string): string {
    return text
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }
}

export function createPdfHtmlFormatter(options?: PdfHtmlFormatterOptions): PdfHtmlFormatter {
  return new PdfHtmlFormatter(options);
}
