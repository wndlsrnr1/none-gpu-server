export interface LogoSpec {
  targetMm: {
    width: number;
    height: number;
  };
  targetPx: {
    width: number;
    height: number;
  };
  targetRatio: number;
  tolerance: number;
}

export interface LogoAnalysis {
  sourceWidthPx: number;
  sourceHeightPx: number;
  sourceRatio: number;
  isWithinTolerance: boolean;
  renderedMm: {
    width: number;
    height: number;
  };
  renderedPx: {
    width: number;
    height: number;
  };
  ratioText: string;
}

export interface LogoResizeResult {
  file: File;
  widthPx: number;
  heightPx: number;
  mimeType: string;
}

const MM_PER_INCH = 25.4;
const JPEG_QUALITY = 0.92;
const SUPPORTED_IMAGE_TYPES = new Set(['image/png', 'image/jpeg', 'image/webp']);

export const LOGO_DPI = 300;
export const LOGO_SPEC: LogoSpec = {
  targetMm: { width: 35, height: 12 },
  targetPx: {
    width: Math.round((35 / MM_PER_INCH) * LOGO_DPI),
    height: Math.round((12 / MM_PER_INCH) * LOGO_DPI),
  },
  targetRatio: 35 / 12,
  tolerance: 0.01,
};

export function mmToPx(mm: number, dpi: number = LOGO_DPI): number {
  return Math.round((mm / MM_PER_INCH) * dpi);
}

export function pxToMm(px: number, dpi: number = LOGO_DPI): number {
  return Number(((px * MM_PER_INCH) / dpi).toFixed(2));
}

export function isRatioWithinTolerance(ratio: number): boolean {
  return Math.abs(ratio - LOGO_SPEC.targetRatio) <= LOGO_SPEC.tolerance;
}

export function buildLogoAnalysis(sourceWidthPx: number, sourceHeightPx: number): LogoAnalysis {
  const safeHeight = Math.max(1, sourceHeightPx);
  const sourceRatio = sourceWidthPx / safeHeight;
  const isWithinTolerance = isRatioWithinTolerance(sourceRatio);
  const renderedHeightPx = LOGO_SPEC.targetPx.height;
  const renderedWidthPx = isWithinTolerance
    ? LOGO_SPEC.targetPx.width
    : Math.max(1, Math.round(renderedHeightPx * sourceRatio));

  return {
    sourceWidthPx,
    sourceHeightPx,
    sourceRatio,
    isWithinTolerance,
    renderedMm: {
      width: pxToMm(renderedWidthPx),
      height: LOGO_SPEC.targetMm.height,
    },
    renderedPx: {
      width: renderedWidthPx,
      height: renderedHeightPx,
    },
    ratioText: `${sourceRatio.toFixed(2)}:1`,
  };
}

export function getLogoRatioMessage(analysis: LogoAnalysis): string {
  return `현재 이미지는 ${analysis.ratioText} 비율로 보입니다 (권장 ${LOGO_SPEC.targetRatio.toFixed(2)}:1)`;
}

export function getSavedLogoRatioMessage(analysis: LogoAnalysis): string {
  const { width, height } = analysis.renderedPx;
  const safeHeight = height > 0 ? height : 1;
  const ratio = Number.isFinite(width / safeHeight) ? width / safeHeight : 0;
  return `저장 비율 ${ratio.toFixed(2)}:1 · 저장 크기 ${width}x${height}px`;
}

function loadImageFromBlob(blob: Blob): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const objectUrl = URL.createObjectURL(blob);
    const image = new Image();
    image.onload = () => {
      URL.revokeObjectURL(objectUrl);
      resolve(image);
    };
    image.onerror = () => {
      URL.revokeObjectURL(objectUrl);
      reject(new Error('이미지를 로드할 수 없습니다.'));
    };
    image.src = objectUrl;
  });
}

export async function analyzeLogoFile(file: File): Promise<LogoAnalysis> {
  const image = await loadImageFromBlob(file);
  return buildLogoAnalysis(image.naturalWidth, image.naturalHeight);
}

function resolveOutputMimeType(sourceMimeType: string): string {
  if (SUPPORTED_IMAGE_TYPES.has(sourceMimeType)) {
    return sourceMimeType;
  }
  return 'image/png';
}

function changeFileExtension(fileName: string, mimeType: string): string {
  const baseName = fileName.replace(/\.[^/.]+$/, '');
  if (mimeType === 'image/png') return `${baseName}.png`;
  if (mimeType === 'image/webp') return `${baseName}.webp`;
  return `${baseName}.jpg`;
}

export async function resizeLogoFileToSpec(file: File, analysis?: LogoAnalysis): Promise<LogoResizeResult> {
  const effectiveAnalysis = analysis ?? (await analyzeLogoFile(file));
  const image = await loadImageFromBlob(file);
  const widthPx = effectiveAnalysis.renderedPx.width;
  const heightPx = effectiveAnalysis.renderedPx.height;
  const mimeType = resolveOutputMimeType(file.type);

  const canvas = document.createElement('canvas');
  canvas.width = widthPx;
  canvas.height = heightPx;

  const context = canvas.getContext('2d');
  if (!context) {
    throw new Error('이미지 캔버스 컨텍스트를 생성할 수 없습니다.');
  }

  context.clearRect(0, 0, widthPx, heightPx);
  context.drawImage(image, 0, 0, widthPx, heightPx);

  const blob = await new Promise<Blob>((resolve, reject) => {
    canvas.toBlob(
      (result) => {
        if (!result) {
          reject(new Error('리사이즈된 이미지를 생성할 수 없습니다.'));
          return;
        }
        resolve(result);
      },
      mimeType,
      mimeType === 'image/jpeg' ? JPEG_QUALITY : undefined
    );
  });

  const outputFile = new File([blob], changeFileExtension(file.name, mimeType), {
    type: mimeType,
    lastModified: Date.now(),
  });

  return {
    file: outputFile,
    widthPx,
    heightPx,
    mimeType,
  };
}
