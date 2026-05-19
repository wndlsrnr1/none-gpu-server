import React from 'react';
import { AppPageContent, AppPageHeader, AppPageShell } from '../../components/Components';
import { useProfileLogic } from './hooks/useProfileLogic';
import { PasswordChangeModal } from './components/modals/PasswordChangeModal';
import { DeleteAccountModal } from './components/modals/DeleteAccountModal';
import { PROFILE_POLICY_TYPES } from '../policies/policyCatalog';
import { PolicyInlineLink } from '../policies/components/PolicyInlineLink';
import type { PolicyType } from '../policies/types';
import { ProfileStatusModal } from './components/modals/ProfileModalFrame';

const PROFILE_POLICY_DISPLAY_LABELS: Record<PolicyType, string> = {
  terms: '이용약관',
  privacy: '개인정보처리방침',
  age: '만 14세 이상 안내',
  marketing: '마케팅정보수신',
};

export const ProfileInfoPage: React.FC = () => {
  const {
    isAuthLoading,
    formData,
    phoneError,
    isPhoneValid,
    isUpdating,
    modals,
    errorMessage,
    toggleModal,
    handleSave,
    updateFormData,
  } = useProfileLogic();

  const isSaveDisabled = isUpdating || (formData.phone.trim().length > 0 && !isPhoneValid);

  if (isAuthLoading) {
    return (
      <AppPageShell background="bg-white" className="flex min-h-screen items-center justify-center font-sans text-[#121926]">
        <p className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#697586]">
          로딩 중...
        </p>
      </AppPageShell>
    );
  }

  return (
    <AppPageShell background="bg-white" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader title="내 정보 관리" />

      <AppPageContent
        as="main"
        className="flex min-h-[calc(100vh-3.5rem)] flex-1 flex-col pb-[6rem] pt-[1.5rem]"
      >
        <form
          className="flex w-full flex-col gap-[1.25rem]"
          onSubmit={(event: React.FormEvent<HTMLFormElement>): void => {
            event.preventDefault();
            void handleSave();
          }}
        >
          <label className="flex flex-col gap-[0.375rem]">
            <span className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#364152]">
              이름
            </span>
            <input
              type="text"
              value={formData.name}
              onChange={(event: React.ChangeEvent<HTMLInputElement>): void => updateFormData('name', event.target.value)}
              className="h-[2.75rem] w-full rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] text-[1rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none transition focus:border-[#2B7FFF] focus:ring-2 focus:ring-[#2B7FFF]/15"
            />
          </label>

          <label className="flex flex-col gap-[0.375rem]">
            <span className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#364152]">
              이메일
            </span>
            <input
              type="email"
              value={formData.email}
              readOnly
              className="h-[2.75rem] w-full cursor-not-allowed rounded-[0.5rem] border border-[#E3E8EF] bg-[#F8FAFC] px-[0.875rem] text-[1rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#CDD5DF] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none"
            />
          </label>

          <label className="flex flex-col gap-[0.375rem]">
            <span className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#364152]">
              전화번호
            </span>
            <input
              type="tel"
              value={formData.phone}
              onChange={(event: React.ChangeEvent<HTMLInputElement>): void => updateFormData('phone', event.target.value)}
              className={`h-[2.75rem] w-full rounded-[0.5rem] border bg-white px-[0.875rem] text-[1rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none transition focus:ring-2 ${
                phoneError
                  ? 'border-[#F04438] focus:border-[#F04438] focus:ring-[#F04438]/15'
                  : 'border-[#E3E8EF] focus:border-[#2B7FFF] focus:ring-[#2B7FFF]/15'
              }`}
            />
            {phoneError && (
              <span className="text-[0.75rem] font-normal leading-[0.9375rem] tracking-[-0.02em] text-[#F04438]">
                {phoneError}
              </span>
            )}
          </label>

          <button
            type="submit"
            disabled={isSaveDisabled}
            className="mt-[0.0625rem] flex h-[3.4375rem] w-full items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99] disabled:cursor-not-allowed disabled:opacity-50"
          >
            {isUpdating ? '저장 중...' : '저장'}
          </button>
        </form>

        <div className="mt-[1.25rem] flex w-full flex-col gap-[0.625rem]">
          <button
            type="button"
            onClick={() => toggleModal('password', true)}
            className="flex h-[2.75rem] w-full items-center justify-center rounded-[0.5rem] border border-[#9DC4FF] bg-white px-[1.125rem] text-center text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#2B7FFF] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
          >
            비밀번호 변경
          </button>

          <button
            type="button"
            onClick={() => toggleModal('deleteAccount', true)}
            className="flex h-[2.125rem] w-full items-center justify-center rounded-[0.5rem] px-[0.75rem] text-center text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#F04438] transition active:scale-[0.99]"
          >
            회원 탈퇴
          </button>
        </div>

        <section className="mt-auto flex w-full flex-col items-center gap-[0.6875rem] pb-[0.9375rem] pt-[2rem]">
          <h2 className="text-center text-[0.8125rem] font-semibold leading-[1.0625rem] tracking-[-0.02em] text-[#4B5565]">
            정책 문서
          </h2>
          <div className="flex w-full flex-wrap items-center justify-center gap-x-[0.6875rem] gap-y-[0.5rem] text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-[#697586]">
            {PROFILE_POLICY_TYPES.map(
              (policyType: PolicyType): React.ReactElement => (
                <PolicyInlineLink
                  key={policyType}
                  policyType={policyType}
                  className="border-b border-[#697586] transition-colors hover:text-[#4B5565]"
                >
                  {PROFILE_POLICY_DISPLAY_LABELS[policyType]}
                </PolicyInlineLink>
              ),
            )}
          </div>
        </section>
      </AppPageContent>

      {modals.password && (
        <PasswordChangeModal onClose={() => toggleModal('password', false)} />
      )}

      {modals.deleteAccount && (
        <DeleteAccountModal onClose={() => toggleModal('deleteAccount', false)} />
      )}

      {modals.success && (
        <ProfileStatusModal
          title="저장 완료"
          description="프로필이 성공적으로 저장되었습니다."
          actionLabel="확인"
          onAction={() => toggleModal('success', false)}
        />
      )}

      {modals.error && (
        <ProfileStatusModal
          title="오류 발생"
          description={errorMessage}
          iconTone="warning"
          actionLabel="닫기"
          actionTone="secondary"
          onAction={() => toggleModal('error', false)}
        />
      )}
    </AppPageShell>
  );
};
