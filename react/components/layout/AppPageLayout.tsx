import React from 'react';
import { useNavigate } from 'react-router';

type AppPageHeaderVariant = 'navigation' | 'logo';
type AppPageHeaderTone = 'light' | 'dark';
type AppPageHeaderTitleAlign = 'start' | 'center';
type AppPageElement = 'div' | 'main' | 'section' | 'article' | 'footer';

const cx = (...classes: Array<string | false | null | undefined>): string =>
  classes.filter(Boolean).join(' ');

export interface AppPageShellProps {
  background?: string;
  className?: string;
  children: React.ReactNode;
}

export const AppPageShell: React.FC<AppPageShellProps> = ({
  background = 'bg-[#F8FAFC]',
  className,
  children,
}) => (
  <div className={cx('min-h-screen w-full', background, className)}>
    {children}
  </div>
);

export interface AppPageContentProps {
  as?: AppPageElement;
  className?: string;
  'data-testid'?: string;
  children: React.ReactNode;
}

export const AppPageContent: React.FC<AppPageContentProps> = ({
  as: Component = 'div',
  className,
  'data-testid': testId,
  children,
}) => (
  <Component
    data-testid={testId}
    className={cx(
      'mx-auto w-full max-w-[var(--app-content-max)] px-[var(--app-page-padding)]',
      className,
    )}
  >
    {children}
  </Component>
);

export interface AppBottomActionBarProps {
  className?: string;
  contentClassName?: string;
  children: React.ReactNode;
}

export const AppBottomActionBar: React.FC<AppBottomActionBarProps> = ({
  className,
  contentClassName,
  children,
}) => (
  <footer className={cx('sticky bottom-0 z-20 w-full bg-white', className)}>
    <AppPageContent className={cx('py-[0.5rem] pb-[0.75rem]', contentClassName)}>
      {children}
    </AppPageContent>
  </footer>
);

export interface AppPageHeaderProps {
  variant?: AppPageHeaderVariant;
  tone?: AppPageHeaderTone;
  titleAlign?: AppPageHeaderTitleAlign;
  showBorder?: boolean;
  title?: string;
  onBack?: () => void;
  showBackButton?: boolean;
  rightActions?: React.ReactNode;
  showProfile?: boolean;
  logo?: React.ReactNode;
  className?: string;
  contentClassName?: string;
}

export const AppPageHeader: React.FC<AppPageHeaderProps> = ({
  variant = 'navigation',
  tone = 'light',
  titleAlign = 'start',
  showBorder,
  title,
  onBack,
  showBackButton = true,
  rightActions,
  showProfile = false,
  logo,
  className,
  contentClassName,
}) => {
  const navigate = useNavigate();
  const isLogoHeader = variant === 'logo';
  const isDark = tone === 'dark';
  const shouldShowBorder = showBorder ?? (!isLogoHeader && !isDark);

  const handleBack = (): void => {
    if (onBack) {
      onBack();
      return;
    }

    window.history.back();
  };

  return (
    <header
      className={cx(
        'w-full shrink-0',
        isLogoHeader
          ? 'bg-transparent'
          : cx(shouldShowBorder && 'border-b border-[#EEF2F6]', isDark ? 'bg-transparent' : 'bg-white'),
        className,
      )}
    >
      <AppPageContent
        className={cx(
          'relative flex h-[3.5rem] items-center',
          isLogoHeader && 'pt-[0.4375rem]',
          contentClassName,
        )}
      >
        {isLogoHeader ? (
          logo ?? (
            <img
              src="/assets/auth/meeting-flow-logo.svg"
              alt="Meeting Flow"
              className="h-6 w-[8.375rem] object-contain object-left brightness-0 invert"
            />
          )
        ) : (
          <>
            {showBackButton && (
              <button
                type="button"
                onClick={handleBack}
                aria-label="뒤로가기"
                className={cx(
                  '-ml-[0.25rem] flex h-[2rem] w-[2rem] shrink-0 items-center justify-center transition active:scale-95',
                  isDark ? 'text-white' : 'text-[#121926]',
                )}
              >
                <svg
                  className="h-[1.5rem] w-[1.5rem]"
                  fill="none"
                  viewBox="0 0 24 24"
                  aria-hidden="true"
                >
                  <path
                    d="M15 18L9 12L15 6"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  />
                </svg>
              </button>
            )}

            {title && (
              <h1
                className={cx(
                  'min-w-0 text-[1.0625rem] font-semibold leading-[1.375rem] tracking-[-0.02em]',
                  isDark ? 'text-white' : 'text-[#121926]',
                  titleAlign === 'center'
                    ? 'pointer-events-none absolute left-1/2 top-1/2 w-[12.5rem] -translate-x-1/2 -translate-y-1/2 text-center'
                    : showBackButton ? 'ml-[0.5rem]' : 'ml-0',
                )}
              >
                {title}
              </h1>
            )}

            <div className="ml-auto flex items-center gap-[1rem]">
              {rightActions}
              {showProfile && (
                <button
                  type="button"
                  onClick={() => navigate('/profile')}
                  aria-label="프로필"
                  className="flex h-[2rem] w-[2rem] items-center justify-center text-[#121926] transition active:scale-95"
                >
                  <svg className="h-[1.5rem] w-[1.5rem]" fill="none" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M20 21V19C20 17.9391 19.5786 16.9217 18.8284 16.1716C18.0783 15.4214 17.0609 15 16 15H8C6.93913 15 5.92172 15.4214 5.17157 16.1716C4.42143 16.9217 4 17.9391 4 19V21" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" />
                    <path d="M12 11C14.2091 11 16 9.20914 16 7C16 4.79086 14.2091 3 12 3C9.79086 3 8 4.79086 8 7C8 9.20914 9.79086 11 12 11Z" stroke="currentColor" strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" />
                  </svg>
                </button>
              )}
            </div>
          </>
        )}
      </AppPageContent>
    </header>
  );
};
