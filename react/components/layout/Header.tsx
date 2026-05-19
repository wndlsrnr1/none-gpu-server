import React from 'react';
import { AppPageHeader } from './AppPageLayout';

interface HeaderProps {
  title: string;
  onBack?: () => void;
  showBackButton?: boolean;
  rightActions?: React.ReactNode;
  showProfile?: boolean;
}

export const Header: React.FC<HeaderProps> = ({
  title,
  onBack,
  showBackButton,
  rightActions,
  showProfile = false,
}) => (
  <AppPageHeader
    variant="navigation"
    title={title}
    onBack={onBack}
    showBackButton={showBackButton}
    rightActions={rightActions}
    showProfile={showProfile}
  />
);
