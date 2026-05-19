import React, { useState, useEffect } from 'react';
import { useAuth } from '../../../auth/AuthProvider';
import { authService } from '../../../services/authService';

const KR_PHONE_REGEX = /^(01[016789]|02|0[3-9][0-9])[-]?\d{3,4}[-]?\d{4}$/;
const KR_PHONE_ERROR_MESSAGE = '전화번호 형식이 아닙니다. 예: 010-1234-5678';

export interface ProfileFormData {
  name: string;
  email: string;
  phone: string;
  profileImage: string;
}

export const useProfileLogic = () => {
  const { user, isLoading: isAuthLoading, refetchProfile } = useAuth();
  
  const [formData, setFormData] = useState<ProfileFormData>({
    name: '',
    email: '',
    phone: '',
    profileImage: ''
  });

  const [isUpdating, setIsUpdating] = useState(false);
  const [isUploading, setIsUploading] = useState(false);
  
  // Modal States
  const [modals, setModals] = useState({
    password: false,
    deleteAccount: false,
    success: false,
    error: false,
  });
  
  const [errorMessage, setErrorMessage] = useState('');

  // Fetch latest profile data on mount
  useEffect(() => {
    refetchProfile();
  }, []);

  useEffect(() => {
    if (user) {
      setFormData({
        name: user.name || '',
        email: user.email || '',
        phone: user.phone || '',
        profileImage: user.profileImage || ''
      });
    }
  }, [user]);

  const toggleModal = (modalName: keyof typeof modals, value: boolean) => {
    setModals(prev => ({ ...prev, [modalName]: value }));
  };

  const handleSave = async () => {
    const phoneValue = formData.phone.trim();
    const isPhoneValid = phoneValue.length === 0 || KR_PHONE_REGEX.test(phoneValue);
    if (!isPhoneValid) {
      return;
    }

    setIsUpdating(true);
    try {
      await authService.updateProfile({ 
        name: formData.name, 
        phone: phoneValue
      });
      // Force refresh global auth state
      await refetchProfile();
      toggleModal('success', true);
    } catch (error: any) {
      setErrorMessage(error.message || '저장에 실패했습니다.');
      toggleModal('error', true);
    } finally {
      setIsUpdating(false);
    }
  };

  const handleImageChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    setIsUploading(true);
    try {
      const imageUrl = await authService.uploadProfileImage(file);
      // Update local state for immediate feedback
      setFormData(prev => ({ ...prev, profileImage: imageUrl }));
      
      // Update server and force refresh global auth state
      await authService.updateProfile({ profileImage: imageUrl });
      await refetchProfile();
    } catch (error: any) {
      setErrorMessage(error.message || '이미지 업로드에 실패했습니다.');
      toggleModal('error', true);
    } finally {
      setIsUploading(false);
    }
  };

  const updateFormData = (field: keyof ProfileFormData, value: string) => {
    setFormData(prev => ({ ...prev, [field]: value }));
  };

  const phoneValue = formData.phone.trim();
  const isPhoneValid = phoneValue.length === 0 || KR_PHONE_REGEX.test(phoneValue);
  const phoneError = phoneValue.length > 0 && !isPhoneValid ? KR_PHONE_ERROR_MESSAGE : '';

  return {
    isAuthLoading,
    formData,
    phoneError,
    isPhoneValid,
    isUpdating,
    isUploading,
    modals,
    errorMessage,
    setModals,
    toggleModal,
    handleSave,
    handleImageChange,
    updateFormData,
    handleLogout: authService.logout
  };
};
