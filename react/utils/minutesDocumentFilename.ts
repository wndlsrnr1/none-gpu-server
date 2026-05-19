export type MinutesFilenameFormat = 'PDF' | 'DOCX' | 'HWP';

interface BuildMinutesDocumentFilenameInput {
  title?: string | null;
  meetingAt?: string | null;
  createdAt?: string | null;
  format: MinutesFilenameFormat;
}

const INVALID_FILENAME_CHARS = /[\\/:*?"<>|]/g;
const DEFAULT_TITLE = '회의록';

const pad2 = (value: number): string => String(value).padStart(2, '0');

const parseDateOrNull = (value?: string | null): Date | null => {
  if (!value) {
    return null;
  }

  const normalized = value.trim();
  if (!normalized) {
    return null;
  }

  const withSeconds = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/.test(normalized)
    ? `${normalized}:00`
    : normalized;

  const parsed = new Date(withSeconds);
  if (Number.isNaN(parsed.getTime())) {
    return null;
  }
  return parsed;
};

// Timestamp contract: YYMMDDHHmm
const formatTimestamp = (date: Date): string => {
  const yy = pad2(date.getFullYear() % 100);
  const mm = pad2(date.getMonth() + 1);
  const dd = pad2(date.getDate());
  const hh = pad2(date.getHours());
  const min = pad2(date.getMinutes());
  return `${yy}${mm}${dd}${hh}${min}`;
};

const resolveTimestampDate = (meetingAt?: string | null, createdAt?: string | null): Date => {
  return parseDateOrNull(meetingAt) ?? parseDateOrNull(createdAt) ?? new Date();
};

const resolveSafeTitlePrefix = (title?: string | null): string => {
  const sourceTitle = title ?? DEFAULT_TITLE;
  const firstTen = sourceTitle.slice(0, 10);
  const fallbackSafe = DEFAULT_TITLE.replace(INVALID_FILENAME_CHARS, '_');
  const candidate = firstTen.length > 0 ? firstTen : fallbackSafe;
  return candidate.replace(INVALID_FILENAME_CHARS, '_');
};

const extensionOf = (format: MinutesFilenameFormat): string => {
  if (format === 'DOCX') {
    return 'docx';
  }
  if (format === 'HWP') {
    return 'hwp';
  }
  return 'pdf';
};

export const buildMinutesDocumentFilename = ({
  title,
  meetingAt,
  createdAt,
  format,
}: BuildMinutesDocumentFilenameInput): string => {
  const titlePrefix = resolveSafeTitlePrefix(title);
  const timestamp = formatTimestamp(resolveTimestampDate(meetingAt, createdAt));
  const extension = extensionOf(format);
  return `${titlePrefix}_${timestamp}.${extension}`;
};
