import React from 'react';
import { useNavigate } from 'react-router-dom';
import { AppBottomActionBar, AppPageContent, AppPageHeader, AppPageShell } from '../../components/Components';
import { useCreateSupportInquiry } from '../../hooks/useSupportInquiries';

export const SupportCreatePage: React.FC = () => {
  const navigate = useNavigate();
  const createSupportInquiryMutation = useCreateSupportInquiry();
  const [title, setTitle] = React.useState<string>('');
  const [content, setContent] = React.useState<string>('');

  const handleBack = (): void => {
    void navigate('/support');
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();

    const trimmedTitle = title.trim();
    const trimmedContent = content.trim();

    if (!trimmedTitle || !trimmedContent) {
      alert('문의 제목과 문의 내용을 입력해주세요.');
      return;
    }

    try {
      const inquiry = await createSupportInquiryMutation.mutateAsync({
        title: trimmedTitle,
        content: trimmedContent,
      });

      void navigate(`/support/${inquiry.id}`);
    } catch {
      alert('문의 등록에 실패했습니다. 잠시 후 다시 시도해주세요.');
    }
  };

  return (
    <AppPageShell background="bg-white" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader title="1:1 문의하기" />

      <form onSubmit={handleSubmit} className="flex min-h-[calc(100vh-3.5rem)] flex-col bg-white">
        <AppPageContent as="main" data-testid="support-create-content" className="flex flex-1 flex-col gap-[1.25rem] py-[1.5rem] pb-[8.25rem]">
          <div className="flex flex-col gap-[0.375rem]">
            <label htmlFor="support-inquiry-title" className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#364152]">
              문의 제목
            </label>
            <input
              id="support-inquiry-title"
              value={title}
              onChange={(event: React.ChangeEvent<HTMLInputElement>): void => setTitle(event.target.value)}
              placeholder="문의 제목 입력"
              className="h-[2.75rem] w-full rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF]"
            />
          </div>

          <div className="flex flex-1 flex-col gap-[0.375rem]">
            <label htmlFor="support-inquiry-content" className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#364152]">
              문의 내용
            </label>
            <textarea
              id="support-inquiry-content"
              value={content}
              onChange={(event: React.ChangeEvent<HTMLTextAreaElement>): void => setContent(event.target.value)}
              placeholder="문의 내용 입력"
              className="h-[21rem] w-full resize-none rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[0.9375rem] font-normal leading-[1.5] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF]"
            />
          </div>
        </AppPageContent>

        <AppBottomActionBar className="fixed inset-x-0 bottom-0 z-30 border-t border-[#EEF2F6] shadow-none" contentClassName="flex h-[4.6875rem] gap-[0.75rem] px-[1rem] pb-[0.75rem] pt-[0.5rem]">
          <button
            type="button"
            onClick={handleBack}
            className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[1rem] py-[0.625rem] text-center text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
          >
            취소
          </button>
          <button
            type="submit"
            disabled={createSupportInquiryMutation.isPending}
            className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] py-[1rem] text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
          >
            {createSupportInquiryMutation.isPending ? '등록 중' : '등록'}
          </button>
        </AppBottomActionBar>
      </form>
    </AppPageShell>
  );
};
