import axiosInstance from '../axiosInstance';
import {
  AuthResponse,
  FindIdRequest,
  FindIdResponse,
  LoginRequest,
  ResetPasswordConfirmRequest,
  SignupRequest,
} from '../../types';
import { normalizeResponse, handleAuthError } from '../utils';

export const authApi = {
  /**
   * Login with email and password
   */
  login: async (credentials: LoginRequest): Promise<AuthResponse> => {
    try {
      const { data } = await axiosInstance.post<any>('/auth/login', credentials);
      const body = normalizeResponse<AuthResponse>(data);
      
      if (!body?.accessToken) {
        throw new Error('응답 데이터가 유효하지 않습니다.');
      }

      return body;
    } catch (error: any) {
      return handleAuthError(error);
    }
  },

  /**
   * Logout session
   */
  logout: async (): Promise<void> => {
    await axiosInstance.post('/auth/logout');
  },

  /**
   * Find masked login email by email and phone number
   */
  findId: async (data: FindIdRequest): Promise<FindIdResponse> => {
    const { data: responseData } = await axiosInstance.post<unknown>('/auth/find-id', data);
    return normalizeResponse<FindIdResponse>(responseData);
  },

  /**
   * Request Password Reset Link
   */
  resetPasswordRequest: async (email: string): Promise<void> => {
    await axiosInstance.post('/auth/password/reset/request', { email });
  },

  /**
   * Verify Reset Password and change (Token based)
   */
  verifyResetPassword: async (data: ResetPasswordConfirmRequest): Promise<void> => {
    await axiosInstance.post('/auth/password/reset/confirm', data);
  },

  /**
   * Send Signup Verification Code
   */
  sendSignupVerification: async (email: string): Promise<void> => {
    await axiosInstance.post('/registration/email-verification/request', { email });
  },

  /**
   * Verify Signup Code
   * Returns true on success (204 No Content), throws on error
   */
  verifySignupCode: async (email: string, code: string): Promise<boolean> => {
    await axiosInstance.post('/registration/email-verification/verify', { email, code });
    return true;
  },

  /**
   * Complete Signup
   */
  signup: async (data: SignupRequest): Promise<AuthResponse> => {
    const { data: result } = await axiosInstance.post<AuthResponse>('/registration/signup', data);
    return result;
  }
};
