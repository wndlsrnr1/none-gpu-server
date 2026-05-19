import React, { useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { authService } from '../services/authService';

export function useFindPassword() {
  const [email, setEmail] = useState('');
  const [message, setMessage] = useState<{ text: string; type: 'error' | 'success' } | null>(null);

  // Password Reset Request Mutation
  const requestMutation = useMutation({
    mutationFn: (email: string) => authService.resetPasswordRequest(email),
    onSuccess: () => {
      setMessage({ 
        text: '비밀번호 재설정 링크가 이메일로 발송되었습니다.\n이메일을 확인해 주세요.', 
        type: 'success' 
      });
    },
    onError: (error: any) => {
      const errorMsg = error?.response?.data?.message || '이메일 전송에 실패했습니다.';
      setMessage({ text: errorMsg, type: 'error' });
    }
  });

  const handleRequestSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!email) return;
    setMessage(null);
    requestMutation.mutate(email);
  };

  const handleRetry = () => {
    setEmail('');
    setMessage(null);
    requestMutation.reset();
  };

  return {
    email,
    setEmail,
    message,
    setMessage,
    isLoading: requestMutation.isPending,
    isSuccess: requestMutation.isSuccess,
    handleRequestSubmit,
    handleRetry
  };
}