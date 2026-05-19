import React from 'react';
import { useNavigate } from 'react-router-dom';
import { AppPageContent, AppPageHeader, AppPageShell } from '../../components/Components';
import { useSupportInquiries } from '../../hooks/useSupportInquiries';
import { SupportInquiryStatusBadge } from './components/SupportInquiryStatusBadge';

export const SupportPage: React.FC = () => {
  const navigate = useNavigate();
  const { inquiries, isLoading, isError } = useSupportInquiries({ page: 0, size: 20, sort: 'createdAt,desc' });

  return (
    <AppPageShell background="bg-[#F8FAFC]" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader title="1:1 문의" />

      <AppPageContent as="main" data-testid="support-list-content" className="flex flex-col gap-[1.25rem] pb-[6rem] pt-[1.5rem]">
        <div className="flex h-[2.125rem] w-full items-center gap-[1.25rem]">
          <h2 className="min-w-0 flex-1 text-[1.375rem] font-semibold leading-[1.75rem] tracking-[-0.02em] text-[#121926]">
            나의 문의
          </h2>
          <button
            type="button"
            onClick={(): void => {
              void navigate('/support/new');
            }}
            className="flex h-[2.125rem] w-[5.9375rem] shrink-0 items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
          >
            1:1 문의하기
          </button>
        </div>

        <div className="flex w-full flex-col gap-[0.625rem]">
          {isLoading ? (
            <section className="flex min-h-[5.125rem] w-full items-center justify-center rounded-[0.75rem] bg-white p-[1rem] text-[0.875rem] font-normal leading-[1.3125rem] tracking-[-0.02em] text-[#697586] shadow-[0px_1px_2px_rgba(16,24,40,0.05)]">
              문의 목록을 불러오는 중입니다.
            </section>
          ) : isError ? (
            <section className="flex min-h-[5.125rem] w-full items-center justify-center rounded-[0.75rem] bg-white p-[1rem] text-center text-[0.875rem] font-normal leading-[1.3125rem] tracking-[-0.02em] text-[#697586] shadow-[0px_1px_2px_rgba(16,24,40,0.05)]">
              문의 목록을 불러오지 못했습니다.
            </section>
          ) : inquiries.length === 0 ? (
            <section className="flex min-h-[5.125rem] w-full items-center justify-center rounded-[0.75rem] bg-white p-[1rem] text-[0.875rem] font-normal leading-[1.3125rem] tracking-[-0.02em] text-[#697586] shadow-[0px_1px_2px_rgba(16,24,40,0.05)]">
              등록된 문의가 없습니다.
            </section>
          ) : (
            inquiries.map((inquiry) => (
              <button
                key={inquiry.id}
                type="button"
                onClick={(): void => {
                  void navigate(`/support/${inquiry.id}`);
                }}
                className="flex min-h-[5.125rem] w-full flex-col items-start gap-[0.625rem] rounded-[0.75rem] bg-white p-[1rem] text-left shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition-colors hover:bg-white/90"
              >
                <span className="flex h-[1.25rem] w-full items-center justify-between gap-[0.5rem]">
                  <SupportInquiryStatusBadge status={inquiry.status} />
                  <time className="shrink-0 text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#9AA4B2]" dateTime={inquiry.createdAt}>
                    {inquiry.createdAt.slice(0, 10)}
                  </time>
                </span>
                <span className="block w-full truncate text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
                  {inquiry.title}
                </span>
              </button>
            ))
          )}
        </div>
      </AppPageContent>
    </AppPageShell>
  );
};
