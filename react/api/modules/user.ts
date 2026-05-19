import axiosInstance from '../axiosInstance';
import { User, UserProfileResponse, ChangePasswordRequest, DeleteAccountRequest } from '../../types';
import { normalizeResponse } from '../utils';

interface UserProfileBody extends User {
  username?: string;
  phoneNumber?: string;
}

export const userApi = {
  /**
   * Get current user profile
   */
  getProfile: async (): Promise<User> => {
    const { data } = await axiosInstance.get<UserProfileResponse>('/users/me/profile');
    const body = normalizeResponse<UserProfileBody>(data);
    
    // Map backend response to User interface
    return {
      ...body,
      id: String(body.id), // Ensure id is string
      name: body.username || body.name,
      phone: body.phoneNumber || body.phone,
    };
  },

  /**
   * Update profile info
   */
  updateProfile: async (data: Partial<User>): Promise<User> => {
    const backendData: any = {};
    if (data.name) backendData.username = data.name;
    if (data.phone) backendData.phoneNumber = data.phone;
    if (data.profileImage) backendData.profileImage = data.profileImage;

    const { data: responseData } = await axiosInstance.patch<any>('/users/me', backendData);
    const body = normalizeResponse<any>(responseData);

    return body || userApi.getProfile();
  },

  /**
   * Change password
   */
  changePassword: async (data: ChangePasswordRequest): Promise<void> => {
    const { data: responseData } = await axiosInstance.post('/users/password/change', data);
    normalizeResponse(responseData);
  },

  /**
   * Delete account
   */
  deleteAccount: async (data: DeleteAccountRequest): Promise<void> => {
    const { data: responseData } = await axiosInstance.post('/users/account/delete', data);
    normalizeResponse(responseData);
  },

  /**
   * Upload profile image
   */
  uploadProfileImage: async (file: File): Promise<string> => {
    const formData = new FormData();
    formData.append('image', file);
    const { data } = await axiosInstance.post<{ url: string }>('/user/profile/image', formData);
    // Note: If this API also uses the envelope, use normalizeResponse. 
    // Assuming from previous code it returns { url: string } directly or wrapped.
    // If it's unwrapped, normalizeResponse will still work as long as there's no errorCode.
    return normalizeResponse<{ url: string }>(data).url;
  }
};
