import React from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { AppPageContent, AppPageHeader, AppPageShell } from '../../components/Components';
import { useSupportInquiry } from '../../hooks/useSupportInquiries';
import { SupportInquiryStatusBadge } from './components/SupportInquiryStatusBadge';

export const SupportDetailPage: React.FC = () => {
  const navigate = useNavigate();
  const { id } = useParams<{ id: string }>();
  const { inquiry, isLoading, isError } = useSupportInquiry(id);

  return (
    <AppPageShell background="bg-[#F8FAFC]" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader title="1:1 문의 상세" />

      <AppPageContent as="main" data-testid="support-detail-content" className="flex pb-[6rem] pt-[1.5rem]">
        {isLoading ? (
          <section className="flex w-full items-center justify-center rounded-[0.75rem] bg-white p-[1rem] text-center text-[0.875rem] font-normal leading-[1.3125rem] tracking-[-0.02em] text-[#697586] shadow-[0px_1px_2px_rgba(16,24,40,0.05)]">
            문의 내용을 불러오는 중입니다.
          </section>
        ) : inquiry && !isError ? (
          <article className="flex w-full flex-col items-center gap-[1rem] rounded-[0.75rem] bg-white p-[1rem] shadow-[0px_1px_2px_rgba(16,24,40,0.05)]">
            <div className="flex w-full flex-col gap-[0.625rem]">
              <div className="flex h-[1.25rem] w-full items-center justify-between gap-[0.5rem]">
                <SupportInquiryStatusBadge status={inquiry.status} />
                <time
                  className="shrink-0 text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#9AA4B2]"
                  dateTime={inquiry.createdAt}
                >
                  {inquiry.createdAt.slice(0, 10)}
                </time>
              </div>
              <h2 className="min-h-[2.5rem] w-full text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
                {inquiry.title}
              </h2>
            </div>

            <div className="h-0 w-full border-t border-[#EEF2F6]" />

            <p className="w-full whitespace-pre-wrap text-[0.875rem] font-normal leading-[1.5] tracking-[-0.02em] text-[#364152]">
              {inquiry.content}
            </p>

            <div className="flex min-h-[9.5rem] w-full items-center rounded-[0.5rem] border border-[#EEF2F6] bg-[#F8FAFC] p-[1rem]">
              {inquiry.status === 'ANSWERED' && inquiry.answer ? (
                <p className="w-full whitespace-pre-wrap text-[0.875rem] font-normal leading-[1.5] tracking-[-0.02em] text-[#364152]">
                  {inquiry.answer}
                </p>
              ) : (
                <p className="w-full text-center text-[0.875rem] font-normal leading-[1.3125rem] tracking-[-0.02em] text-[#9AA4B2]">
                  답변이 등록되지 않았습니다.
                </p>
              )}
            </div>

            <button
              type="button"
              onClick={(): void => {
                void navigate('/support');
              }}
              className="flex h-[2.125rem] w-[4.75rem] items-center justify-center rounded-[0.5rem] bg-[#EEF2F6] px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#4B5565]"
            >
              목록으로
            </button>
          </article>
        ) : (
          <section className="flex w-full flex-col items-center rounded-[0.75rem] border border-[#E3E8EF] bg-white p-[1rem] text-center shadow-[0px_1px_2px_rgba(16,24,40,0.05)]">
            <h2 className="text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
              문의 내용을 찾지 못했습니다.
            </h2>
            <p className="mt-[0.5rem] text-[0.875rem] font-normal leading-[1.3125rem] tracking-[-0.02em] text-[#697586]">
              삭제되었거나 잘못된 경로일 수 있습니다.
            </p>
            <button
              type="button"
              onClick={(): void => {
                void navigate('/support');
              }}
              className="mt-[1.5rem] h-[2.75rem] rounded-[0.5rem] bg-[#EEF2F6] px-[1rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#4B5565]"
            >
              목록으로 돌아가기
            </button>
          </section>
        )}
      </AppPageContent>
    </AppPageShell>
  );
};
