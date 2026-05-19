import React from 'react';

interface ZoomControlsProps {
  zoomLevel: number;
  onZoomIn: () => void;
  onZoomOut: () => void;
  onReset: () => void;
  min?: number;
  max?: number;
  className?: string;
}

export const ZoomControls: React.FC<ZoomControlsProps> = ({
  zoomLevel,
  onZoomIn,
  onZoomOut,
  onReset,
  min = 0.3,
  max = 1.5,
  className = '',
}) => {
  return (
    <div className={`fixed bottom-8 right-8 z-50 flex flex-row gap-2 ${className}`}>
      <button 
        onClick={onZoomIn}
        disabled={zoomLevel >= max}
        className="w-10 h-10 bg-white rounded-full shadow-lg flex items-center justify-center text-gray-600 hover:text-brand-500 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
        aria-label="Zoom In"
      >
        +
      </button>
      <button 
        onClick={onReset}
        className="w-10 h-10 bg-white rounded-full shadow-lg flex items-center justify-center text-[11px] font-bold text-gray-600 hover:text-brand-500 transition-colors"
        aria-label="Reset Zoom"
      >
        {Math.round(zoomLevel * 100)}%
      </button>
      <button 
        onClick={onZoomOut}
        disabled={zoomLevel <= min}
        className="w-10 h-10 bg-white rounded-full shadow-lg flex items-center justify-center text-gray-600 hover:text-brand-500 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
        aria-label="Zoom Out"
      >
        -
      </button>
    </div>
  );
};
