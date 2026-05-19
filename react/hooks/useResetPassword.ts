import { useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { authService } from '../services/authService';
import { ResetPasswordConfirmRequest } from '../types';

export function useResetPassword() {
  const [message, setMessage] = useState<{ text: string; type: 'error' | 'success' } | null>(null);

  const confirmMutation = useMutation({
    mutationFn: (data: ResetPasswordConfirmRequest) => authService.verifyResetPassword(data),
    onSuccess: () => {
      setMessage({ text: '비밀번호가 성공적으로 변경되었습니다. 로그인해 주세요.', type: 'success' });
    },
    onError: (error: any) => {
      const errorMsg = error?.response?.data?.message || '비밀번호 변경에 실패했습니다. 링크가 만료되었을 수 있습니다.';
      setMessage({ text: errorMsg, type: 'error' });
    }
  });

  const handleConfirmSubmit = (token: string, newPassword: string) => {
    setMessage(null);
    confirmMutation.mutate({
      token,
      newPassword
    });
  };

  return {
    message,
    setMessage,
    isLoading: confirmMutation.isPending,
    isSuccess: confirmMutation.isSuccess,
    handleConfirmSubmit
  };
}
