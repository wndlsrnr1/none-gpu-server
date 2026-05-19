import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { authService } from '../../../../services/authService';
import {
  PROFILE_MODAL_DISABLED_BUTTON_CLASS,
  PROFILE_MODAL_PRIMARY_BUTTON_CLASS,
  ProfileModalActionFooter,
  ProfileModalFrame,
  ProfileModalPasswordField,
  ProfileStatusModal,
} from './ProfileModalFrame';

interface PasswordChangeModalProps {
  onClose: () => void;
}

interface PasswordChangeFormValues {
  currentPassword: string;
  newPassword: string;
  confirmPassword: string;
}

export const PasswordChangeModal: React.FC<PasswordChangeModalProps> = ({ onClose }) => {
  const { register, handleSubmit, formState: { errors, isSubmitting }, watch, setError } = useForm<PasswordChangeFormValues>({
    mode: 'onSubmit',
    defaultValues: {
      currentPassword: '',
      newPassword: '',
      confirmPassword: ''
    }
  });

  const [isSuccess, setIsSuccess] = useState(false);
  const currentPassword = watch('currentPassword');
  const newPassword = watch('newPassword');
  const confirmPassword = watch('confirmPassword');
  const isSubmitDisabled = isSubmitting || !currentPassword || !newPassword || !confirmPassword;

  const onSubmit = async (data: PasswordChangeFormValues): Promise<void> => {
    if (data.newPassword !== data.confirmPassword) {
      setError('confirmPassword', { type: 'manual', message: '새 비밀번호가 일치하지 않습니다.' });
      return;
    }

    try {
      await authService.changePassword({ 
        currentPassword: data.currentPassword, 
        newPassword: data.newPassword 
      });
      setIsSuccess(true);
      
      // Auto close after 2 seconds
      setTimeout(() => {
        onClose();
      }, 2000);
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '비밀번호 변경에 실패했습니다.';
      setError('root', { type: 'manual', message });
    }
  };

  if (isSuccess) {
    return (
      <ProfileStatusModal
        title="변경 완료"
        description="비밀번호가 성공적으로 변경되었습니다."
      />
    );
  }

  return (
    <ProfileModalFrame
      title="비밀번호 변경"
      titleId="profile-password-change-title"
      onClose={onClose}
      closeLabel="비밀번호 변경 모달 닫기"
    >
      <form onSubmit={handleSubmit(onSubmit)}>
        <div className="flex w-full flex-col gap-[1.5rem] bg-white p-[1.25rem]">
          {errors.root && (
            <div className="rounded-[0.5rem] bg-[#FEF3F2] p-[0.75rem] text-[0.8125rem] font-medium leading-[1.0625rem] tracking-[-0.02em] text-[#F04438]">
              {errors.root.message}
            </div>
          )}

          <ProfileModalPasswordField
            id="profile-current-password"
            label="현재 비밀번호"
            autoComplete="current-password"
            error={errors.currentPassword?.message as string | undefined}
            {...register('currentPassword', { required: '현재 비밀번호를 입력해주세요.' })}
          />

          <ProfileModalPasswordField
            id="profile-new-password"
            label="새 비밀번호"
            autoComplete="new-password"
            error={errors.newPassword?.message as string | undefined}
            {...register('newPassword', {
              required: '새 비밀번호를 입력해주세요.',
              minLength: { value: 6, message: '비밀번호는 6자 이상이어야 합니다.' }
            })}
          />

          <ProfileModalPasswordField
            id="profile-confirm-password"
            label="새 비밀번호"
            aria-label="새 비밀번호 확인"
            autoComplete="new-password"
            error={errors.confirmPassword?.message as string | undefined}
            {...register('confirmPassword', {
              required: '비밀번호 확인을 입력해주세요.',
              validate: value => value === newPassword || '새 비밀번호가 일치하지 않습니다.'
            })}
          />
        </div>

        <ProfileModalActionFooter>
          <button
            type="submit"
            disabled={isSubmitDisabled}
            className={isSubmitDisabled ? PROFILE_MODAL_DISABLED_BUTTON_CLASS : PROFILE_MODAL_PRIMARY_BUTTON_CLASS}
          >
            {isSubmitting ? '변경 중...' : '변경 완료'}
          </button>
        </ProfileModalActionFooter>
      </form>
    </ProfileModalFrame>
  );
};
