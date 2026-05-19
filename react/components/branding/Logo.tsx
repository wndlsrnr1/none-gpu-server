
import React from 'react';
import { createPortal } from 'react-dom';

interface BrandLogoProps {
  size?: number; // width
  className?: string;
}

/**
 * Reusable SVG Logo Component
 */
export const BrandLogo: React.FC<BrandLogoProps> = ({ size = 40, className = '' }) => {
  // Aspect ratio 268:323 ~ 1.205
  const height = size * (323 / 268);
  
  return (
    <svg 
      width={size} 
      height={height} 
      viewBox="0 0 268 323" 
      fill="none" 
      xmlns="http://www.w3.org/2000/svg"
      className={className}
    >
      {/* Pointer (Triangle) */}
      <path d="M135 231 L155 231 L145 271 Z" fill="#1E2846"/>

      {/* Outer Ring */}
      <circle 
        cx="145" 
        cy="151" 
        r="73.5"
        fill="none" 
        stroke="#1E2846" 
        strokeWidth="13" 
        strokeLinecap="round"
      />

      {/* Inner Ring */}
      <circle 
        cx="145" 
        cy="151" 
        r="33.5"
        fill="none" 
        stroke="#FF9900" 
        strokeWidth="13" 
        strokeLinecap="round"
      />
    </svg>
    
  );
};

/**
 * LogoIcon: Full screen loading overlay using Portal
 */
export const LogoIcon: React.FC<{ size?: number; active?: boolean }> = ({ size = 180, active = false }) => {
  if (typeof document === 'undefined') return null;

  return createPortal(
    <div 
      className={`fixed inset-0 z-[9999] flex items-center justify-center pointer-events-none transition-all duration-1000 ease-in-out ${
        active ? 'opacity-100 visible backdrop-blur-[2px] bg-white/30' : 'opacity-0 invisible'
      }`}
    >
      <BrandLogo size={size} className="animate-float drop-shadow-2xl" />
    </div>,
    document.body
  );
};

export const AnimatedLogo: React.FC<{ active?: boolean; showText?: boolean; className?: string }> = ({ active = false, showText = true, className = "" }) => {
  return (
    <div className={`flex flex-col items-center justify-center ${className}`}>
      {/* LogoIcon handles its own global positioning via Portal for loading state */}
      <LogoIcon active={active} />
      
      {/* Note: This component previously rendered text. 
          For flexibility, consumers should now compose BrandLogo and text directly if they want inline layout.
          However, to maintain backward compatibility during transition (if any), we keep text here but consumers like LoginPage will override.
      */}
    </div>
  );
};
