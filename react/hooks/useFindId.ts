import React, { useReducer } from 'react';
import { useMutation } from '@tanstack/react-query';
import { authService } from '../services/authService';
import { FindIdResponse } from '../types';

interface FindIdFormState {
  email: string;
  phoneNumber: string;
  foundId: string | null;
  errorMessage: string;
}

type FindIdFormAction =
  | { type: 'SET_EMAIL'; email: string }
  | { type: 'SET_PHONE_NUMBER'; phoneNumber: string }
  | { type: 'FIND_SUCCESS'; maskedEmail: string }
  | { type: 'FIND_ERROR'; message: string }
  | { type: 'RESET' };

interface UseFindIdResult {
  email: string;
  setEmail: (email: string) => void;
  phoneNumber: string;
  setPhoneNumber: (phoneNumber: string) => void;
  foundId: string | null;
  errorMessage: string;
  handleSubmit: (e: React.FormEvent<HTMLFormElement>) => void;
  handleReset: () => void;
  isLoading: boolean;
}

const initialState: FindIdFormState = {
  email: '',
  phoneNumber: '',
  foundId: null,
  errorMessage: '',
};

function findIdReducer(state: FindIdFormState, action: FindIdFormAction): FindIdFormState {
  switch (action.type) {
    case 'SET_EMAIL':
      return { ...state, email: action.email, errorMessage: '' };
    case 'SET_PHONE_NUMBER':
      return { ...state, phoneNumber: action.phoneNumber, errorMessage: '' };
    case 'FIND_SUCCESS':
      return { ...state, foundId: action.maskedEmail, errorMessage: '' };
    case 'FIND_ERROR':
      return { ...state, foundId: null, errorMessage: action.message };
    case 'RESET':
      return initialState;
    default:
      return state;
  }
}

export function useFindId(): UseFindIdResult {
  const [state, dispatch] = useReducer(findIdReducer, initialState);

  const mutation = useMutation({
    mutationFn: (data: { email: string; phoneNumber: string }) => authService.findId(data.email, data.phoneNumber),
    onSuccess: (response: FindIdResponse) => {
      dispatch({ type: 'FIND_SUCCESS', maskedEmail: response.maskedEmail });
    },
    onError: (error: unknown) => {
      dispatch({ type: 'FIND_ERROR', message: '입력하신 정보와 일치하는 계정을 찾을 수 없습니다.' });
      console.error(error);
    }
  });

  const handleSubmit = (e: React.FormEvent<HTMLFormElement>): void => {
    e.preventDefault();
    if (!state.email || !state.phoneNumber) return;
    mutation.mutate({ email: state.email, phoneNumber: state.phoneNumber });
  };

  const handleReset = (): void => {
    dispatch({ type: 'RESET' });
  };

  return {
    email: state.email,
    setEmail: (email: string): void => dispatch({ type: 'SET_EMAIL', email }),
    phoneNumber: state.phoneNumber,
    setPhoneNumber: (phoneNumber: string): void => dispatch({ type: 'SET_PHONE_NUMBER', phoneNumber }),
    foundId: state.foundId,
    errorMessage: state.errorMessage,
    handleSubmit,
    handleReset,
    isLoading: mutation.isPending
  };
}
