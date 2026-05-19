import React from 'react';
import { Header } from './Header';
import { AppPageContent } from './AppPageLayout';

interface DocumentViewLayoutProps {
  title: string;
  onBack?: () => void;
  rightActions?: React.ReactNode;
  showZoom?: boolean;
  zoomControls?: React.ReactNode;
  footer?: React.ReactNode;
  children: React.ReactNode;
  className?: string;
}

export const DocumentViewLayout: React.FC<DocumentViewLayoutProps> = ({
  title,
  onBack,
  rightActions,
  showZoom = false,
  zoomControls,
  footer,
  children,
  className = '',
}) => {
  return (
    <div className={`min-h-screen bg-[#F2F2F7] flex flex-col h-screen overflow-hidden ${className}`}>
      <Header 
        title={title} 
        onBack={onBack} 
        rightActions={rightActions} 
      />
      
      <main className="flex-1 overflow-auto py-10 px-[var(--app-page-padding)] scroll-smooth relative">
        <AppPageContent className="flex justify-center items-start w-full min-h-full px-0">
          {children}
        </AppPageContent>
      </main>

      {showZoom && zoomControls && (
        <div className={`fixed left-1/2 -translate-x-1/2 z-50 animate-enter-delay-1 ${footer ? 'bottom-32' : 'bottom-8'}`}>
          {zoomControls}
        </div>
      )}

      {footer && (
        <div className="w-full p-6 bg-white/90 backdrop-blur-xl border-t border-gray-200/50 flex justify-center z-20 shrink-0">
          {footer}
        </div>
      )}
    </div>
  );
};
