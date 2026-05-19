import React from 'react';

// ------------------------------------------------------------------
// 3D Toggle Switch Component
// ------------------------------------------------------------------
export const Toggle3D: React.FC<{ checked: boolean; onChange: () => void }> = ({ checked, onChange }) => (
  <div 
    onClick={onChange}
    className={`
      w-12 h-7 rounded-full p-1 cursor-pointer transition-all duration-300 shadow-inner
      ${checked ? 'bg-brand-500 shadow-[inset_0_2px_4px_rgba(0,0,0,0.1)]' : 'bg-gray-200'}
    `}
  >
    <div className={`
      w-5 h-5 bg-white rounded-full shadow-md transform transition-transform duration-300 ease-spring
      ${checked ? 'translate-x-5' : 'translate-x-0'}
    `}></div>
  </div>
);

// ------------------------------------------------------------------
// 3D Card Container
// ------------------------------------------------------------------
export const Card3D: React.FC<{ children: React.ReactNode; className?: string }> = ({ children, className = '' }) => (
  <div className={`glass rounded-[32px] p-8 shadow-ios-lg transition-all duration-500 hover:shadow-2xl ${className}`}>
    {children}
  </div>
);