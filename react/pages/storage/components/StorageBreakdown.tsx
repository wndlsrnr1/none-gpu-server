
import React from 'react';
import { StorageItem } from '../types';
import { StorageIcons } from './StorageIcons';
import { RollingNumber } from '../../../components/Components';

interface StorageBreakdownProps {
  items: StorageItem[];
  isLoading?: boolean;
}

import { useNavigate } from 'react-router';

// ...

export const StorageBreakdown: React.FC<StorageBreakdownProps> = ({ items, isLoading }) => {
  const navigate = useNavigate();

  return (
    <div className="bg-white rounded-[32px] shadow-ios border border-gray-100/50 overflow-hidden">
      <div className="p-6 border-b border-gray-50 flex justify-between items-center">
         <h3 className="text-[17px] font-bold text-gray-900 tracking-tight">상세 사용량</h3>
      </div>
      <div className="divide-y divide-gray-50">
        {items.map((item) => {
          // Parse sizeGB (e.g. 12.2) -> Int 12, Dec 2
          const intSize = Math.floor(item.sizeGB);
          const decSize = Math.round((item.sizeGB - intSize) * 10);

          return (
            <button
              key={item.id} 
              onClick={() => item.link && navigate(item.link)}
              disabled={!item.link}
              className={`w-full p-5 flex items-center justify-between transition-colors group text-left ${item.link ? 'hover:bg-gray-50 cursor-pointer active:scale-[0.99] transition-transform duration-200' : 'cursor-default'}`}
            >
              <div className="flex items-center gap-4">
                <div className={`w-10 h-10 rounded-2xl flex items-center justify-center ${
                  item.icon === 'mic' ? 'bg-brand-50 text-brand-500' : 'bg-orange-50 text-orange-500'
                }`}>
                  {item.icon === 'mic' ? <StorageIcons.Mic /> : <StorageIcons.Document />}
                </div>
                <div>
                  <div className="text-[15px] font-bold text-gray-900 tracking-tight group-hover:text-brand-600 transition-colors">
                    {item.label}
                  </div>
                  <div className="text-[12px] font-medium text-gray-400">{item.desc}</div>
                </div>
              </div>
              
              <div className="text-right">
                <span className="text-[15px] font-bold text-gray-900 flex items-baseline justify-end gap-0.5">
                  {/* 4. Rolling Number: File Sizes */}
                  <RollingNumber value={intSize} isLoading={isLoading} />
                  <span>.</span>
                  <RollingNumber value={decSize} isLoading={isLoading} />
                  <span className="ml-1">GB</span>
                </span>
                <div className="text-[10px] font-bold text-gray-300 uppercase tracking-widest mt-1">저장됨</div>
              </div>
            </button>
          );
        })}
      </div>
      
      <div className="p-5 bg-gray-50/30 text-center">
        <p className="text-[11px] font-medium text-gray-400">
          모든 데이터는 안전하게 보호되고 있습니다.
        </p>
      </div>
    </div>
  );
};
