import React from 'react';
import { useLocation, useNavigate, useParams } from 'react-router';
import { AppPageContent, AppPageHeader } from '../../components/Components';
import { useNotice, useNoticeCategories } from '../../hooks/useNotices';
import { resolveNoticeCategoryLabel } from './categoryLabels';

export const NoticeDetailPage: React.FC = () => {
  const location = useLocation();
  const navigate = useNavigate();
  const { id } = useParams();
  const { notice, isLoading, isError } = useNotice(id);
  const noticeCategories = useNoticeCategories();
  const backTarget = `/notice${location.search}`;
  const categoryLabel = notice
    ? resolveNoticeCategoryLabel(notice.category, notice.categoryLabel, noticeCategories.filterOptions)
    : '';
  const publishedDate = notice ? notice.publishedAt.slice(0, 10) : '';

  return (
    <div className="flex min-h-screen w-full flex-col bg-[#F8FAFC]">
      <AppPageHeader title="공지사항" />

      <main className="flex flex-1 bg-[#F8FAFC]">
        <AppPageContent
          data-testid="notice-detail-content"
          className="flex pb-[6rem] pt-[1.5rem]"
        >
        {isLoading ? (
          <section className="flex w-full items-center justify-center rounded-[0.75rem] bg-white p-[1rem] text-center text-[0.875rem] font-normal leading-[1.3125rem] tracking-[-0.02em] text-[#697586] shadow-[0_0.0625rem_0.125rem_rgba(16,24,40,0.05)]">
            공지 내용을 불러오는 중입니다.
          </section>
        ) : notice && !isError ? (
          <article className="flex h-[33.875rem] w-full flex-col items-center justify-end gap-[1rem] rounded-[0.75rem] bg-white p-[1rem] shadow-[0_0.0625rem_0.125rem_rgba(16,24,40,0.05)]">
            <div className="flex w-full flex-col gap-[0.625rem]">
              <div className="flex h-[1.25rem] w-full items-center justify-between gap-[0.5rem]">
                <span className="flex h-[1.25rem] max-w-[10rem] items-center rounded-[0.25rem] bg-[#EEF2F6] px-[0.3125rem] py-[0.1875rem] text-[0.6875rem] font-medium leading-[0.875rem] tracking-[-0.02em] text-[#697586]">
                  <span className="truncate">{categoryLabel}</span>
                </span>
                <time
                  dateTime={publishedDate}
                  className="h-[1.0625rem] text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#9AA4B2]"
                >
                  {publishedDate}
                </time>
              </div>
              <h2 className="min-h-[1.375rem] w-full shrink-0 truncate text-[1rem] font-semibold leading-[1.375rem] tracking-[-0.02em] text-[#121926]">
                {notice.title}
              </h2>
            </div>

            <div className="h-0 w-full border-t border-[#EEF2F6]" />

            <div className="h-[23.625rem] w-full overflow-hidden text-[0.875rem] font-normal leading-[1.3125rem] tracking-[-0.02em] text-[#364152]">
              {notice.content.map((paragraph) => (
                <p key={paragraph} className="mb-[0.75rem] last:mb-0">
                  {paragraph}
                </p>
              ))}
            </div>

            <button
              type="button"
              onClick={(): void => {
                void navigate(backTarget);
              }}
              className="flex h-[2.125rem] w-[4.75rem] items-center justify-center rounded-[0.5rem] bg-[#EEF2F6] px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#4B5565]"
            >
              목록
            </button>
          </article>
        ) : (
          <section className="flex w-full flex-col items-center rounded-[0.75rem] border border-[#E3E8EF] bg-white p-[1rem] text-center shadow-[0_0.0625rem_0.125rem_rgba(16,24,40,0.05)]">
            <h2 className="text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
              공지 내용을 찾지 못했습니다.
            </h2>
            <p className="mt-[0.5rem] text-[0.875rem] font-normal leading-[1.3125rem] tracking-[-0.02em] text-[#697586]">
              삭제되었거나 잘못된 경로일 수 있습니다.
            </p>
            <button
              type="button"
              onClick={(): void => {
                void navigate(backTarget);
              }}
              className="mt-[1.5rem] h-[2.75rem] rounded-[0.5rem] bg-[#EEF2F6] px-[1rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#4B5565]"
            >
              목록으로 돌아가기
            </button>
          </section>
        )}
        </AppPageContent>
      </main>
    </div>
  );
};
