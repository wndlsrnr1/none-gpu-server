
import React from 'react';

interface ProgressBarProps {
  percentage: number;
  label?: string;
}

export const ProgressBar: React.FC<ProgressBarProps> = ({ percentage, label }) => (
  <div className="w-full">
    {label && <div className="flex justify-between items-end mb-2.5"><span className="text-[13px] font-semibold text-gray-500 tracking-tight">{label}</span></div>}
    <div className="h-1.5 w-full bg-gray-100 rounded-full overflow-hidden">
      <div className="h-full bg-brand-500 rounded-full transition-all duration-1000 ease-out shadow-[0_0_10px_rgba(0,122,255,0.5)]" style={{ width: `${percentage}%` }}></div>
    </div>
  </div>
);
