
import React from 'react';
import { useNavigate } from 'react-router';
import { CreditIcons } from './CreditIcons';
import { CreditStat, CreditUsageSummary } from '../types';

interface CreditStatsProps {
  remainingHours: number;
  remainingMinutes: number;
  usageSummary: CreditUsageSummary;
  stats: CreditStat[];
  isLoading?: boolean;
}

export const CreditStats: React.FC<CreditStatsProps> = ({
  remainingHours,
  remainingMinutes,
  usageSummary,
  stats,
  isLoading,
}) => {
  const navigate = useNavigate();

  return (
    <section className="flex flex-col gap-[1.25rem]">
      <div className="flex w-full flex-col overflow-hidden rounded-[0.75rem] bg-white shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]">
        <div className="flex h-[1.9375rem] items-center justify-center bg-[rgba(86,97,255,0.1)] px-[0.9375rem] text-center text-[0.75rem] font-bold leading-[0.9375rem] tracking-[-0.02em] text-[#5661FF]">
          {usageSummary.packageStatusText}
        </div>

        <div className="flex flex-col gap-[0.75rem] px-[1.25rem] pt-[1rem]">
          <div className="flex flex-col gap-[0.3125rem]">
            <span className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#697586]">
              남은 이용 시간
            </span>
            <div className="flex items-end gap-[0.5rem]">
              <strong className="text-[1.5rem] font-bold leading-[1.9375rem] tracking-[-0.02em] text-[#121926]">
                {isLoading ? '--' : `${remainingHours}시간 ${remainingMinutes}분`}
              </strong>
              <span className="pb-[0.1875rem] text-[0.875rem] font-medium leading-[1.3125rem] tracking-[-0.02em] text-[#9AA4B2]">
                /{usageSummary.totalHours}시간
              </span>
            </div>
          </div>

          <div className="relative flex h-[6.875rem] w-full items-center justify-center">
            <svg
              className="absolute bottom-[0.6875rem] left-1/2 h-[5rem] w-[10rem] -translate-x-1/2 overflow-visible"
              viewBox="0 0 180 90"
              aria-hidden="true"
            >
              <path
                d="M10 80A80 80 0 0 1 170 80"
                fill="none"
                pathLength={100}
                stroke="#E3E8EF"
                strokeLinecap="round"
                strokeWidth={10}
              />
              <path
                d="M10 80A80 80 0 0 1 170 80"
                fill="none"
                pathLength={100}
                stroke="url(#creditUsageGradient)"
                strokeDasharray={`${isLoading ? 0 : usageSummary.usagePercentage} 100`}
                strokeLinecap="round"
                strokeWidth={10}
              />
              <defs>
                <linearGradient id="creditUsageGradient" x1="10" x2="170" y1="80" y2="80">
                  <stop stopColor="#0BA5FF" />
                  <stop offset="1" stopColor="#5661FF" />
                </linearGradient>
              </defs>
            </svg>
            <span className="absolute bottom-[1.25rem] left-1/2 -translate-x-1/2 text-[1.5rem] font-bold leading-[1.9375rem] tracking-[-0.02em] text-[#2B7FFF]">
              {isLoading ? '--' : `${usageSummary.usagePercentage}%`}
            </span>
          </div>
        </div>

        <div className="flex flex-col gap-[0.75rem] px-[1.25rem] pb-[1rem] pt-[0.75rem]">
          <div className="flex h-[4.75rem] w-full items-center rounded-[0.5rem] bg-[#F8FAFC] p-[1rem]">
            <div className="flex min-w-0 flex-1 flex-col items-start gap-[0.25rem]">
              <span className="text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-[#4B5565]/80">
                {usageSummary.packageName}
              </span>
              <strong className="text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
                {usageSummary.totalHours}시간 사용 가능
              </strong>
            </div>
            <button
              type="button"
              onClick={(): void => navigate('/credit/purchase')}
              className="flex h-[2.75rem] w-[4.25rem] shrink-0 items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.125rem] py-[0.75rem] text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
            >
              충전
            </button>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-3 gap-[0.5rem]">
        {stats.map((stat: CreditStat): React.ReactElement => {
          return (
            <div
              key={stat.label}
              className="flex h-[5.625rem] min-w-0 flex-col items-center gap-[0.5rem] rounded-[0.75rem] bg-white px-0 py-[0.875rem] text-center shadow-[0px_1px_2px_rgba(16,24,40,0.05)]"
            >
              <div className="flex h-[1rem] w-[1rem] items-center justify-center text-[#9AA4B2] [&_svg]:h-[1rem] [&_svg]:w-[1rem]">
                {stat.icon === 'time' && <CreditIcons.Time />}
                {stat.icon === 'count' && <CreditIcons.Count />}
                {stat.icon === 'department' && <CreditIcons.Department />}
              </div>
              <div className="flex w-full min-w-0 flex-col items-center gap-[0.375rem]">
                <span className="max-w-full truncate px-[0.25rem] text-[0.6875rem] font-medium leading-[0.875rem] tracking-[-0.02em] text-[#697586]/80">
                  {stat.label}
                </span>
                <strong className="max-w-full truncate px-[0.25rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#121926]">
                  {isLoading ? '-' : stat.value}
                </strong>
              </div>
            </div>
          );
        })}
      </div>
    </section>
  );
};
