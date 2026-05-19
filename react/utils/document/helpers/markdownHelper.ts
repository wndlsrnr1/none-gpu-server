import { Paragraph, TextRun, HeadingLevel } from 'docx';
import {
  FONTS,
  FONT_SIZES,
  COLORS,
  SPACING,
  DEFAULT_VALUES
} from '../constants';

export function parseMarkdownToParagraphs(text: string): Paragraph[] {
  if (!text || text.trim().length === 0) {
    return [new Paragraph({
      children: [new TextRun({
        text: DEFAULT_VALUES.MISSING_DATA,
        size: FONT_SIZES.BODY,
        color: COLORS.LIGHT_GRAY,
        font: FONTS.DEFAULT
      })],
      spacing: { before: SPACING.PARAGRAPH, after: SPACING.PARAGRAPH }
    })];
  }

  const lines = text.split('\n');
  const paragraphs: Paragraph[] = [];
  let inCodeBlock = false;
  let codeBlockContent: string[] = [];

  for (let i = 0; i < lines.length; i++) {
    const line = lines[i];
    const trimmed = line.trim();

    if (trimmed.startsWith('```')) {
      if (inCodeBlock) {
        paragraphs.push(new Paragraph({
          children: [new TextRun({
            text: codeBlockContent.join('\n'),
            font: FONTS.CODE,
            size: FONT_SIZES.CODE,
            color: COLORS.DARK_GRAY
          })],
          shading: { fill: COLORS.CODE_BG },
          spacing: { before: SPACING.PARAGRAPH, after: SPACING.PARAGRAPH },
          indent: { left: SPACING.CODE_INDENT }
        }));
        codeBlockContent = [];
        inCodeBlock = false;
      } else {
        inCodeBlock = true;
      }
      continue;
    }

    if (inCodeBlock) {
      codeBlockContent.push(line);
      continue;
    }

    if (trimmed.length === 0) {
      paragraphs.push(new Paragraph({ text: "", spacing: { after: SPACING.PARAGRAPH } }));
      continue;
    }

    if (trimmed.startsWith('# ') && !trimmed.startsWith('## ')) {
      paragraphs.push(new Paragraph({
        children: parseInlineMarkdown(trimmed.substring(2)),
        heading: HeadingLevel.HEADING_1,
        spacing: { before: 400, after: 200 },
      }));
      continue;
    }

    if (trimmed.startsWith('## ')) {
      paragraphs.push(new Paragraph({
        children: parseInlineMarkdown(trimmed.substring(3)),
        heading: HeadingLevel.HEADING_2,
        spacing: { before: 300, after: 150 },
      }));
      continue;
    }

    if (trimmed.startsWith('### ')) {
      paragraphs.push(new Paragraph({
        children: parseInlineMarkdown(trimmed.substring(4)),
        heading: HeadingLevel.HEADING_3,
        spacing: { before: 250, after: 100 },
      }));
      continue;
    }

    if (trimmed.startsWith('- ') || trimmed.startsWith('* ')) {
      const content = trimmed.substring(2);
      paragraphs.push(new Paragraph({
        children: parseInlineMarkdown(content),
        bullet: { level: 0 },
        spacing: { before: SPACING.BULLET, after: SPACING.BULLET },
      }));
      continue;
    }

    const orderedMatch = trimmed.match(/^(\d+)\.\s(.+)$/);
    if (orderedMatch) {
      paragraphs.push(new Paragraph({
        children: parseInlineMarkdown(orderedMatch[2]),
        numbering: {
          reference: "ordered-list",
          level: 0,
        },
        spacing: { before: SPACING.BULLET, after: SPACING.BULLET },
      }));
      continue;
    }

    paragraphs.push(new Paragraph({
      children: parseInlineMarkdown(trimmed),
      spacing: { before: SPACING.PARAGRAPH, after: SPACING.PARAGRAPH },
    }));
  }

  if (inCodeBlock && codeBlockContent.length > 0) {
    paragraphs.push(new Paragraph({
      children: [new TextRun({
        text: codeBlockContent.join('\n'),
        font: FONTS.CODE,
        size: FONT_SIZES.CODE,
        color: COLORS.DARK_GRAY
      })],
      shading: { fill: COLORS.CODE_BG },
      spacing: { before: SPACING.PARAGRAPH, after: SPACING.PARAGRAPH },
      indent: { left: SPACING.CODE_INDENT }
    }));
  }

  return paragraphs;
}

export function parseInlineMarkdown(text: string): TextRun[] {
  const runs: TextRun[] = [];
  const pattern = /(\*\*\*.*?\*\*\*|\*\*.*?\*\*|\*[^*]+\*)/g;
  let lastIndex = 0;
  let match: RegExpExecArray | null;

  while ((match = pattern.exec(text)) !== null) {
    if (match.index > lastIndex) {
      runs.push(new TextRun({
        text: text.substring(lastIndex, match.index),
        size: FONT_SIZES.BODY,
        font: FONTS.DEFAULT
      }));
    }

    const matched = match[0];
    if (matched.startsWith('***') && matched.endsWith('***')) {
      runs.push(new TextRun({
        text: matched.slice(3, -3),
        bold: true,
        italics: true,
        size: FONT_SIZES.BODY,
        font: FONTS.DEFAULT
      }));
    } else if (matched.startsWith('**') && matched.endsWith('**')) {
      runs.push(new TextRun({
        text: matched.slice(2, -2),
        bold: true,
        size: FONT_SIZES.BODY,
        font: FONTS.DEFAULT
      }));
    } else if (matched.startsWith('*') && matched.endsWith('*')) {
      runs.push(new TextRun({
        text: matched.slice(1, -1),
        italics: true,
        size: FONT_SIZES.BODY,
        font: FONTS.DEFAULT
      }));
    }

    lastIndex = pattern.lastIndex;
  }

  if (lastIndex < text.length) {
    runs.push(new TextRun({
      text: text.substring(lastIndex),
      size: FONT_SIZES.BODY,
      font: FONTS.DEFAULT
    }));
  }

  if (runs.length === 0) {
    runs.push(new TextRun({
      text: text,
      size: FONT_SIZES.BODY,
      font: FONTS.DEFAULT
    }));
  }

  return runs;
}

export function parseMarkdownToHTML(text: string): string {
  if (!text) {
    return `<p>${DEFAULT_VALUES.MISSING_DATA}</p>`;
  }

  let html = '';
  const lines = text.split('\n');
  let inCodeBlock = false;
  let codeBlockContent: string[] = [];
  let inList = false;
  let listType: 'ul' | 'ol' | null = null;

  const closeList = () => {
    if (inList && listType) {
      html += `</${listType}>`;
      inList = false;
      listType = null;
    }
  };

  for (const line of lines) {
    const trimmed = line.trim();

    if (trimmed.startsWith('```')) {
      if (inCodeBlock) {
        html += `<pre style="background: #${COLORS.CODE_BG}; padding: 12px; border-radius: 4px; overflow-x: auto; font-family: Consolas, monospace; font-size: 13px;"><code>${codeBlockContent.join('\n')}</code></pre>`;
        codeBlockContent = [];
        inCodeBlock = false;
      } else {
        closeList();
        inCodeBlock = true;
      }
      continue;
    }

    if (inCodeBlock) {
      codeBlockContent.push(line);
      continue;
    }

    if (trimmed.length === 0) {
      closeList();
      continue;
    }

    if (trimmed.startsWith('# ') && !trimmed.startsWith('## ')) {
      closeList();
      html += `<h1>${parseInlineMarkdownToHTML(trimmed.substring(2))}</h1>`;
      continue;
    }

    if (trimmed.startsWith('## ')) {
      closeList();
      html += `<h2>${parseInlineMarkdownToHTML(trimmed.substring(3))}</h2>`;
      continue;
    }

    if (trimmed.startsWith('### ')) {
      closeList();
      html += `<h3>${parseInlineMarkdownToHTML(trimmed.substring(4))}</h3>`;
      continue;
    }

    if (trimmed.startsWith('- ') || trimmed.startsWith('* ')) {
      if (!inList || listType !== 'ul') {
        closeList();
        html += '<ul>';
        inList = true;
        listType = 'ul';
      }
      html += `<li>${parseInlineMarkdownToHTML(trimmed.substring(2))}</li>`;
      continue;
    }

    const orderedMatch = trimmed.match(/^(\d+)\.\s(.+)$/);
    if (orderedMatch) {
      if (!inList || listType !== 'ol') {
        closeList();
        html += '<ol>';
        inList = true;
        listType = 'ol';
      }
      html += `<li>${parseInlineMarkdownToHTML(orderedMatch[2])}</li>`;
      continue;
    }

    closeList();
    html += `<p>${parseInlineMarkdownToHTML(trimmed)}</p>`;
  }

  closeList();

  if (inCodeBlock && codeBlockContent.length > 0) {
    html += `<pre style="background: #${COLORS.CODE_BG}; padding: 12px; border-radius: 4px; overflow-x: auto;"><code>${codeBlockContent.join('\n')}</code></pre>`;
  }

  return html;
}

export function parseInlineMarkdownToHTML(text: string): string {
  let html = text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');

  html = html.replace(/\*\*\*(.+?)\*\*\*/g, '<strong><em>$1</em></strong>');
  html = html.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>');
  html = html.replace(/\*(.+?)\*/g, '<em>$1</em>');

  return html;
}
