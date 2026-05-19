import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { authService } from '../../../../services/authService';
import {
  PROFILE_MODAL_DANGER_BUTTON_CLASS,
  PROFILE_MODAL_DISABLED_BUTTON_CLASS,
  PROFILE_MODAL_SECONDARY_BUTTON_CLASS,
  ProfileModalActionFooter,
  ProfileModalFrame,
  ProfileModalPasswordField,
  ProfileStatusModal,
} from './ProfileModalFrame';

interface DeleteAccountModalProps {
  onClose: () => void;
}

interface DeleteAccountFormValues {
  currentPassword: string;
}

export const DeleteAccountModal: React.FC<DeleteAccountModalProps> = ({ onClose }) => {
  const { register, handleSubmit, formState: { errors, isSubmitting }, setError, getValues, watch } = useForm<DeleteAccountFormValues>({
    mode: 'onSubmit',
    defaultValues: {
      currentPassword: ''
    }
  });

  const [showFinalConfirm, setShowFinalConfirm] = useState(false);
  const [isSuccess, setIsSuccess] = useState(false);
  const [isDeleting, setIsDeleting] = useState(false);
  const currentPassword = watch('currentPassword');
  const isPasswordSubmitDisabled = isSubmitting || currentPassword.trim().length === 0;

  const onValid = (): void => {
    setShowFinalConfirm(true);
  };

  const handleFinalDelete = async (): Promise<void> => {
    if (isDeleting) {
      return;
    }

    setIsDeleting(true);
    try {
      const password = getValues('currentPassword');
      await authService.deleteAccount({ currentPassword: password });
      
      // Show success state
      setIsSuccess(true);
      setShowFinalConfirm(false);

      // Logout after 2 seconds
      setTimeout(() => {
        authService.logout();
      }, 2000);
    } catch (error: unknown) {
      setShowFinalConfirm(false);

      let message = error instanceof Error ? error.message : '탈퇴 처리에 실패했습니다. 비밀번호를 확인해주세요.';
      if (
        typeof error === 'object' &&
        error !== null &&
        'response' in error &&
        typeof (error as { response?: { status?: number } }).response?.status === 'number' &&
        ((error as { response?: { status?: number } }).response?.status ?? 0) >= 400 &&
        ((error as { response?: { status?: number } }).response?.status ?? 0) < 500
      ) {
        message = '잘못 입력하셨습니다.';
      }

      setError('root', { type: 'manual', message });
    } finally {
      setIsDeleting(false);
    }
  };

  if (isSuccess) {
    return (
      <ProfileStatusModal
        title="탈퇴 완료"
        description={'회원 탈퇴가 완료되었습니다.\n이용해 주셔서 감사합니다.'}
        iconTone="neutral"
      />
    );
  }

  if (showFinalConfirm) {
    return (
      <ProfileModalFrame
        titleId="profile-delete-final-title"
        ariaDescribedBy="profile-delete-final-description"
      >
        <div className="flex w-full flex-col items-center gap-[0.75rem] bg-white px-[1.25rem] pb-[1.25rem] pt-[1.5rem] text-center">
          <img
            src="/assets/profile/warning-triangle.svg"
            alt=""
            aria-hidden="true"
            className="h-[2.5rem] w-[2.5rem] shrink-0"
          />
          <div className="flex w-full flex-col gap-[0.5rem]">
            <h2
              id="profile-delete-final-title"
              className="text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926]"
            >
              정말 탈퇴하시겠습니까?
            </h2>
            <p
              id="profile-delete-final-description"
              className="whitespace-pre-line break-keep text-center text-[0.9375rem] font-normal leading-[1.40625rem] tracking-[-0.02em] text-[#697586]"
            >
              {'탈퇴 시 모든 데이터는 복구할 수 없습니다.\n정말로 탈퇴하시겠습니까?'}
            </p>
          </div>
        </div>

        <ProfileModalActionFooter>
          <button
            type="button"
            onClick={() => setShowFinalConfirm(false)}
            disabled={isDeleting}
            className={PROFILE_MODAL_SECONDARY_BUTTON_CLASS}
          >
            취소
          </button>
          <button
            type="button"
            onClick={handleFinalDelete}
            disabled={isDeleting}
            className={isDeleting ? PROFILE_MODAL_DISABLED_BUTTON_CLASS : PROFILE_MODAL_DANGER_BUTTON_CLASS}
          >
            {isDeleting ? '처리 중...' : '탈퇴 확인'}
          </button>
        </ProfileModalActionFooter>
      </ProfileModalFrame>
    );
  }

  return (
    <ProfileModalFrame
      title="회원 탈퇴"
      titleId="profile-delete-account-title"
      ariaDescribedBy="profile-delete-account-description"
      onClose={onClose}
      closeLabel="회원 탈퇴 모달 닫기"
    >
      <form onSubmit={handleSubmit(onValid)}>
        <div className="flex w-full flex-col gap-[1.5rem] bg-white p-[1.25rem]">
          <p
            id="profile-delete-account-description"
            className="whitespace-pre-line break-keep text-[0.9375rem] font-normal leading-[1.40625rem] tracking-[-0.02em] text-[#697586]"
          >
            {'계정을 삭제하면 모든 데이터가 영구적으로 삭제됩니다.\n본인 확인을 위해 비밀번호를 입력해주세요.'}
          </p>

          {errors.root && (
            <div className="rounded-[0.5rem] bg-[#FEF3F2] p-[0.75rem] text-[0.8125rem] font-medium leading-[1.0625rem] tracking-[-0.02em] text-[#F04438]">
              {errors.root.message}
            </div>
          )}

          <ProfileModalPasswordField
            id="profile-delete-password"
            label="비밀번호"
            autoComplete="current-password"
            error={errors.currentPassword?.message as string | undefined}
            {...register('currentPassword', { required: '비밀번호를 입력해주세요.' })}
          />
        </div>

        <ProfileModalActionFooter>
          <button type="button" onClick={onClose} className={PROFILE_MODAL_SECONDARY_BUTTON_CLASS}>
            취소
          </button>
          <button
            type="submit"
            disabled={isPasswordSubmitDisabled}
            className={isPasswordSubmitDisabled ? PROFILE_MODAL_DISABLED_BUTTON_CLASS : PROFILE_MODAL_DANGER_BUTTON_CLASS}
          >
            입력 완료
          </button>
        </ProfileModalActionFooter>
      </form>
    </ProfileModalFrame>
  );
};
