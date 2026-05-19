export interface PaginationBlock<TPayload = string> {
  id: string;
  sectionKey: string;
  estimatedHeightMm: number;
  payload: TPayload;
}

export interface PaginationPage<TPayload = string> {
  index: number;
  blocks: PaginationBlock<TPayload>[];
  usedHeightMm: number;
  capacityHeightMm: number;
}

export interface PaginateOptions {
  firstPageCapacityMm: number;
  nextPageCapacityMm: number;
}

const DEFAULT_MAX_CHARS_PER_CHUNK = 900;

function splitLongParagraph(paragraph: string, maxCharsPerChunk: number): string[] {
  const chunks: string[] = [];
  let cursor = 0;

  while (cursor < paragraph.length) {
    chunks.push(paragraph.slice(cursor, cursor + maxCharsPerChunk).trim());
    cursor += maxCharsPerChunk;
  }

  return chunks.filter(Boolean);
}

export function splitTextIntoChunks(text: string, maxCharsPerChunk = DEFAULT_MAX_CHARS_PER_CHUNK): string[] {
  const normalized = text.trim();
  if (!normalized) {
    return [];
  }

  const paragraphs = normalized.split(/\n{2,}/).map((paragraph) => paragraph.trim()).filter(Boolean);
  const sourceParagraphs = paragraphs.length > 0 ? paragraphs : [normalized];

  const chunks: string[] = [];
  let current = '';

  const flush = () => {
    const value = current.trim();
    if (value) {
      chunks.push(value);
    }
    current = '';
  };

  sourceParagraphs.forEach((paragraph) => {
    if (paragraph.length > maxCharsPerChunk) {
      flush();
      splitLongParagraph(paragraph, maxCharsPerChunk).forEach((piece) => chunks.push(piece));
      return;
    }

    const candidate = current ? `${current}\n\n${paragraph}` : paragraph;
    if (candidate.length > maxCharsPerChunk) {
      flush();
      current = paragraph;
      return;
    }

    current = candidate;
  });

  flush();

  return chunks.length > 0 ? chunks : [normalized];
}

export function estimateTextHeightMm(
  text: string,
  options?: {
    baseMm?: number;
    charsPerLine?: number;
    lineHeightMm?: number;
    maxMm?: number;
  },
): number {
  const {
    baseMm = 10,
    charsPerLine = 42,
    lineHeightMm = 5.8,
    maxMm = 180,
  } = options || {};

  if (!text.trim()) {
    return baseMm;
  }

  const lines = Math.ceil(text.length / charsPerLine);
  return Math.min(maxMm, baseMm + lines * lineHeightMm);
}

export function paginateBlocks<TPayload>(
  blocks: PaginationBlock<TPayload>[],
  options: PaginateOptions,
): PaginationPage<TPayload>[] {
  if (blocks.length === 0) {
    return [
      {
        index: 0,
        blocks: [],
        usedHeightMm: 0,
        capacityHeightMm: options.firstPageCapacityMm,
      },
    ];
  }

  const pages: PaginationPage<TPayload>[] = [];
  let currentPage: PaginationPage<TPayload> = {
    index: 0,
    blocks: [],
    usedHeightMm: 0,
    capacityHeightMm: options.firstPageCapacityMm,
  };
  pages.push(currentPage);

  blocks.forEach((block) => {
    const available = currentPage.capacityHeightMm - currentPage.usedHeightMm;
    const fitsCurrentPage = block.estimatedHeightMm <= available;

    if (!fitsCurrentPage && currentPage.blocks.length > 0) {
      currentPage = {
        index: pages.length,
        blocks: [],
        usedHeightMm: 0,
        capacityHeightMm: options.nextPageCapacityMm,
      };
      pages.push(currentPage);
    }

    currentPage.blocks.push(block);
    currentPage.usedHeightMm += block.estimatedHeightMm;
  });

  return pages;
}

