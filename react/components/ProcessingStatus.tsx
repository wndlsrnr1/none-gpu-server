
import React from 'react';

interface ProcessingStatusProps {
  currentStep: number; // 1: Upload, 2: STT Start, 3: STT Wait, 4: Summary
}

export const ProcessingStatus: React.FC<ProcessingStatusProps> = ({ currentStep }) => {
  const steps = [
    { id: 1, label: '오디오 업로드' },
    { id: 2, label: 'STT 변환 시작' },
    { id: 3, label: 'STT 변환 대기' },
    { id: 4, label: '요약 진행' },
  ];

  return (
    <div className="w-full py-2">
       <div className="space-y-6 relative">
          {/* Vertical Line */}
          <div className="absolute left-4 top-2 bottom-6 w-0.5 bg-gray-100 -z-10"></div>
          
          {steps.map((step) => {
             const isCompleted = currentStep > step.id;
             const isActive = currentStep === step.id;
             const isPending = currentStep < step.id;

             return (
               <div key={step.id} className="flex items-center gap-4 relative">
                  <div className={`w-8 h-8 rounded-full flex items-center justify-center shrink-0 transition-all duration-500 z-10 border-[3px] ${
                     isCompleted ? 'bg-green-500 border-green-500 text-white' :
                     isActive ? 'bg-white border-brand-500 text-brand-500' :
                     'bg-white border-gray-200 text-gray-300'
                  }`}>
                     {isCompleted && (
                       <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={3}><path strokeLinecap="round" strokeLinejoin="round" d="M4.5 12.75l6 6 9-13.5" /></svg>
                     )}
                     {isActive && (
                       <div className="w-2.5 h-2.5 bg-brand-500 rounded-full animate-pulse"></div>
                     )}
                     {isPending && (
                       <div className="w-2 h-2 bg-gray-200 rounded-full"></div>
                     )}
                  </div>
                  <div className="flex-1">
                    <span className={`text-[15px] font-bold transition-colors duration-300 block ${
                       isActive || isCompleted ? 'text-gray-900' : 'text-gray-300'
                    }`}>
                      {step.label}
                    </span>
                    {isActive && (
                      <span className="text-[12px] font-medium text-brand-500 animate-pulse">
                        처리 중...
                      </span>
                    )}
                  </div>
               </div>
             );
          })}
       </div>
    </div>
  );
};
