import { useEffect, useState } from 'react';

const DESKTOP_DND_BREAKPOINT = 1280;

const getIsDesktopDndMode = (): boolean => {
  if (typeof window === 'undefined') {
    return true;
  }

  return window.innerWidth >= DESKTOP_DND_BREAKPOINT;
};

export const useResponsiveReorderMode = (): boolean => {
  const [isDesktopDndMode, setIsDesktopDndMode] = useState<boolean>(getIsDesktopDndMode);

  useEffect(() => {
    const handleResize = (): void => {
      setIsDesktopDndMode(getIsDesktopDndMode());
    };

    window.addEventListener('resize', handleResize);
    return () => {
      window.removeEventListener('resize', handleResize);
    };
  }, []);

  return isDesktopDndMode;
};
