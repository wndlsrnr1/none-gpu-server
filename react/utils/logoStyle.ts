import { LogoPosition } from '../types';

/**
 * Standardized helper to determine logo position classes
 * Returns Tailwind CSS classes for the given position
 */
export const getLogoStyle = (position: LogoPosition = 'top-left'): string => {
  switch (position) {
    case 'top-left':
      return 'top-10 left-10';
    case 'top-center':
      return 'top-10 left-1/2 -translate-x-1/2';
    case 'top-right':
      return 'top-10 right-10';
    case 'bottom-left':
      return 'bottom-10 left-10';
    case 'bottom-center':
      return 'bottom-10 left-1/2 -translate-x-1/2';
    case 'bottom-right':
      return 'bottom-10 right-10';
    default:
      return 'top-10 left-10';
  }
};
