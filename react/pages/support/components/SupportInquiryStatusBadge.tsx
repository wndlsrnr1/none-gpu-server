import React from 'react';
import type { SupportInquiryStatus } from '../types';

interface SupportInquiryStatusBadgeProps {
  status: SupportInquiryStatus;
}

export const SupportInquiryStatusBadge: React.FC<SupportInquiryStatusBadgeProps> = ({ status }) => {
  const isAnswered = status === 'ANSWERED';

  return (
    <span
      className={`inline-flex h-[1.25rem] shrink-0 items-center justify-center rounded-[0.25rem] px-[0.3125rem] py-[0.1875rem] text-[0.6875rem] font-medium leading-[0.875rem] tracking-[-0.02em] ${
        isAnswered ? 'bg-[#EAF2FF] text-[#2B7FFF]' : 'bg-[#EEF2F6] text-[#697586]'
      }`}
    >
      {isAnswered ? '답변 완료' : '답변 대기'}
    </span>
  );
};
