const FILENAME_STAR_PATTERN = /filename\*\s*=\s*([^;]+)/i;
const FILENAME_PATTERN = /filename\s*=\s*([^;]+)/i;

function stripWrappingQuotes(value: string): string {
  const trimmed = value.trim();
  if (trimmed.startsWith('"') && trimmed.endsWith('"')) {
    return trimmed.slice(1, -1);
  }
  return trimmed;
}

function decodeRfc5987Value(rawValue: string): string | undefined {
  const cleaned = stripWrappingQuotes(rawValue);
  const parts = cleaned.split("'");
  if (parts.length >= 3) {
    const encodedPart = parts.slice(2).join("'");
    try {
      return decodeURIComponent(encodedPart);
    } catch {
      return encodedPart;
    }
  }

  try {
    return decodeURIComponent(cleaned);
  } catch {
    return cleaned;
  }
}

export function extractFilenameFromContentDisposition(header?: string): string | undefined {
  if (!header) {
    return undefined;
  }

  const starMatch = header.match(FILENAME_STAR_PATTERN);
  if (starMatch?.[1]) {
    const decoded = decodeRfc5987Value(starMatch[1]);
    if (decoded) {
      return decoded;
    }
  }

  const simpleMatch = header.match(FILENAME_PATTERN);
  if (simpleMatch?.[1]) {
    const normalized = stripWrappingQuotes(simpleMatch[1]);
    if (normalized) {
      return normalized;
    }
  }

  return undefined;
}

export function triggerBlobDownload(blob: Blob, filename: string): void {
  const objectUrl = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = objectUrl;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  setTimeout(() => URL.revokeObjectURL(objectUrl), 100);
}
