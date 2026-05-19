import React from 'react';

interface DownloadModalProps {
  isOpen: boolean;
  meetingTitle: string;
  onClose: () => void;
  onDownload: (format: 'word' | 'pdf' | 'hwp') => void;
}

interface DownloadOptionProps {
  iconSrc: string;
  title: string;
  description: string;
  ariaLabel: string;
  disabled?: boolean;
  onClick?: () => void;
}

const DownloadOption: React.FC<DownloadOptionProps> = ({
  iconSrc,
  title,
  description,
  ariaLabel,
  disabled = false,
  onClick,
}) => (
  <button
    type="button"
    aria-label={ariaLabel}
    disabled={disabled}
    onClick={onClick}
    className="flex h-[5.125rem] w-full items-start gap-4 rounded-lg border border-[#E3E8EF] bg-white p-5 text-left transition active:scale-[0.99] disabled:cursor-not-allowed"
  >
    <img src={iconSrc} alt="" aria-hidden="true" className="h-10 w-10 shrink-0" />
    <span className="flex min-w-0 flex-col items-start gap-1">
      <span className="text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
        {title}
      </span>
      <span className="text-[0.875rem] font-normal leading-[1.125rem] tracking-[-0.02em] text-[#697586]">
        {description}
      </span>
    </span>
  </button>
);

export const DownloadModal: React.FC<DownloadModalProps> = ({
  isOpen,
  meetingTitle,
  onClose,
  onDownload,
}) => {
  if (!isOpen) {
    return null;
  }

  return (
    <div className="fixed inset-0 z-[100] flex items-center justify-center bg-black/70 p-4">
      <section
        role="dialog"
        aria-modal="true"
        aria-labelledby="download-modal-title"
        className="w-full max-w-[20.5rem] overflow-hidden rounded-2xl bg-white shadow-[0px_12px_16px_-4px_rgba(16,24,40,0.08),0px_4px_6px_-2px_rgba(16,24,40,0.03)]"
      >
        <header className="flex h-[3.6875rem] w-full items-start gap-6 border-b border-[#EEF2F6] px-5 pb-4 pt-5">
          <div className="min-w-0 flex-1">
            <h2
              id="download-modal-title"
              className="text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926]"
            >
              다운로드
            </h2>
          </div>
          <button
            type="button"
            aria-label="다운로드 모달 닫기"
            onClick={onClose}
            className="flex h-5 w-5 shrink-0 items-center justify-center text-[#121926]"
          >
            <svg width="20" height="20" viewBox="0 0 20 20" fill="none" aria-hidden="true">
              <path
                d="M4.375 4.375L15.625 15.625M15.625 4.375L4.375 15.625"
                stroke="currentColor"
                strokeWidth="1.5"
                strokeLinecap="round"
              />
            </svg>
          </button>
        </header>

        <div className="flex w-full flex-col gap-6 bg-white p-5">
          <div className="flex h-[3.25rem] w-full items-start gap-2.5 rounded-xl border border-[#EEF2F6] bg-[#F8FAFC] p-4">
            <img
              src="/assets/download/file-text.svg"
              alt=""
              aria-hidden="true"
              className="h-5 w-5 shrink-0"
            />
            <p className="min-w-0 flex-1 truncate text-[0.9375rem] font-medium leading-[1.1875rem] tracking-[-0.02em] text-[#4B5565]">
              {meetingTitle}
            </p>
          </div>

          <h3 className="text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926]">
            다운로드 형식을 선택하세요
          </h3>

          <div className="flex w-full flex-col gap-3">
            <DownloadOption
              iconSrc="/assets/download/file-type-doc.svg"
              title="워드 파일"
              description=".docx 형식으로 다운로드"
              ariaLabel="워드 파일 다운로드"
              onClick={() => onDownload('word')}
            />
            <DownloadOption
              iconSrc="/assets/download/file-type-pdf.svg"
              title="PDF 파일"
              description=".pdf 형식으로 다운로드"
              ariaLabel="PDF 파일 다운로드"
              onClick={() => onDownload('pdf')}
            />
            <DownloadOption
              iconSrc="/assets/download/file-type-hwp.svg"
              title="한글오피스 파일"
              description=".hwp 형식으로 다운로드"
              ariaLabel="한글오피스 파일 다운로드"
              onClick={() => onDownload('hwp')}
            />
          </div>
        </div>
      </section>
    </div>
  );
};
