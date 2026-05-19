
import React from 'react';

interface CardProps {
  children: React.ReactNode;
  className?: string;
  onClick?: () => void;
  animate?: boolean;
}

export const Card: React.FC<CardProps> = ({ children, className = '', onClick, animate = true }) => (
  <div 
    onClick={onClick}
    className={`bg-white rounded-[24px] border border-gray-100/50 shadow-ios ${animate ? 'hover-3d' : ''} ${onClick ? 'cursor-pointer' : ''} p-6 ${className}`}
  >
    {children}
  </div>
);
