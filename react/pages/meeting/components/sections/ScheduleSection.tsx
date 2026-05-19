
import React from 'react';
import { Schedule } from '../../../../types';

interface ScheduleSectionProps {
  schedules: Schedule[];
  isEditing?: boolean;
  onChange?: (newSchedules: Schedule[]) => void;
}

const Icons = {
  CalendarBlue: () => (
    <svg className="w-5 h-5 text-brand-500" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M6.75 3v2.25M17.25 3v2.25M3 18.75V7.5a2.25 2.25 0 012.25-2.25h13.5A2.25 2.25 0 0121 7.5v11.25m-18 0A2.25 2.25 0 005.25 21h13.5A2.25 2.25 0 0021 18.75m-18 0v-7.5A2.25 2.25 0 015.25 9h13.5A2.25 2.25 0 0121 11.25v7.5m-9-6h.008v.008H12v-.008zM12 15h.008v.008H12V15zm0 2.25h.008v.008H12v-.008zM9.75 15h.008v.008H9.75V15zm0 2.25h.008v.008H9.75v-.008zM7.5 15h.008v.008H9.75V15zm0 2.25h.008v.008H7.5v-.008zM14.25 15h.008v.008H14.25V15zm0 2.25h.008v.008H14.25v-.008zM16.5 15h.008v.008H16.5V15zm0 2.25h.008v.008H16.5v-.008z" />
    </svg>
  ),
  Trash: () => (
    <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M14.74 9l-.346 9m-4.788 0L9.26 9m9.968-3.21c.342.052.682.107 1.022.166m-1.022-.165L18.16 19.673a2.25 2.25 0 01-2.244 2.077H8.084a2.25 2.25 0 01-2.244-2.077L4.772 5.79m14.456 0a48.108 48.108 0 00-3.478-.397m-12 .562c.34-.059.68-.114 1.022-.165m0 0a48.11 48.11 0 013.478-.397m7.5 0v-.916c0-1.18-.91-2.164-2.09-2.201a51.964 51.964 0 00-3.32 0c-1.18.037-2.09 1.022-2.09 2.201v.916m7.5 0a48.667 48.667 0 00-7.5 0" />
    </svg>
  ),
  Plus: () => (
    <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={2.5}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M12 4.5v15m7.5-7.5h-15" />
    </svg>
  )
};

/**
 * ScheduleSection Domain Component
 * Handles rendering and editing of the "Future Schedule" meeting section.
 */
export const ScheduleSection: React.FC<ScheduleSectionProps> = ({ 
  schedules, 
  isEditing = false, 
  onChange 
}) => {

  const handleAdd = () => {
    if (!onChange) return;
    const newItem: Schedule = {
      id: Date.now(),
      name: '',
      assignee: null,
      dueAt: null,
      speaker: 'Unknown'
    };
    onChange([...schedules, newItem]);
  };

  const handleUpdate = (id: number | string, field: keyof Schedule, value: any) => {
    if (!onChange) return;
    onChange(schedules.map(s => s.id === id ? { ...s, [field]: value } : s));
  };

  const handleRemove = (id: number | string) => {
    if (!onChange) return;
    onChange(schedules.filter(s => s.id !== id));
  };

  // ISO 8601 datetime 또는 날짜-only 문자열을 파싱하여 components 반환
  const parseDateTime = (dateString: string | null | undefined): {
    year: string;
    month: string;
    day: string;
    hour: string;
    minute: string;
    valid: boolean;
  } => {
    if (!dateString) {
      return { year: '', month: '', day: '', hour: '', minute: '', valid: false };
    }
    
    try {
      // Case 1: ISO 8601 datetime with milliseconds (2026-02-10T02:31:27.768201)
      let match = dateString.match(/^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):(\d{2})/);
      if (match) {
        const [, year, month, day, hour, minute] = match;
        return { year, month, day, hour, minute, valid: true };
      }
      
      // Case 2: ISO 8601 datetime without seconds (2026-02-10T02:31)
      match = dateString.match(/^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})$/);
      if (match) {
        const [, year, month, day, hour, minute] = match;
        return { year, month, day, hour, minute, valid: true };
      }
      
      // Case 3: Date only (2026-01-20) - treat as 00:00
      match = dateString.match(/^(\d{4})-(\d{2})-(\d{2})$/);
      if (match) {
        const [, year, month, day] = match;
        return { year, month, day, hour: '00', minute: '00', valid: true };
      }
      
      return { year: '', month: '', day: '', hour: '', minute: '', valid: false };
    } catch {
      return { year: '', month: '', day: '', hour: '', minute: '', valid: false };
    }
  };

  // datetime-local input용: YYYY-MM-DDTHH:mm
  const formatDateTimeToInputValue = (dateString: string | null | undefined): string => {
    const parsed = parseDateTime(dateString);
    if (!parsed.valid) return '';
    return `${parsed.year}-${parsed.month}-${parsed.day}T${parsed.hour}:${parsed.minute}`;
  };

  // View 모드용: 2026년 2월 10일 02:31
  const formatDateTimeToDisplay = (dateString: string | null | undefined): string => {
    const parsed = parseDateTime(dateString);
    if (!parsed.valid) return dateString || '';
    return `${parsed.year}년 ${parseInt(parsed.month, 10)}월 ${parseInt(parsed.day, 10)}일 ${parsed.hour}:${parsed.minute}`;
  };

  // --- View Mode ---
  if (!isEditing) {
    if (!schedules || schedules.length === 0) {
      return <div className="text-gray-400 text-sm py-2 italic">등록된 향후 일정이 없습니다.</div>;
    }

    return (
      <div className="space-y-3">
        {schedules.map((item) => (
          <div 
            key={item.id} 
            className="flex items-start gap-4 p-4 rounded-xl bg-white border border-gray-200 shadow-sm transition-all"
          >
            <div className="shrink-0 mt-0.5 text-brand-500">
              <Icons.CalendarBlue />
            </div>
            <div className="flex-1 min-w-0">
              <p className="text-[15px] font-bold text-gray-900 leading-snug mb-2">
                {item.name}
              </p>
              
              {(item.assignee || item.dueAt) && (
                <div className="flex flex-wrap items-center gap-2">
                  {item.dueAt && (
                    <div className="flex items-center gap-1.5 bg-gray-50 rounded-lg px-2.5 py-1 border border-gray-100">
                      <span className="text-[10px] font-bold text-gray-400 uppercase">기한</span>
                      <span className="text-[12px] font-medium text-gray-700">{formatDateTimeToDisplay(item.dueAt)}</span>
                    </div>
                  )}
                  {item.assignee && (
                    <div className="flex items-center gap-1.5 bg-gray-50 rounded-lg px-2.5 py-1 border border-gray-100">
                      <span className="text-[10px] font-bold text-gray-400 uppercase">담당</span>
                      <span className="text-[12px] font-bold text-brand-600">{item.assignee}</span>
                    </div>
                  )}
                </div>
              )}
            </div>
          </div>
        ))}
      </div>
    );
  }

  // --- Edit Mode ---
  return (
    <div className="space-y-3">
      {schedules.map((item) => (
        <div 
          key={item.id} 
          className="flex flex-col gap-3 p-4 rounded-xl bg-white border border-gray-200 shadow-sm transition-all group hover:border-brand-300"
        >
          {/* Main Input Row */}
          <div className="flex items-start gap-3">
            <div className="shrink-0 mt-2.5 text-brand-500">
              <Icons.CalendarBlue />
            </div>
            <input 
              value={item.name}
              onChange={(e) => handleUpdate(item.id, 'name', e.target.value)}
              placeholder="일정 내용을 입력하세요"
              className="flex-1 bg-transparent border-b border-transparent hover:border-gray-200 focus:border-brand-500 text-[15px] font-bold text-gray-900 leading-relaxed focus:outline-none focus:ring-0 py-2 placeholder:text-gray-300 transition-colors"
            />
            <button 
              onClick={() => handleRemove(item.id)}
              className="mt-2 text-gray-300 hover:text-red-500 p-1 rounded hover:bg-red-50 transition-colors"
            >
              <Icons.Trash />
            </button>
          </div>

          {/* Details Row (Assignee & Date) */}
          <div className="pl-8 flex flex-wrap gap-3">
            <div className="flex items-center gap-2 bg-gray-50 rounded-lg px-2 py-1 border border-gray-100 focus-within:bg-white focus-within:border-brand-200 focus-within:ring-2 focus-within:ring-brand-500/10 transition-all">
              <span className="text-[11px] font-bold text-gray-400 uppercase">기한</span>
              <input 
                type="datetime-local"
                value={formatDateTimeToInputValue(item.dueAt)}
                onChange={(e) => handleUpdate(item.id, 'dueAt', e.target.value)}
                className="bg-transparent border-none p-0 text-[12px] font-medium text-gray-700 focus:ring-0 w-32 h-6"
              />
            </div>

            <div className="flex items-center gap-2 bg-gray-50 rounded-lg px-2 py-1 border border-gray-100 focus-within:bg-white focus-within:border-brand-200 focus-within:ring-2 focus-within:ring-brand-500/10 transition-all">
              <span className="text-[11px] font-bold text-gray-400 uppercase">담당</span>
              <input 
                value={item.assignee || ''}
                onChange={(e) => handleUpdate(item.id, 'assignee', e.target.value)}
                placeholder="담당자 입력"
                className="bg-transparent border-none p-0 text-[12px] font-medium text-gray-700 focus:ring-0 w-20 placeholder:text-gray-300"
              />
            </div>
          </div>
        </div>
      ))}

      <button 
        onClick={handleAdd}
        className="w-full py-3 rounded-xl border-2 border-dashed border-gray-200 text-gray-400 font-bold text-[13px] hover:border-brand-300 hover:text-brand-500 hover:bg-brand-50/50 transition-all flex items-center justify-center gap-2"
      >
        <Icons.Plus />
        일정 추가하기
      </button>
    </div>
  );
};
