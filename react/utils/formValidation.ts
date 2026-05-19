/**
 * Form Validation Utilities
 * React Hook Form 및 일반 폼 검증에 사용되는 유틸리티 함수
 */

import { RegisterOptions } from "react-hook-form";

/**
 * 이메일 validation
 */
export const emailValidation: RegisterOptions = {
  required: "이메일을 입력해주세요",
  pattern: {
    value: /^[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}$/i,
    message: "올바른 이메일 형식이 아닙니다",
  },
};

/**
 * 비밀번호 validation (기본)
 */
export const passwordValidation: RegisterOptions = {
  required: "비밀번호를 입력해주세요",
  minLength: {
    value: 8,
    message: "비밀번호는 8자 이상이어야 합니다",
  },
};

/**
 * 비밀번호 복잡도 체크 함수 (실시간 검증용)
 */
export function validatePasswordDetailed(password: string) {
  const specialCharRegex = /[!@#$%^&*(),.?":{}|<>\-_+=\[\]\\\/~`';]/;
  return {
    hasMinLength: password.length >= 8,
    hasLetter: /[a-zA-Z]/.test(password),
    hasNumber: /[0-9]/.test(password),
    hasSpecialChar: specialCharRegex.test(password),
    score: (() => {
      let score = 0;
      if (password.length >= 8) score++;
      if (/[a-zA-Z]/.test(password)) score++;
      if (/[0-9]/.test(password)) score++;
      if (specialCharRegex.test(password)) score++;
      return score;
    })(),
    isValid:
      password.length >= 8 &&
      /[a-zA-Z]/.test(password) &&
      /[0-9]/.test(password) &&
      specialCharRegex.test(password),
  };
}
