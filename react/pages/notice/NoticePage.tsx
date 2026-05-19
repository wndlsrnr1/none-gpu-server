import React from 'react';
import { MessageCircle } from 'lucide-react';
import { useLocation, useNavigate, useSearchParams } from 'react-router';
import { AppPageContent, AppPageHeader, Pagination } from '../../components/Components';
import { useNoticeCategories, useNotices } from '../../hooks/useNotices';
import { resolveNoticeCategoryLabel } from './categoryLabels';
import type { NoticeFilter, NoticeFilterOption } from './types';

const NOTICE_SEARCH_ICON_PATH = '/assets/notice/search-md.svg';
const PAGE_SIZE = 20;

export const NoticePage: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams, setSearchParams] = useSearchParams();
  const rawCategory = searchParams.get('category');
  const noticeCategories = useNoticeCategories();
  const filterOptions = noticeCategories.filterOptions;
  const currentCategory: NoticeFilter = filterOptions.some((option: NoticeFilterOption): boolean => option.value === rawCategory)
    ? rawCategory as NoticeFilter
    : 'ALL';
  const requestedPage = Number(searchParams.get('page'));
  const currentPage = Number.isInteger(requestedPage) && requestedPage > 0 ? requestedPage : 1;
  const currentKeyword = searchParams.get('keyword')?.trim() ?? '';
  const pageSize = PAGE_SIZE;
  const { notices, totalCount, isLoading, isError } = useNotices({
    page: currentPage,
    size: pageSize,
    category: currentCategory,
    keyword: currentKeyword,
  });
  const totalPages = Math.max(1, Math.ceil(totalCount / pageSize));

  const setPage = (page: number): void => {
    const nextPage = Math.max(1, Math.min(page, totalPages));
    const nextParams = new URLSearchParams(searchParams);

    if (nextPage <= 1) {
      nextParams.delete('page');
    } else {
      nextParams.set('page', String(nextPage));
    }

    setSearchParams(nextParams);
  };

  const setCategory = (category: NoticeFilter): void => {
    const nextParams = new URLSearchParams(searchParams);
    nextParams.delete('page');

    if (category === 'ALL') {
      nextParams.delete('category');
    } else {
      nextParams.set('category', category);
    }

    setSearchParams(nextParams);
  };

  const setKeyword = (keyword: string): void => {
    const nextParams = new URLSearchParams(searchParams);
    const nextKeyword = keyword.trim();
    nextParams.delete('page');

    if (nextKeyword.length === 0) {
      nextParams.delete('keyword');
    } else {
      nextParams.set('keyword', nextKeyword);
    }

    setSearchParams(nextParams);
  };

  return (
    <div className="flex min-h-screen w-full flex-col bg-[#F8FAFC]">
      <AppPageHeader title="공지사항" />

      <main className="flex min-h-0 flex-1 overflow-y-auto bg-[#F8FAFC]">
        <AppPageContent
          data-testid="notice-list-content"
          className="flex flex-col gap-[1.25rem] pb-[6rem] pt-[1.5rem]"
        >
        <div className="flex w-full flex-wrap content-start items-center gap-[0.5rem]">
          {filterOptions.map((option: NoticeFilterOption) => {
            const isActive = option.value === currentCategory;

            return (
              <button
                key={option.value}
                type="button"
                onClick={(): void => setCategory(option.value)}
                className={`flex h-[1.875rem] shrink-0 items-center justify-center rounded-full px-[0.75rem] py-[0.375rem] text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] transition-colors ${
                  isActive
                    ? 'bg-[#2B7FFF] text-white'
                    : 'border border-[#E3E8EF] bg-white text-[#364152]'
                }`}
              >
                {option.label}
              </button>
            );
          })}
        </div>

        <label className="relative block h-[2.75rem] w-full">
          <span className="sr-only">공지 검색</span>
          <img
            src={NOTICE_SEARCH_ICON_PATH}
            alt=""
            aria-hidden="true"
            className="absolute left-[0.875rem] top-1/2 h-[1.25rem] w-[1.25rem] -translate-y-1/2"
          />
          <input
            type="text"
            value={currentKeyword}
            onChange={(event): void => setKeyword(event.target.value)}
            placeholder="공지 검색"
            className="h-[2.75rem] w-full rounded-[0.5rem] border border-[#E3E8EF] bg-white py-[0.75rem] pl-[2.625rem] pr-[0.875rem] text-[1rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#121926] shadow-[0_0.0625rem_0.125rem_rgba(16,24,40,0.05)] placeholder:text-[#9AA4B2] focus:border-[#2B7FFF] focus:outline-none"
          />
        </label>

        <button
          type="button"
          aria-label="1:1 문의하기"
          onClick={(): void => {
            void navigate('/support/new');
          }}
          className="flex min-h-[5.1875rem] w-full items-center gap-[0.75rem] rounded-[0.75rem] border border-[#B9D7FF] bg-[#F3F8FF] px-[1rem] py-[0.875rem] text-left shadow-[0_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
        >
          <span className="flex h-[2.25rem] w-[2.25rem] shrink-0 items-center justify-center rounded-[0.625rem] bg-[#2B7FFF] text-white">
            <MessageCircle className="h-[1.125rem] w-[1.125rem]" aria-hidden="true" strokeWidth={2} />
          </span>
          <span className="flex min-w-0 flex-1 flex-col">
            <span className="truncate text-[0.9375rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
              궁금한 점이 있으신가요?
            </span>
            <span className="mt-[0.125rem] text-[0.75rem] font-medium leading-[1rem] tracking-[-0.02em] text-[#697586]">
              답변이 필요하면 1:1 문의로 남겨주세요.
            </span>
          </span>
          <span className="flex h-[2rem] shrink-0 items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[0.75rem] text-[0.8125rem] font-semibold leading-[1rem] tracking-[-0.02em] text-white">
            문의하기
          </span>
        </button>

        {isLoading ? (
          <div className="flex min-h-[12rem] w-full items-center justify-center text-center text-[0.875rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#697586]">
            공지 목록을 불러오는 중입니다.
          </div>
        ) : isError ? (
          <div className="flex min-h-[12rem] w-full items-center justify-center text-center text-[0.875rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#697586]">
            공지 목록을 불러오지 못했습니다.
          </div>
        ) : notices.length > 0 ? (
          <div className="flex w-full flex-col gap-[0.625rem]">
            {notices.map((notice) => {
              const publishedLabel = notice.publishedAt.slice(0, 10);
              const categoryLabel = resolveNoticeCategoryLabel(
                notice.category,
                notice.categoryLabel,
                filterOptions,
              );

              return (
                <button
                  key={notice.id}
                  type="button"
                  onClick={(): void => {
                    void navigate({
                      pathname: `/notice/${notice.id}`,
                      search: location.search,
                    });
                  }}
                  className="flex min-h-[5.125rem] w-full flex-col items-start gap-[0.625rem] rounded-[0.75rem] bg-white p-[1rem] text-left shadow-[0_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition-colors hover:bg-white/90"
                >
                  <span className="flex w-full shrink-0 items-center justify-between gap-[0.5rem]">
                    <span className="inline-flex h-[1.25rem] max-w-[11rem] items-center rounded-[0.25rem] bg-[#EEF2F6] px-[0.3125rem] py-[0.1875rem] text-[0.6875rem] font-medium leading-[0.875rem] tracking-[-0.02em] text-[#697586]">
                      <span className="truncate">{categoryLabel}</span>
                    </span>
                    <span className="shrink-0 text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#9AA4B2]">
                      {publishedLabel}
                    </span>
                  </span>
                  <span className="block w-full shrink-0 truncate text-[1rem] font-semibold leading-[1.375rem] tracking-[-0.02em] text-[#121926]">
                    {notice.title}
                  </span>
                </button>
              );
            })}
          </div>
        ) : (
          <div className="flex min-h-[12rem] w-full flex-col items-center justify-center text-center">
            <div className="text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926]">
              검색 결과가 없습니다.
            </div>
            <p className="mt-[0.5rem] text-[0.875rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#697586]">
              검색어나 카테고리를 바꾸시면 다른 공지를 보실 수 있습니다.
            </p>
          </div>
        )}

        <Pagination
          ariaLabel="공지사항 페이지"
          currentPage={currentPage}
          totalItems={totalCount}
          itemsPerPage={pageSize}
          onPageChange={setPage}
        />
        </AppPageContent>
      </main>
    </div>
  );
};
