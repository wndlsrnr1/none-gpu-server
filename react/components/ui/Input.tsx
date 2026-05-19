
import React from 'react';

interface InputProps extends React.InputHTMLAttributes<HTMLInputElement> {
  label?: string;
}

export const Input: React.FC<InputProps> = ({ label, className = '', ...props }) => (
  <div className="space-y-2">
    {label && <label className="block text-[11px] font-bold text-gray-400 uppercase tracking-widest ml-1">{label}</label>}
    <input 
      className={`w-full bg-gray-50/50 border border-gray-200 rounded-2xl px-5 py-4 text-gray-900 focus:outline-none focus:ring-2 focus:ring-brand-500/30 focus:bg-white transition-all text-[15px] ${className}`}
      {...props}
    />
  </div>
);

interface TextAreaProps extends React.TextareaHTMLAttributes<HTMLTextAreaElement> {
  label?: string;
}

export const TextArea: React.FC<TextAreaProps> = ({ label, className = '', ...props }) => (
  <div className="space-y-2">
    {label && <label className="block text-[11px] font-bold text-gray-400 uppercase tracking-widest ml-1">{label}</label>}
    <textarea 
      className={`w-full bg-gray-50/50 border border-gray-200 rounded-2xl px-5 py-4 text-gray-900 focus:outline-none focus:ring-2 focus:ring-brand-500/30 focus:bg-white transition-all text-[15px] resize-none ${className}`}
      rows={4}
      {...props}
    />
  </div>
);
