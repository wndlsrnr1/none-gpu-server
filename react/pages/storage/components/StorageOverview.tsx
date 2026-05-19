
import React from 'react';
import { useNavigate } from 'react-router';
import { StorageIcons } from './StorageIcons';
import { RollingNumber, Button } from '../../../components/Components';

interface StorageOverviewProps {
  totalTB: number;
  usedGB: string; // Format: "0.00" (Now GB)
  percentage: number;
  isActive: boolean;
  planName: string;
  planPeriod?: string;
  isLoading?: boolean;
}

export const StorageOverview: React.FC<StorageOverviewProps> = ({ totalTB, usedGB, percentage, isActive, planName, planPeriod, isLoading }) => {
  const navigate = useNavigate();
  
  // Parse Used GB (String "0.00" -> Int 0, Dec 00)
  const [usedIntStr, usedDecStr] = usedGB.split('.');
  
  // Default to 0 if split fails or undefined
  const usedInt = parseInt(usedIntStr || '0', 10);
  // Ensure we have at least 2 decimal digits if needed
  const usedDec = parseInt(usedDecStr?.substring(0, 2) || '0', 10);

  // Parse Percentage (Number -> Int, Dec)
  const percentInt = Math.floor(percentage);
  const percentDec = Math.round((percentage - percentInt) * 10);

  return (
    <div className="bg-white rounded-[32px] p-8 shadow-ios-lg border border-white/50 relative overflow-hidden group">
      {/* Background Decor (Matching CreditPage) */}
      <div className="absolute top-0 right-0 w-64 h-64 bg-gradient-to-br from-brand-100/50 to-transparent rounded-full blur-3xl -mr-16 -mt-16 pointer-events-none"></div>
      
      <div className="relative z-10 flex flex-col">
        <div className="mb-10">
          <h2 className="text-[15px] font-bold text-gray-500 uppercase tracking-wide mb-2">Cloud Storage</h2>
          <div className="flex items-baseline gap-1">
             <div className="flex items-baseline text-[42px] font-extrabold text-gray-900 tracking-tighter">
                {/* 1. Rolling Number: Used GB Integer */}
                <RollingNumber value={usedInt} isLoading={isLoading} />
                <span>.</span>
                {/* 2. Rolling Number: Used GB Decimal */}
                <RollingNumber value={usedDec} isLoading={isLoading} minDigits={2} />
             </div>
             <span className="text-[20px] font-bold text-gray-400 ml-1">GB 사용 중</span>
          </div>
        </div>

        {/* Circular Progress (Minimal Design) */}
        <div className="flex justify-center mb-10 relative">
          <div className="relative w-40 h-40">
            <svg className="w-full h-full rotate-[-90deg]" viewBox="0 0 100 100">
              <circle cx="50" cy="50" r="45" stroke="#F3F4F6" strokeWidth="8" fill="transparent" />
              <circle 
                cx="50" cy="50" r="45" 
                stroke="#007AFF" strokeWidth="8" 
                fill="transparent" 
                strokeDasharray="282.7" 
                strokeDashoffset={isLoading ? 282.7 : 282.7 - (282.7 * percentage) / 100}
                strokeLinecap="round"
                className="transition-all duration-[1500ms] ease-out"
              />
            </svg>
            <div className="absolute inset-0 flex flex-col items-center justify-center">
              <span className="text-2xl font-black text-gray-900 flex items-baseline">
                {/* 3. Rolling Number: Percentage */}
                <RollingNumber value={percentInt} isLoading={isLoading} />
                <span className="text-lg">.</span>
                <RollingNumber value={percentDec} isLoading={isLoading} />
                <span className="ml-0.5 text-lg">%</span>
              </span>
            </div>
          </div>
        </div>

        <div className="grid grid-cols-2 gap-4 pt-6 border-t border-gray-100">
           <div>
             <span className="text-[10px] font-bold text-gray-400 uppercase tracking-widest block mb-1">상태</span>
             <div className={`flex items-center gap-1.5 text-[14px] font-bold ${isActive ? 'text-green-500' : 'text-gray-400'}`}>
               <StorageIcons.Check className={isActive ? '' : 'grayscale'} />
               <span>{isActive ? '활성화' : '비활성화'}</span>
             </div>
           </div>
           <div>
             <span className="text-[10px] font-bold text-gray-400 uppercase tracking-widest block mb-1">요금제</span>
             <span className="text-[14px] font-bold text-gray-900 block">{planName}</span>
             {isActive && planPeriod && (
                <span className="text-[11px] font-semibold text-green-500 mt-0.5 block">{planPeriod} 갱신됨</span>
             )}
           </div>
        </div>

        {!isActive && (
          <div className="mt-6 pt-6 border-t border-gray-100">
             <Button 
               onClick={() => navigate('/credit/purchase')}
               className="w-full h-12 rounded-2xl text-[14px] font-bold shadow-lg shadow-brand-500/20"
             >
               저장공간 업그레이드
             </Button>
          </div>
        )}
      </div>
    </div>
  );
};
