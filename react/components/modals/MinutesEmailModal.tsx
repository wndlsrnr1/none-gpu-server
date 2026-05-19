import React, { useEffect, useState } from "react";
import type { MinutesEmailSendResult } from "../../api/modules/meetings";

interface MinutesEmailModalProps {
  isOpen: boolean;
  meetingTitle: string;
  initialRecipients?: string[];
  isSubmitting?: boolean;
  onClose: () => void;
  onConfirm: (recipients: string[]) => Promise<void> | void;
}

interface MinutesEmailSuccessModalProps {
  isOpen: boolean;
  result: MinutesEmailSendResult | null;
  onClose: () => void;
}

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const MODAL_CARD_CLASS =
  "w-full max-w-[20.5rem] overflow-hidden rounded-[1rem] bg-white shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]";

const normalizeEmail = (value: string): string => value.trim().toLowerCase();

const isValidEmail = (value: string): boolean => EMAIL_REGEX.test(value);

export const MinutesEmailModal: React.FC<MinutesEmailModalProps> = ({
  isOpen,
  meetingTitle,
  initialRecipients = [],
  isSubmitting = false,
  onClose,
  onConfirm,
}) => {
  const [inputValue, setInputValue] = useState("");
  const [recipients, setRecipients] = useState<string[]>([]);
  const [inputError, setInputError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) {
      return;
    }

    const normalized = initialRecipients
      .map(normalizeEmail)
      .filter((email) => email.length > 0);
    const deduped = Array.from(new Set(normalized));

    setRecipients(deduped);
    setInputValue("");
    setInputError(null);
  }, [initialRecipients, isOpen]);

  const canConfirm = recipients.length > 0 && !isSubmitting;

  const tryAddRecipient = (): void => {
    const normalized = normalizeEmail(inputValue);

    if (!normalized) {
      setInputError("이메일을 입력해 주세요.");
      return;
    }

    if (!isValidEmail(normalized)) {
      setInputError("올바른 이메일 형식이 아닙니다.");
      return;
    }

    if (recipients.includes(normalized)) {
      setInputError("이미 추가된 이메일입니다.");
      return;
    }

    setRecipients((prev) => [...prev, normalized]);
    setInputValue("");
    setInputError(null);
  };

  const handleRemoveRecipient = (target: string): void => {
    setRecipients((prev) => prev.filter((email) => email !== target));
  };

  const handleConfirm = async (): Promise<void> => {
    if (!canConfirm) {
      return;
    }
    await onConfirm(recipients);
  };

  if (!isOpen) {
    return null;
  }

  return (
    <div className="fixed inset-0 z-[100] flex items-center justify-center bg-black/70 p-4">
      <section
        role="dialog"
        aria-modal="true"
        aria-labelledby="minutes-email-modal-title"
        className={MODAL_CARD_CLASS}
      >
        <header className="flex h-[3.6875rem] w-full items-start gap-[1.5rem] border-b border-[#EEF2F6] px-[1.25rem] pb-[1rem] pt-[1.25rem]">
          <div className="min-w-0 flex-1">
            <h2
              id="minutes-email-modal-title"
              className="truncate text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926]"
            >
              이메일 보내기
            </h2>
          </div>
          <button
            type="button"
            aria-label="이메일 모달 닫기"
            onClick={onClose}
            disabled={isSubmitting}
            className="flex h-[1.25rem] w-[1.25rem] shrink-0 items-center justify-center disabled:cursor-not-allowed disabled:opacity-50"
          >
            <img src="/assets/email/modal-close.svg" alt="" aria-hidden="true" className="h-[1.25rem] w-[1.25rem]" />
          </button>
        </header>

        <div className="flex w-full flex-col gap-[1.5rem] bg-white p-[1.25rem]">
          <div className="flex h-[3.25rem] w-full items-start gap-[0.625rem] rounded-[0.75rem] border border-[#EEF2F6] bg-[#F8FAFC] p-[1rem]">
            <img
              src="/assets/email/file-text.svg"
              alt=""
              aria-hidden="true"
              className="h-[1.25rem] w-[1.25rem] shrink-0"
            />
            <p className="min-w-0 flex-1 truncate text-[0.9375rem] font-medium leading-[1.1875rem] tracking-[-0.02em] text-[#4B5565]">
              {meetingTitle}
            </p>
          </div>

          <div className="flex w-full flex-col gap-[0.75rem]">
            <div className="flex h-[4.25rem] w-full flex-col gap-[0.375rem]">
              <label
                htmlFor="minutes-email-input"
                className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#364152]"
              >
                이메일
              </label>
              <div className="flex h-[2.75rem] w-full items-center gap-[0.25rem]">
                <input
                  id="minutes-email-input"
                  type="email"
                  value={inputValue}
                  onChange={(event) => {
                    setInputValue(event.target.value);
                    if (inputError) {
                      setInputError(null);
                    }
                  }}
                  onKeyDown={(event) => {
                    if (event.key === "Enter") {
                      event.preventDefault();
                      tryAddRecipient();
                    }
                  }}
                  placeholder="입력 후 Enter"
                  disabled={isSubmitting}
                  className="h-[2.75rem] min-w-0 flex-1 rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#121926] shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#9DC4FF] focus:ring-2 focus:ring-[#EAF2FF] disabled:cursor-not-allowed disabled:opacity-60"
                />
                <button
                  type="button"
                  aria-label="이메일 추가"
                  onClick={tryAddRecipient}
                  disabled={isSubmitting}
                  className="flex h-[2.5rem] w-[4rem] shrink-0 items-center justify-center rounded-[0.5rem] border border-[#9DC4FF] bg-white text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#2B7FFF] shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] disabled:cursor-not-allowed disabled:opacity-60"
                >
                  추가
                </button>
              </div>
            </div>

            {inputError && (
              <p className="-mt-[0.25rem] text-[0.75rem] font-normal leading-[0.9375rem] tracking-[-0.02em] text-[#F04438]">
                {inputError}
              </p>
            )}

            {recipients.length > 0 ? (
              <div className="flex h-[6.625rem] w-full flex-wrap content-start items-start gap-[0.5rem] overflow-y-auto">
                {recipients.map((recipient) => (
                  <span
                    key={recipient}
                    className="inline-flex h-[1.875rem] max-w-full items-center gap-[0.375rem] rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.5rem] py-[0.375rem]"
                  >
                    <span className="min-w-0 max-w-[6.0625rem] truncate text-[0.875rem] font-normal leading-[1.125rem] tracking-[-0.02em] text-[#4B5565]">
                      {recipient}
                    </span>
                    <button
                      type="button"
                      onClick={() => handleRemoveRecipient(recipient)}
                      disabled={isSubmitting}
                      className="flex h-[0.875rem] w-[0.875rem] shrink-0 items-center justify-center disabled:cursor-not-allowed disabled:opacity-50"
                      aria-label={`${recipient} 삭제`}
                    >
                      <img src="/assets/email/chip-remove.svg" alt="" aria-hidden="true" className="h-[0.875rem] w-[0.875rem]" />
                    </button>
                  </span>
                ))}
              </div>
            ) : (
              <div className="flex h-[6.25rem] w-full items-center justify-center p-[0.75rem]">
                <p className="text-center text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#9AA4B2]">
                  추가된 이메일이 없습니다.
                </p>
              </div>
            )}
          </div>
        </div>

        <footer className="flex h-[5.1875rem] w-full items-center gap-[0.75rem] bg-white px-[1rem] pb-[1rem] pt-[0.75rem]">
          <button
            type="button"
            onClick={onClose}
            disabled={isSubmitting}
            className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926] shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] disabled:cursor-not-allowed disabled:opacity-60"
          >
            취소
          </button>
          <button
            type="button"
            onClick={handleConfirm}
            disabled={!canConfirm}
            className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-white shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] disabled:cursor-not-allowed disabled:bg-[#EEF2F6] disabled:text-[#CDD5DF]"
          >
            {isSubmitting ? "전송 중..." : "전송하기"}
          </button>
        </footer>
      </section>
    </div>
  );
};

export const MinutesEmailSuccessModal: React.FC<MinutesEmailSuccessModalProps> = ({
  isOpen,
  result,
  onClose,
}) => {
  if (!isOpen || !result) {
    return null;
  }

  const resultText = `요청 ${result.requestedCount}건 중 성공 ${result.sentCount}건, 실패 ${result.failedCount}건`;

  return (
    <div className="fixed inset-0 z-[100] flex items-center justify-center bg-black/70 p-4">
      <section
        role="dialog"
        aria-modal="true"
        aria-labelledby="minutes-email-success-title"
        className={MODAL_CARD_CLASS}
      >
        <div className="flex w-full flex-col items-center justify-center gap-[1rem] bg-white p-[1.25rem]">
          <img
            src="/assets/email/check-circle.svg"
            alt=""
            aria-hidden="true"
            className="h-[2.5rem] w-[2.5rem] shrink-0"
          />
          <div className="flex w-full flex-col gap-[0.5rem]">
            <h2
              id="minutes-email-success-title"
              className="text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926]"
            >
              메일 전송 완료
            </h2>
            <p className="text-center text-[0.9375rem] font-normal leading-[1.40625rem] tracking-[-0.02em] text-[#697586]">
              {resultText}
            </p>
          </div>
        </div>

        <footer className="flex h-[5.1875rem] w-full items-center bg-white px-[1rem] pb-[1rem] pt-[0.75rem]">
          <button
            type="button"
            onClick={onClose}
            className="flex h-[3.4375rem] w-full items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-white shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)]"
          >
            확인
          </button>
        </footer>
      </section>
    </div>
  );
};
