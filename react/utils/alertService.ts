/**
 * Promise 기반 Alert/Confirm 서비스
 * 커스텀 모달을 표시합니다.
 */

type AlertHandler = (message: string) => Promise<void>;
type ConfirmHandler = (message: string) => Promise<boolean>;

export interface AlertOptions {
  type: "alert" | "confirm";
  message: string;
  title?: string;
}

type AlertOptionsHandler = (options: AlertOptions) => Promise<boolean | void>;

let alertHandler: AlertHandler | null = null;
let confirmHandler: ConfirmHandler | null = null;
let alertOptionsHandler: AlertOptionsHandler | null = null;

/**
 * Alert 모달 표시 (확인 버튼만)
 */
export function alert(message: string): Promise<void> {
  if (!alertHandler) {
    if (typeof window !== 'undefined') {
        window.alert(message);
    }
    return Promise.resolve();
  }
  return alertHandler(message);
}

/**
 * Confirm 모달 표시 (확인/취소 버튼)
 */
export function confirm(message: string): Promise<boolean> {
  if (!confirmHandler) {
    if (typeof window !== 'undefined') {
        return Promise.resolve(window.confirm(message));
    }
    return Promise.resolve(false);
  }
  return confirmHandler(message);
}
