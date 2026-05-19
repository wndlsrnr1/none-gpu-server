/**
 * Converts backend relative media paths to normalized relative paths.
 *
 * Always returns relative paths like /media/... or /uploads/...
 * which work in both development (via Vite proxy) and production (via nginx).
 *
 * @param path - Relative path from backend (e.g., '/uploads/logo.png') or null/undefined
 * @returns Normalized relative path, or undefined for null/undefined/empty input
 */
export function getMediaUrl(path?: string | null): string | undefined {
  if (!path) return undefined;

  // 이미 완전한 URL이면 그대로 반환
  if (
    path.startsWith('http://') ||
    path.startsWith('https://') ||
    path.startsWith('data:')
  ) {
    return path;
  }

  // 상대경로로 반환 (DEV/PROD 모두 동일)
  return path.startsWith('/') ? path : `/${path}`;
}
