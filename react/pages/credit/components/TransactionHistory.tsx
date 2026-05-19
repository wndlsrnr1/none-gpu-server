
import React, { useState } from 'react';
import { Transaction } from '../types';

interface TransactionHistoryProps {
  transactions: Transaction[];
  isLoading?: boolean;
}

export const TransactionHistory: React.FC<TransactionHistoryProps> = ({ transactions, isLoading }) => {
  const [visibleCount, setVisibleCount] = useState(3);
  const currentData = transactions.slice(0, visibleCount);

  if (isLoading) {
    return (
      <section className="flex w-full flex-col gap-[1rem] rounded-[0.75rem] bg-white p-[1rem] shadow-[0px_1px_2px_rgba(16,24,40,0.05)]">
        <div className="h-[1.25rem] w-[3.75rem] animate-pulse rounded-[0.375rem] bg-[#EEF2F6]" />
        <div className="flex flex-col">
          {[0, 1, 2].map((index: number): React.ReactElement => (
            <div key={index} className="flex h-[4.3125rem] items-center border-t border-[#F8FAFC] py-[1rem]">
              <div className="flex flex-1 flex-col gap-[0.25rem]">
                <div className="h-[1.125rem] w-[9rem] animate-pulse rounded-[0.375rem] bg-[#EEF2F6]" />
                <div className="h-[0.9375rem] w-[5.75rem] animate-pulse rounded-[0.375rem] bg-[#F8FAFC]" />
              </div>
              <div className="h-[1.3125rem] w-[3.625rem] animate-pulse rounded-full bg-[#DCFAE6]" />
            </div>
          ))}
        </div>
      </section>
    );
  }

  return (
    <section className="flex w-full flex-col gap-[1rem] rounded-[0.75rem] bg-white p-[1rem] shadow-[0px_1px_2px_rgba(16,24,40,0.05)]">
      <h2 className="text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
        결제 내역
      </h2>

      <div className="flex flex-col">
        {currentData.map((t) => {
          const date = new Date(t.createdAt);
          const dateParts = new Intl.DateTimeFormat('ko-KR', {
            timeZone: 'Asia/Seoul',
            year: 'numeric',
            month: '2-digit',
            day: '2-digit',
            hour: '2-digit',
            minute: '2-digit',
            hour12: false,
          }).formatToParts(date);
          const year = dateParts.find((part): boolean => part.type === 'year')?.value ?? '0000';
          const month = dateParts.find((part): boolean => part.type === 'month')?.value ?? '00';
          const day = dateParts.find((part): boolean => part.type === 'day')?.value ?? '00';
          const hour = dateParts.find((part): boolean => part.type === 'hour')?.value ?? '00';
          const minute = dateParts.find((part): boolean => part.type === 'minute')?.value ?? '00';
          const dateStr = `${year}.${month}.${day} ${hour}:${minute}`;
          const priceText = `${(t.price ?? 0).toLocaleString('ko-KR')}원 · ${t.description || '스타터 패키지'}`;
          
          return (
            <div key={t.id} className="flex h-[4.3125rem] items-center border-t border-[#F8FAFC] py-[1rem]">
              <div className="flex min-w-0 flex-1 flex-col items-start gap-[0.25rem]">
                <span className="max-w-full truncate text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#364152]">
                  {priceText}
                </span>
                <span className="text-[0.75rem] font-normal leading-[0.9375rem] tracking-[-0.02em] text-[#9AA4B2]/80">
                  {dateStr}
                </span>
              </div>
              <span className="ml-[0.75rem] flex h-[1.3125rem] shrink-0 items-center justify-center rounded-full bg-[#DCFAE6] px-[0.4375rem] text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-[#17B26A]">
                결제 완료
              </span>
            </div>
          );
        })}
        {currentData.length === 0 && (
          <div className="border-t border-[#F8FAFC] py-[2rem] text-center text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#9AA4B2]">
            결제 내역이 없습니다.
          </div>
        )}
      </div>
      
      {visibleCount < transactions.length && (
        <button
          type="button"
          onClick={(): void => setVisibleCount((count: number): number => Math.min(transactions.length, count + 3))}
          className="flex h-[2.125rem] w-full items-center justify-center rounded-[0.5rem] bg-[#EEF2F6] px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#4B5565] transition active:scale-[0.99]"
        >
          더보기
        </button>
      )}
    </section>
  );
};
