import { Meeting } from '../../types';
import { DocxFormatter } from './formatters/DocxFormatter';
import { PdfHtmlFormatter } from './formatters/PdfHtmlFormatter';
import { DEFAULT_SECTIONS, DEFAULT_VALUES } from './constants';
import jsPDF from 'jspdf';
import html2canvas from 'html2canvas';
import { readUserInfo } from '../../auth/tokenStorage';

function sanitizeFilename(title: string): string {
  return title.replace(/[^a-z0-9가-힣\s]/gi, '_');
}

function getAuthorName(meeting: Meeting): string {
  if (meeting.author) {
    return meeting.author;
  }

  const userInfo = readUserInfo<{ name?: string }>();
  if (userInfo?.name) {
    return userInfo.name;
  }

  return DEFAULT_VALUES.AUTHOR_FALLBACK;
}

function getSectionOrder(meeting: Meeting): string[] {
  const defaultSections = [...DEFAULT_SECTIONS] as string[];
  const customFieldNames = meeting.customFields ? Object.keys(meeting.customFields) : [];

  const allSections = [...defaultSections];
  customFieldNames.forEach((field) => {
    if (!allSections.includes(field)) {
      allSections.push(field);
    }
  });

  return allSections;
}

async function generateWord(meeting: Meeting): Promise<void> {
  try {
    const authorName = getAuthorName(meeting);
    const sectionOrder = getSectionOrder(meeting);

    const formatter = new DocxFormatter({
      includeLogo: !!meeting.logoFileUrl,
      pageBreaks: false,
      sectionOrder,
    });

    const blob = await formatter.format(meeting, authorName);

    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `${sanitizeFilename(meeting.title || '회의록')}.docx`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    setTimeout(() => URL.revokeObjectURL(url), 100);
  } catch (error) {
    console.error('[DocumentGenerator] DOCX generation failed:', error);
    alert('문서 생성 중 오류가 발생했습니다.');
    throw error;
  }
}

async function generatePDF(meeting: Meeting): Promise<void> {
  const authorName = getAuthorName(meeting);
  const sectionOrder = getSectionOrder(meeting);
  const pdfMarginMm = 12;

  const formatter = new PdfHtmlFormatter({
    includeLogo: !!meeting.logoFileUrl,
    pageBreaks: false,
    sectionOrder,
  });

  const pagesHtml = await formatter.formatPages(meeting, authorName, pdfMarginMm);
  const pdf = new jsPDF('p', 'mm', 'a4');
  const pdfWidth = pdf.internal.pageSize.getWidth();
  const pdfHeight = pdf.internal.pageSize.getHeight();
  const contentWidth = pdfWidth - pdfMarginMm * 2;
  const contentHeight = pdfHeight - pdfMarginMm * 2;

  for (let pageIndex = 0; pageIndex < pagesHtml.length; pageIndex += 1) {
    if (pageIndex > 0) {
      pdf.addPage();
    }

    const pageContainer = document.createElement('div');
    pageContainer.style.position = 'absolute';
    pageContainer.style.top = '0';
    pageContainer.style.left = '-9999px';
    pageContainer.style.width = `${contentWidth}mm`;
    pageContainer.innerHTML = pagesHtml[pageIndex];
    document.body.appendChild(pageContainer);

    try {
      await new Promise((resolve) => setTimeout(resolve, 50));

      const canvas = await html2canvas(pageContainer, {
        scale: 2,
        useCORS: true,
        logging: false,
        backgroundColor: '#ffffff',
        width: pageContainer.scrollWidth,
        height: pageContainer.scrollHeight,
      });

      const imgData = canvas.toDataURL('image/jpeg', 0.95);
      const imgWidth = contentWidth;
      const imgHeight = (canvas.height * imgWidth) / canvas.width;

      pdf.addImage(imgData, 'JPEG', pdfMarginMm, pdfMarginMm, imgWidth, Math.min(imgHeight, contentHeight));
    } finally {
      document.body.removeChild(pageContainer);
    }
  }

  pdf.save(`${sanitizeFilename(meeting.title || '회의록')}.pdf`);
}

export const documentGenerator = {
  generateWord,
  generatePDF,
};

export default documentGenerator;
