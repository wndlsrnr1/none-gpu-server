
/**
 * 숫자를 지정된 최소 자릿수의 문자열 배열로 변환합니다.
 * 예: formatToDigits(5, 2) -> ['0', '5']
 * 예: formatToDigits(100, 2) -> ['1', '0', '0']
 */
export const formatToDigits = (value: number | string, minLength: number = 1): string[] => {
  const num = typeof value === 'string' ? parseInt(value, 10) : value;
  
  if (isNaN(num)) {
    // 숫자가 아닐 경우 최소 길이만큼 '0'으로 채움 (로딩 시나리오 등)
    return Array(Math.max(minLength, 1)).fill('0');
  }

  const str = num.toString();
  const paddedStr = str.length < minLength ? str.padStart(minLength, '0') : str;
  return paddedStr.split('');
};

/**
 * 애니메이션을 위한 숫자 스트립 배열을 생성합니다.
 * [0, 1, ..., 9, 0]
 */
export const getNumberStrip = (): number[] => {
  return [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 0];
};
