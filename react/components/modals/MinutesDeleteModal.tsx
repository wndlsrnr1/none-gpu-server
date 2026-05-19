import React from 'react';

interface MinutesDeleteModalProps {
  isOpen: boolean;
  meetingTitle: string;
  isDeleting?: boolean;
  onClose: () => void;
  onConfirm: () => Promise<void> | void;
}

export const MinutesDeleteModal: React.FC<MinutesDeleteModalProps> = ({
  isOpen,
  meetingTitle,
  isDeleting = false,
  onClose,
  onConfirm,
}) => {
  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-[100] flex items-center justify-center bg-black/80 p-4">
      <section
        role="dialog"
        aria-modal="true"
        aria-labelledby="minutes-delete-title"
        aria-describedby="minutes-delete-description"
        className="w-full max-w-[20.5rem] overflow-hidden rounded-2xl bg-white shadow-[0px_12px_16px_-4px_rgba(16,24,40,0.08),0px_4px_6px_-2px_rgba(16,24,40,0.03)]"
      >
        <div className="flex flex-col items-center gap-4 bg-white px-5 pb-5 pt-8 text-center">
          <div className="flex w-full flex-col items-center gap-2">
            <h2
              id="minutes-delete-title"
              className="w-full text-center text-[18px] font-semibold leading-[128%] tracking-[-0.02em] text-[#121926]"
            >
              회의록 삭제
            </h2>
            <p
              id="minutes-delete-description"
              className="w-full whitespace-pre-line break-keep text-center text-[15px] font-normal leading-[150%] tracking-[-0.02em] text-[#697586]"
            >
              {`"${meetingTitle}" 회의록을 삭제하시겠습니까?\n삭제된 데이터는 복구할 수 없습니다.`}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-3 bg-white px-4 pb-4 pt-3">
          <button
            type="button"
            onClick={onClose}
            disabled={isDeleting}
            className="flex h-[55px] flex-1 items-center justify-center rounded-lg border border-[#E3E8EF] bg-white px-[22px] py-4 text-[18px] font-semibold leading-[128%] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] disabled:cursor-not-allowed disabled:opacity-60"
          >
            닫기
          </button>
          <button
            type="button"
            onClick={onConfirm}
            disabled={isDeleting}
            className="flex h-[55px] flex-1 items-center justify-center rounded-lg bg-[#F04438] px-[22px] py-4 text-[18px] font-semibold leading-[128%] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] disabled:cursor-not-allowed disabled:opacity-60"
          >
            {isDeleting ? '삭제 중...' : '삭제하기'}
          </button>
        </div>
      </section>
    </div>
  );
};
