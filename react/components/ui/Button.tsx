
import React from 'react';

type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'outline' | 'danger';

interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
}

export const Button: React.FC<ButtonProps> = ({ 
  className = '', 
  variant = 'primary', 
  ...props 
}) => {
  const baseStyle = "px-6 py-3.5 rounded-full font-semibold transition-all duration-500 transform active:scale-95 disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2 tracking-tight hover-3d";
  
  const variants = {
    primary: "bg-brand-500 text-white shadow-lg shadow-brand-500/30",
    secondary: "bg-white text-gray-900 border border-gray-200 shadow-sm hover:bg-gray-50",
    ghost: "text-gray-500 hover:text-brand-500 hover:bg-brand-50/50",
    outline: "bg-transparent border-2 border-brand-500 text-brand-500 hover:bg-brand-50",
    danger: "bg-red-50 text-red-500 hover:bg-red-100 border border-red-100"
  };

  return <button className={`${baseStyle} ${variants[variant]} ${className}`} {...props} />;
};

