import React, { useEffect, useState, useMemo } from 'react';
import { formatToDigits, getNumberStrip } from '../../utils/numberUtils';

// ------------------------------------------------------------------
// Interfaces
// ------------------------------------------------------------------

interface RollingDigitProps {
  digit: string;      // 목표 숫자 ('0' ~ '9')
  delay: number;      // 애니메이션 지연 시간 (ms)
  isLoading: boolean; // 로딩 상태
  height?: string;    // 높이 값 (CSS 단위)
}

interface RollingNumberProps {
  value: number;        // 표시할 값
  minDigits?: number;   // 최소 자릿수 (예: 2 -> 01)
  isLoading?: boolean;  // 데이터 로딩 중 여부
  className?: string;   // 컨테이너 스타일
  height?: string;      // 텍스트 높이 (기본값: 1em)
}

// ------------------------------------------------------------------
// Sub-Component: Single Digit
// Responsibility: Handles the animation of a single column
// ------------------------------------------------------------------

const RollingDigit: React.FC<RollingDigitProps> = ({ digit, delay, isLoading, height = '1em' }) => {
  const [isSettled, setIsSettled] = useState(false);
  const targetNum = parseInt(digit, 10);
  const isValidNumber = !isNaN(targetNum);
  
  // 0~9 + 0 (11 items). Offset per number is 100% / 11
  const SLOT_COUNT = 11;
  const PERCENTAGE_PER_NUM = 100 / SLOT_COUNT;

  // 로딩 상태가 false로 변하면, 약간의 딜레이 후 '안착(Settled)' 상태로 변경
  useEffect(() => {
    let timer: ReturnType<typeof setTimeout>;
    if (!isLoading) {
      // 순차적인 멈춤 효과를 위해 delay 사용
      timer = setTimeout(() => setIsSettled(true), 100 + delay);
    } else {
      setIsSettled(false);
    }
    return () => clearTimeout(timer);
  }, [isLoading, delay]);

  if (!isValidNumber) return <span>{digit}</span>;

  // Style Calculation
  // 1. Loading: Use CSS Animation (infinite spin)
  // 2. Settled: Translate to specific percentage
  // 3. Just Loaded (before settled): Show 0 or keep spinning (handled by !isSettled logic)
  const transformStyle = !isLoading && isSettled 
    ? `translateY(-${targetNum * PERCENTAGE_PER_NUM}%)` 
    : undefined; // undefined lets the CSS animation class take over or stays at 0

  return (
    <span 
      className="inline-block overflow-hidden relative"
      style={{ height, width: '0.6em', verticalAlign: 'bottom' }}
    >
      <span 
        className={`flex flex-col absolute left-0 top-0 w-full ${
          // 상태에 따른 클래스 적용
          isLoading 
            ? 'animate-roll-infinite' // 무한 회전
            : isSettled 
              ? 'transition-transform duration-[1500ms] ease-[cubic-bezier(0.23,1,0.32,1)]' // 부드러운 감속
              : 'translate-y-0' // 초기 위치
        }`}
        style={{ transform: transformStyle }}
      >
        {getNumberStrip().map((n, i) => (
          <span 
            key={i} 
            className="flex items-center justify-center"
            style={{ height }}
          >
            {n}
          </span>
        ))}
      </span>
      
      {/* Layout Placeholder (Invisible) */}
      <span className="opacity-0" style={{ height, display: 'inline-flex', alignItems: 'center' }}>0</span>
    </span>
  );
};

// ------------------------------------------------------------------
// Main Component: RollingNumber
// Responsibility: Data formatting & distributing props
// ------------------------------------------------------------------

export const RollingNumber: React.FC<RollingNumberProps> = ({ 
  value, 
  minDigits = 1, 
  isLoading = false, 
  className = '',
  height = '1em'
}) => {
  // Memoize digits array to prevent unnecessary re-renders
  const digits = useMemo(() => {
    return formatToDigits(value, minDigits);
  }, [value, minDigits]);

  return (
    <div className={`inline-flex items-baseline ${className}`} aria-label={`${value}`}>
      {digits.map((digitChar, index) => (
        <RollingDigit 
          key={`${index}-${isLoading ? 'load' : 'set'}`} // Key change resets component on state change ensuring animation integrity
          digit={digitChar}
          delay={index * 60} // Cascade effect
          isLoading={isLoading}
          height={height}
        />
      ))}
    </div>
  );
};