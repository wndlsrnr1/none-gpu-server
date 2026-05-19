import { DEFAULT_VALUES } from '../constants';

export function formatDate(isoString: string | number | Date): string {
  if (!isoString) {
    return DEFAULT_VALUES.MISSING_DATA;
  }

  const date = new Date(isoString);
  if (isNaN(date.getTime())) {
    return DEFAULT_VALUES.MISSING_DATA;
  }

  return date.toLocaleDateString('ko-KR', {
    year: 'numeric',
    month: 'long',
    day: 'numeric'
  });
}
