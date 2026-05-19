import React from 'react';

const DEFAULT_PAGE_GROUP_SIZE = 5;

interface PaginationProps {
  currentPage: number;
  totalItems: number;
  itemsPerPage: number;
  onPageChange: (page: number) => void;
  ariaLabel: string;
  className?: string;
  pageGroupSize?: number;
}

export const Pagination: React.FC<PaginationProps> = ({
  currentPage,
  totalItems,
  itemsPerPage,
  onPageChange,
  ariaLabel,
  className,
  pageGroupSize = DEFAULT_PAGE_GROUP_SIZE,
}) => {
  const visibleTotalPages = Math.max(1, Math.ceil(totalItems / itemsPerPage));
  const safeCurrentPage = Math.min(Math.max(1, currentPage), visibleTotalPages);
  const pageGroupStart =
    Math.floor((safeCurrentPage - 1) / pageGroupSize) * pageGroupSize + 1;
  const visiblePages = Array.from(
    { length: pageGroupSize },
    (_, index) => pageGroupStart + index,
  );

  return (
    <nav
      aria-label={ariaLabel}
      className={`mt-8 flex animate-enter items-center justify-center gap-2 ${className || ''}`}
    >
      <button
        type="button"
        onClick={() => onPageChange(Math.max(1, safeCurrentPage - 1))}
        disabled={safeCurrentPage === 1}
        aria-label="이전 페이지"
        className="flex h-9 w-9 items-center justify-center rounded-lg text-[#9AA4B2] transition-colors hover:bg-[#EAF2FF] hover:text-[#2B7FFF] disabled:opacity-30 disabled:hover:bg-transparent disabled:hover:text-[#9AA4B2]"
      >
        <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2.5} aria-hidden="true">
          <path strokeLinecap="round" strokeLinejoin="round" d="M15.75 19.5L8.25 12l7.5-7.5" />
        </svg>
      </button>

      <div className="flex items-center gap-1.5 rounded-lg border border-[#E3E8EF] bg-white p-1 shadow-[0_1px_2px_rgba(16,24,40,0.05)]">
        {visiblePages.map((page) => {
          const isActive = safeCurrentPage === page;
          const isDisabled = page > visibleTotalPages;

          return (
            <button
              key={page}
              type="button"
              onClick={() => onPageChange(page)}
              disabled={isDisabled}
              aria-label={isDisabled ? `${page} 페이지, 사용할 수 없음` : `${page} 페이지`}
              aria-current={isActive ? 'page' : undefined}
              className={`h-9 w-9 rounded-lg text-[13px] font-bold transition-all duration-300 ${
                isActive
                  ? 'bg-[#2B7FFF] text-white shadow-[0_4px_8px_-2px_rgba(43,127,255,0.35)]'
                  : isDisabled
                    ? 'cursor-not-allowed bg-[#E3E8EF] text-[#9AA4B2] opacity-60'
                  : 'text-[#697586] hover:bg-[#EAF2FF] hover:text-[#2B7FFF]'
              }`}
            >
              {page}
            </button>
          );
        })}
      </div>

      <button
        type="button"
        onClick={() => onPageChange(Math.min(visibleTotalPages, safeCurrentPage + 1))}
        disabled={safeCurrentPage === visibleTotalPages}
        aria-label="다음 페이지"
        className="flex h-9 w-9 items-center justify-center rounded-lg text-[#9AA4B2] transition-colors hover:bg-[#EAF2FF] hover:text-[#2B7FFF] disabled:opacity-30 disabled:hover:bg-transparent disabled:hover:text-[#9AA4B2]"
      >
        <svg className="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2.5} aria-hidden="true">
          <path strokeLinecap="round" strokeLinejoin="round" d="M8.25 4.5l7.5 7.5-7.5 7.5" />
        </svg>
      </button>
    </nav>
  );
};
