
import { authApi } from '../api/modules/auth';
import { userApi } from '../api/modules/user';
import { LoginRequest, LoginOptions, AuthResponse, User, ResetPasswordConfirmRequest, ChangePasswordRequest, DeleteAccountRequest, FindIdResponse } from '../types';
import { clearAuthData, hasAuthenticatedSession, saveAuthTokens } from '../auth/tokenStorage';

export const authService = {
  /**
   * Log in user and store tokens
   */
  login: async (credentials: LoginRequest, options: LoginOptions): Promise<User> => {
    const response: AuthResponse = await authApi.login(credentials);
    const storageMode = options.rememberMe ? 'local' : 'session';
    saveAuthTokens(
      {
        accessToken: response.accessToken,
        refreshToken: response.refreshToken,
      },
      storageMode,
    );

    // Return a minimal user object to satisfy the interface and allow navigation
    const user: User = {
      id: 'pending',
      email: credentials.email,
      name: credentials.email.split('@')[0],
    };
    
    return user;
  },

  /**
   * Log out user and clear session
   */
  logout: async (): Promise<void> => {
    try {
      await authApi.logout();
    } catch (error) {
      console.error('Logout API failed, clearing local session anyway', error);
    } finally {
      clearAuthData('all');
      window.location.href = '/login';
    }
  },

  /**
   * Refresh current user profile
   */
  getProfile: async (): Promise<User> => {
    return await userApi.getProfile();
  },

  /**
   * Update current user profile
   */
  updateProfile: async (data: Partial<User>): Promise<User> => {
    return await userApi.updateProfile(data);
  },

  /**
   * Change user password
   */
  changePassword: async (data: ChangePasswordRequest): Promise<void> => {
    return await userApi.changePassword(data);
  },

  /**
   * Delete account
   */
  deleteAccount: async (data: DeleteAccountRequest): Promise<void> => {
    return await userApi.deleteAccount(data);
  },

  /**
   * Upload profile image
   */
  uploadProfileImage: async (file: File): Promise<string> => {
    return await userApi.uploadProfileImage(file);
  },

  /**
   * Request password reset link
   */
  resetPasswordRequest: async (email: string): Promise<void> => {
    return await authApi.resetPasswordRequest(email);
  },

  /**
   * Verify reset token and set new password
   */
  verifyResetPassword: async (data: ResetPasswordConfirmRequest): Promise<void> => {
    return await authApi.verifyResetPassword(data);
  },

  /**
   * Find masked user email/id
   */
  findId: async (email: string, phoneNumber: string): Promise<FindIdResponse> => {
    return await authApi.findId({ email, phoneNumber });
  },

  /**
   * 
   * Check if user is authenticated (has token)
   */
  isAuthenticated: (): boolean => {
    return hasAuthenticatedSession();
  }
};
