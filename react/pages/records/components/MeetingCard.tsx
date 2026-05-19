import React from "react";
import { Meeting } from "../../../types";

interface MeetingCardProps {
  meeting: Meeting;
  onDetail: (id: string) => void;
  onDownload: (id: string) => void;
  onEmail: (id: string) => void;
  onDelete: (id: string) => void;
  isMenuOpen: boolean;
  onToggleMenu: (id: string) => void;
  onCloseMenu: () => void;
}

export const MeetingCard: React.FC<MeetingCardProps> = ({
  meeting,
  onDetail,
  onDownload,
  onEmail,
  onDelete,
  isMenuOpen,
  onToggleMenu,
  onCloseMenu,
}) => {
  const meetingDate = meeting.date
    ? new Date(meeting.date).toISOString().split("T")[0]
    : "";

  const handleDeleteClick = (): void => {
    onCloseMenu();
    onDelete(meeting.id);
  };

  return (
    <article className="relative flex w-full flex-col gap-4 rounded-xl bg-white p-4 shadow-[0_1px_2px_rgba(16,24,40,0.05)]">
      <div className="flex min-h-[2.9375rem] w-full flex-col justify-center gap-2.5">
        <div className="flex h-5 w-full items-start gap-2">
          <h2 className="min-w-0 flex-1 truncate text-[1rem] font-semibold leading-5 tracking-[-0.02em] text-[#121926]">
            {meeting.title}
          </h2>
          <button
            type="button"
            aria-label="회의록 더보기"
            aria-expanded={isMenuOpen}
            onClick={() => onToggleMenu(meeting.id)}
            className={`flex h-5 w-5 shrink-0 items-center justify-center rounded transition active:scale-95 ${
              isMenuOpen ? "bg-[#F8FAFC]" : "bg-transparent"
            }`}
          >
            <svg
              className="h-5 w-5"
              viewBox="0 0 20 20"
              fill="none"
              aria-hidden="true"
            >
              <path
                d="M10 4.375H10.0063M10 10H10.0063M10 15.625H10.0063"
                stroke="#697586"
                strokeWidth="2.5"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          </button>
        </div>

        <div className="flex h-[1.0625rem] w-full items-center gap-2 text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#9AA4B2]">
          <div className="flex shrink-0 items-center gap-1">
            <img
              src="/assets/records/calendar-dots.svg"
              alt=""
              aria-hidden="true"
              className="h-4 w-4"
            />
            <span>{meetingDate}</span>
          </div>
          <span className="shrink-0 text-[#CDD5DF]">|</span>
          <div className="flex min-w-0 items-center gap-1">
            <img
              src="/assets/records/user.svg"
              alt=""
              aria-hidden="true"
              className="h-4 w-4 object-contain"
            />
            <span className="min-w-0 truncate">{meeting.author || "이름"}</span>
          </div>
        </div>
      </div>

      <div className="flex h-9 w-full items-center gap-[0.5625rem]">
        <button
          type="button"
          onClick={() => onDetail(meeting.id)}
          className="flex h-9 min-w-0 flex-1 items-center justify-center rounded-lg bg-[#EAF2FF] px-3 py-2 text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#2B7FFF] transition active:scale-[0.99]"
        >
          상세보기
        </button>

        <button
          type="button"
          aria-label="회의록 저장"
          onClick={() => onDownload(meeting.id)}
          className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-[#9DC4FF] bg-white shadow-[0_1px_2px_rgba(16,24,40,0.05)] transition active:scale-95"
        >
          <img
            src="/assets/records/download-01.svg"
            alt=""
            aria-hidden="true"
            className="h-4 w-4"
          />
        </button>

        <button
          type="button"
          aria-label="회의록 이메일 보내기"
          onClick={() => onEmail(meeting.id)}
          className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg border border-[#9DC4FF] bg-white shadow-[0_1px_2px_rgba(16,24,40,0.05)] transition active:scale-95"
        >
          <img
            src="/assets/records/mail-02.svg"
            alt=""
            aria-hidden="true"
            className="h-4 w-4"
          />
        </button>
      </div>

      {isMenuOpen && (
        <div className="absolute right-4 top-[2.125rem] z-20 flex h-[2.375rem] w-[6.25rem] flex-col items-start gap-2.5 rounded-lg border border-[#EEF2F6] bg-white p-0.5 shadow-[0_4px_8px_-2px_rgba(16,24,40,0.1),0_2px_4px_-2px_rgba(16,24,40,0.06)]">
          <button
            type="button"
            onClick={handleDeleteClick}
            className="flex h-[2.125rem] w-24 items-center justify-center gap-1 rounded-lg px-3 py-2 text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#F04438] transition hover:bg-[#FEF3F2] active:scale-[0.98]"
          >
            <img
              src="/assets/records/trash-01.svg"
              alt=""
              aria-hidden="true"
              className="h-4 w-4"
            />
            <span>삭제하기</span>
          </button>
        </div>
      )}
    </article>
  );
};
