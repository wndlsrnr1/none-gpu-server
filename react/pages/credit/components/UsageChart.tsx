
import React from 'react';

interface UsageChartProps {
  data: number[];
  isLoading?: boolean;
}

export const UsageChart: React.FC<UsageChartProps> = ({ data, isLoading }) => {
  const maxValue = 10;
  const chartData = Array.from({ length: 15 }).map((_, index): number => data[index] ?? 0);
  
  if (isLoading) {
    return (
      <section className="flex h-[19.125rem] w-full flex-col gap-[1.25rem] rounded-[0.75rem] bg-white p-[1rem] shadow-[0px_1px_2px_rgba(16,24,40,0.05)]">
        <div className="flex flex-col gap-[0.375rem]">
          <div className="h-[1.25rem] w-[5.75rem] animate-pulse rounded-[0.375rem] bg-[#EEF2F6]" />
          <div className="h-[0.9375rem] w-[9.25rem] animate-pulse rounded-[0.375rem] bg-[#F8FAFC]" />
        </div>
        <div className="flex flex-1 items-end gap-[0.5rem] pl-[2.25rem]">
          {chartData.map((_, index): React.ReactElement => (
            <div
              key={index}
              className="flex-1 animate-pulse rounded-t-[0.5rem] bg-[#EEF2F6]"
              style={{ height: `${20 + (index % 5) * 10}%` }}
            />
          ))}
        </div>
      </section>
    );
  }

  return (
    <section className="flex h-[19.125rem] w-full flex-col gap-[1.25rem] rounded-[0.75rem] bg-white p-[1rem] shadow-[0px_1px_2px_rgba(16,24,40,0.05)]">
      <div className="flex flex-col justify-center gap-[0.375rem]">
        <h2 className="text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
          회의 생성 추이
        </h2>
        <p className="text-[0.75rem] font-normal leading-[0.9375rem] tracking-[-0.02em] text-[#9AA4B2]">
          최근 15일간의 회의록 생성 통계
        </p>
      </div>

      <div className="relative h-[13.3125rem] w-full">
        <div className="absolute bottom-[1.25rem] left-0 top-0 flex w-[1.75rem] flex-col justify-between">
          {[10, 8, 6, 4, 2, 0].map((value: number): React.ReactElement => (
            <span
              key={value}
              className="text-[0.6875rem] font-medium leading-[0.875rem] tracking-[-0.02em] text-[#77838F]"
            >
              {value}
            </span>
          ))}
        </div>

        <div className="absolute bottom-[1.75rem] left-[2.25rem] right-0 top-[0.4375rem] flex flex-col justify-between">
          {[10, 8, 6, 4, 2, 0].map((value: number): React.ReactElement => (
            <div key={value} className="h-px w-full bg-[#EEEEEE]" aria-hidden="true" />
          ))}
        </div>

        <div className="absolute bottom-[1.25rem] left-[2.25rem] right-0 top-[0.4375rem] flex items-end gap-[0.5rem]">
          {chartData.map((value: number, index: number): React.ReactElement => {
            const height = Math.min(100, Math.max(0, (value / maxValue) * 100));
            return (
              <div key={index} className="flex h-full flex-1 items-end justify-center">
                <div
                  data-testid="credit-usage-chart-bar"
                  className="w-full rounded-t-[0.5rem] bg-[#2B7FFF]"
                  style={{ height: value > 0 ? `${height}%` : '0%' }}
                  aria-label={`${index + 1}일차 ${value}회`}
                />
              </div>
            );
          })}
        </div>

        <div className="absolute bottom-0 left-[2.25rem] right-0 grid grid-cols-3 text-[0.5625rem] font-medium leading-[0.75rem] tracking-[-0.02em] text-[#121926]">
          <span className="text-left">1일</span>
          <span className="text-center">8일</span>
          <span className="text-right">15일</span>
        </div>
      </div>
    </section>
  );
};
