import {
  Document,
  Packer,
  Paragraph,
  ImageRun,
} from 'docx';
import { DocumentBuilder } from '../core/DocumentBuilder';
import { DocumentGenerationOptions } from '../types';
import { PAGE_MARGINS, LOGO_CONFIG, ALIGNMENT_MAP } from '../constants';
import { fetchLogoAsBytes } from '../helpers/logoHelper';
import { getMediaUrl } from '../../../utils/mediaUrl';
import { Meeting, LogoPosition } from '../../../types';

/**
 * DOCX 문서 생성 옵션
 */
export interface DocxFormatterOptions {
  /** 로고 포함 여부 */
  includeLogo?: boolean;
  /** 페이지 구분 사용 여부 */
  pageBreaks?: boolean;
  /** 섹션 순서 */
  sectionOrder?: string[];
}

/**
 * 로고 위치 정규화
 */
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

/**
 * 로고 위치로부터 정렬 타입 추출
 */
function getAlignmentFromPosition(
  position: LogoPosition | undefined
): typeof ALIGNMENT_MAP.left | typeof ALIGNMENT_MAP.center | typeof ALIGNMENT_MAP.right {
  const normalizedPosition = normalizeLogoPosition(position);
  if (normalizedPosition?.includes('left')) return ALIGNMENT_MAP.left;
  if (normalizedPosition?.includes('center')) return ALIGNMENT_MAP.center;
  return ALIGNMENT_MAP.right;
}

function createSingleLogoParagraph(
  logoBytes: Uint8Array | null,
  position: LogoPosition | undefined
): Paragraph | null {
  if (!logoBytes) {
    return null;
  }

  return new Paragraph({
    spacing: position?.includes('top') ? { after: 200 } : { before: 300 },
    children: [
      new ImageRun({
        data: logoBytes,
        transformation: {
          width: LOGO_CONFIG.DEFAULT_WIDTH,
          height: LOGO_CONFIG.DEFAULT_HEIGHT,
        },
      }),
    ],
    alignment: getAlignmentFromPosition(position),
  });
}

/**
 * DOCX 형식으로 문서를 생성하는 Formatter
 *
 * DocumentBuilder를 사용하여 문서 구조를 받아서
 * 실제 DOCX 파일 Blob을 생성합니다.
 */
export class DocxFormatter {
  private options: Required<DocxFormatterOptions>;

  constructor(options: DocxFormatterOptions = {}) {
    this.options = {
      includeLogo: options.includeLogo ?? true,
      pageBreaks: options.pageBreaks ?? false,
      sectionOrder: options.sectionOrder ?? [],
    };
  }

  /**
   * 미팅 데이터로부터 DOCX 문서를 생성합니다
   *
   * @param meeting - 미팅 데이터
   * @param authorName - 작성자 이름
   * @returns 생성된 DOCX 파일 Blob
   */
  async format(meeting: Meeting, authorName: string): Promise<Blob> {
    // 로고 바이트 가져오기
    const logoBytes = await this.fetchLogoBytes(meeting);

    // DocumentBuilder 생성 옵션
    const builderOptions: DocumentGenerationOptions = {
      includeLogo: this.options.includeLogo,
      pageBreaks: this.options.pageBreaks,
      sectionOrder: this.options.sectionOrder.length > 0
        ? this.options.sectionOrder
        : undefined,
    };

    // DocumentBuilder로 문서 구조 생성
    const builder = new DocumentBuilder(meeting, authorName, builderOptions);
    const elements = builder.renderDOCX();

    const normalizedLogoPosition = normalizeLogoPosition(meeting.logoPosition);
    const logoParagraph = createSingleLogoParagraph(logoBytes, normalizedLogoPosition);
    const children = [...elements];

    if (logoParagraph) {
      if (normalizedLogoPosition?.includes('bottom')) {
        children.push(logoParagraph);
      } else {
        children.unshift(logoParagraph);
      }
    }

    // DOCX 문서 생성
    const doc = new Document({
      sections: [
        {
          properties: {
            page: {
              margin: PAGE_MARGINS.DOCX_DEFAULT,
            },
          },
          children,
        },
      ],
    });

    return await Packer.toBlob(doc);
  }

  /**
   * 로고 이미지를 바이트로 가져옵니다
   */
  private async fetchLogoBytes(meeting: Meeting): Promise<Uint8Array | null> {
    if (!meeting.logoFileUrl || !this.options.includeLogo) {
      return null;
    }

    const logoUrl = getMediaUrl(meeting.logoFileUrl) || meeting.logoFileUrl;
    return await fetchLogoAsBytes(logoUrl);
  }

  /**
   * 파일명을 생성합니다
   *
   * @param meeting - 미팅 데이터
   * @returns 안전한 파일명
   */
  generateFilename(meeting: Meeting): string {
    const safeTitle = (meeting.title || '회의록').replace(/[^a-z0-9가-힣\s]/gi, '_');
    return `${safeTitle}.docx`;
  }

  /**
   * 생성된 Blob을 다운로드합니다
   *
   * @param blob - DOCX 파일 Blob
   * @param filename - 다운로드할 파일명
   */
  download(blob: Blob, filename: string): void {
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    setTimeout(() => URL.revokeObjectURL(url), 100);
  }
}

/**
 * DocxFormatter 인스턴스를 생성하는 팩토리 함수
 */
export function createDocxFormatter(options?: DocxFormatterOptions): DocxFormatter {
  return new DocxFormatter(options);
}

/**
 * 미팅 데이터로부터 DOCX 문서를 생성하고 다운로드합니다
 *
 * @param meeting - 미팅 데이터
 * @param authorName - 작성자 이름
 * @param options - 생성 옵션
 */
export async function generateAndDownloadDocx(
  meeting: Meeting,
  authorName: string,
  options?: DocxFormatterOptions
): Promise<void> {
  const formatter = new DocxFormatter(options);
  const blob = await formatter.format(meeting, authorName);
  const filename = formatter.generateFilename(meeting);
  formatter.download(blob, filename);
}
