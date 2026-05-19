
import React from 'react';

export const ThreeDOrb: React.FC<{ active?: boolean }> = ({ active = false }) => {
  return (
    <div className={`relative w-48 h-48 flex items-center justify-center transition-all duration-1000 ${active ? 'scale-110' : 'scale-100'}`}>
      <div className={`absolute inset-0 rounded-full blur-3xl transition-all duration-1000 ${active ? 'bg-brand-500/30 animate-pulse' : 'bg-brand-500/5'}`}></div>
      <div 
        className={`relative w-32 h-32 rounded-full bg-gradient-to-br from-brand-400 to-brand-600 shadow-2xl flex items-center justify-center transition-all duration-1000 ${active ? 'animate-logo-3d' : ''}`}
        style={{ transformStyle: 'preserve-3d' }}
      >
        <div className="absolute inset-0 bg-white/20 blur-md -translate-x-4 -translate-y-4 rounded-full"></div>
        <div className="text-white text-4xl z-10 drop-shadow-lg">
          {active ? '🎙️' : '⚪'}
        </div>
      </div>
    </div>
  );
};
