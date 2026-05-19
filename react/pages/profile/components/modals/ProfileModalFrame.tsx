import React from 'react';

type ProfileModalButtonTone = 'primary' | 'secondary' | 'danger';
type ProfileStatusIconTone = 'success' | 'warning' | 'neutral';

interface ProfileModalFrameProps {
  title?: string;
  titleId: string;
  ariaDescribedBy?: string;
  onClose?: () => void;
  closeLabel?: string;
  children: React.ReactNode;
}

interface ProfileModalPasswordFieldProps extends Omit<React.InputHTMLAttributes<HTMLInputElement>, 'type'> {
  id: string;
  label: string;
  error?: React.ReactNode;
}

interface ProfileStatusModalProps {
  title: string;
  description: React.ReactNode;
  iconTone?: ProfileStatusIconTone;
  actionLabel?: string;
  actionTone?: ProfileModalButtonTone;
  onAction?: () => void;
}

export const PROFILE_MODAL_PRIMARY_BUTTON_CLASS =
  'flex h-[3.4375rem] w-full flex-1 items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] py-[1rem] text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-white shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition active:scale-[0.99] disabled:cursor-not-allowed';

export const PROFILE_MODAL_SECONDARY_BUTTON_CLASS =
  'flex h-[3.4375rem] w-full flex-1 items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[1.375rem] py-[1rem] text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926] shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition active:scale-[0.99] disabled:cursor-not-allowed disabled:opacity-60';

export const PROFILE_MODAL_DANGER_BUTTON_CLASS =
  'flex h-[3.4375rem] w-full flex-1 items-center justify-center rounded-[0.5rem] bg-[#F04438] px-[1.375rem] py-[1rem] text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-white shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition active:scale-[0.99] disabled:cursor-not-allowed';

export const PROFILE_MODAL_DISABLED_BUTTON_CLASS =
  'flex h-[3.4375rem] w-full flex-1 cursor-not-allowed items-center justify-center rounded-[0.5rem] bg-[#EEF2F6] px-[1.375rem] py-[1rem] text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#CDD5DF] shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)]';

const PROFILE_MODAL_CARD_CLASS =
  'w-full max-w-[20.5rem] overflow-hidden rounded-[1rem] bg-white shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]';

const PROFILE_MODAL_INPUT_CLASS =
  'h-[2.75rem] w-full rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#121926] shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] outline-none transition placeholder:text-[#9AA4B2] focus:border-[#2B7FFF] focus:ring-2 focus:ring-[#2B7FFF]/15 disabled:cursor-not-allowed';

export const ProfileModalFrame: React.FC<ProfileModalFrameProps> = ({
  title,
  titleId,
  ariaDescribedBy,
  onClose,
  closeLabel = '모달 닫기',
  children,
}) => (
  <div className="fixed inset-0 z-[100] flex items-center justify-center bg-black/50 p-[1rem]">
    <section
      role="dialog"
      aria-modal="true"
      aria-labelledby={titleId}
      aria-describedby={ariaDescribedBy}
      className={PROFILE_MODAL_CARD_CLASS}
    >
      {title && (
        <header className="flex h-[3.6875rem] w-full items-start gap-[1.5rem] border-b border-[#EEF2F6] bg-white px-[1.25rem] pb-[1rem] pt-[1.25rem]">
          <div className="min-w-0 flex-1">
            <h2
              id={titleId}
              className="truncate text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926]"
            >
              {title}
            </h2>
          </div>
          {onClose && (
            <button
              type="button"
              aria-label={closeLabel}
              onClick={onClose}
              className="flex h-[1.25rem] w-[1.25rem] shrink-0 items-center justify-center"
            >
              <img
                src="/assets/profile/modal-close.svg"
                alt=""
                aria-hidden="true"
                className="h-[1.25rem] w-[1.25rem]"
              />
            </button>
          )}
        </header>
      )}

      {children}
    </section>
  </div>
);

export const ProfileModalPasswordField: React.FC<ProfileModalPasswordFieldProps> = ({
  id,
  label,
  error,
  className = '',
  ...inputProps
}) => (
  <div className="flex w-full flex-col gap-[0.375rem]">
    <label
      htmlFor={id}
      className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#364152]"
    >
      {label}
    </label>
    <input
      id={id}
      type="password"
      className={`${PROFILE_MODAL_INPUT_CLASS} ${error ? 'border-[#F04438] focus:border-[#F04438] focus:ring-[#F04438]/15' : ''} ${className}`}
      {...inputProps}
    />
    {error && (
      <p className="text-[0.75rem] font-normal leading-[0.9375rem] tracking-[-0.02em] text-[#F04438]">
        {error}
      </p>
    )}
  </div>
);

export const ProfileModalActionFooter: React.FC<{ children: React.ReactNode }> = ({ children }) => (
  <footer className="flex h-[5.1875rem] w-full items-center gap-[0.75rem] bg-white px-[1rem] pb-[1rem] pt-[0.75rem]">
    {children}
  </footer>
);

export const ProfileStatusModal: React.FC<ProfileStatusModalProps> = ({
  title,
  description,
  iconTone = 'success',
  actionLabel,
  actionTone = 'primary',
  onAction,
}) => {
  const titleId = `profile-status-${title.replace(/\s+/g, '-')}`;
  const descriptionId = `${titleId}-description`;
  const actionClassName =
    actionTone === 'danger'
      ? PROFILE_MODAL_DANGER_BUTTON_CLASS
      : actionTone === 'secondary'
        ? PROFILE_MODAL_SECONDARY_BUTTON_CLASS
        : PROFILE_MODAL_PRIMARY_BUTTON_CLASS;

  return (
    <ProfileModalFrame titleId={titleId} ariaDescribedBy={descriptionId}>
      <div className="flex w-full flex-col items-center gap-[0.75rem] bg-white px-[1.25rem] pb-[1.25rem] pt-[2rem] text-center">
        {iconTone === 'warning' ? (
          <img
            src="/assets/profile/warning-triangle.svg"
            alt=""
            aria-hidden="true"
            className="h-[2.5rem] w-[2.5rem] shrink-0"
          />
        ) : (
          <div
            aria-hidden="true"
            className={`flex h-[2.5rem] w-[2.5rem] shrink-0 items-center justify-center rounded-full ${
              iconTone === 'neutral' ? 'bg-[#F8FAFC] text-[#697586]' : 'bg-[#EAF2FF] text-[#2B7FFF]'
            }`}
          >
            <svg className="h-[1.5rem] w-[1.5rem]" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2.5}>
              <path strokeLinecap="round" strokeLinejoin="round" d="M4.5 12.75l5.25 5.25 9.75-12" />
            </svg>
          </div>
        )}

        <div className="flex w-full flex-col gap-[0.5rem]">
          <h2
            id={titleId}
            className="text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926]"
          >
            {title}
          </h2>
          <p
            id={descriptionId}
            className="whitespace-pre-line break-keep text-center text-[0.9375rem] font-normal leading-[1.40625rem] tracking-[-0.02em] text-[#697586]"
          >
            {description}
          </p>
        </div>
      </div>

      {actionLabel && onAction && (
        <ProfileModalActionFooter>
          <button type="button" onClick={onAction} className={actionClassName}>
            {actionLabel}
          </button>
        </ProfileModalActionFooter>
      )}
    </ProfileModalFrame>
  );
};
