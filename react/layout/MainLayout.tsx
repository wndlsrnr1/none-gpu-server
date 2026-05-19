import React from 'react';
import { Outlet, Navigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthProvider';
import { BottomNavigation } from '../components/Components';
import { ProcessingStatus } from '../components/ProcessingStatus';
import { Modal } from '../components/Components';

interface MainLayoutProps {
  processingStep?: number;
}

export const MainLayout: React.FC<MainLayoutProps> = ({ processingStep = 0 }) => {
  const { isLogin, isLoading } = useAuth();

  if (isLoading) {
    return (
      <div className="flex items-center justify-center min-h-screen">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-brand-500"></div>
      </div>
    );
  }

  if (!isLogin) {
    return <Navigate to="/login" replace />;
  }

  return (
    <>
       <Modal isOpen={processingStep > 0} title="AI Analysis">
        <ProcessingStatus currentStep={processingStep} />
      </Modal>

      <div className="min-h-screen bg-gray-50">
        <Outlet />
      </div>

      <BottomNavigation />
    </>
  );
};
