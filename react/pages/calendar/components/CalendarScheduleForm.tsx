import React, { useEffect, useState } from 'react';
import { AppBottomActionBar, AppPageContent } from '../../../components/Components';

export interface CalendarScheduleFormValues {
  title: string;
  assignee: string;
  date: string;
  time: string;
  content: string;
}

export interface CalendarScheduleRequestValues {
  name: string;
  dueAt: string;
  originText: string;
  assignee?: string;
}

interface CalendarScheduleFormProps {
  mode: 'create' | 'edit';
  initialValues: CalendarScheduleFormValues;
  isSubmitting: boolean;
  onSubmit: (values: CalendarScheduleFormValues) => void;
  onCancel: () => void;
  onDelete?: () => void;
}

const CALENDAR_ASSET_BASE_PATH = '/assets/calendar';

export const buildCalendarScheduleRequest = (values: CalendarScheduleFormValues): CalendarScheduleRequestValues => {
  const dueAt = values.time ? `${values.date}T${values.time}:00` : `${values.date}T00:00:00`;

  return {
    name: values.title,
    dueAt: new Date(dueAt).toISOString(),
    originText: values.content,
    assignee: values.assignee || undefined,
  };
};

const formatDisplayDate = (dateValue: string): string => {
  if (!dateValue) return '';

  return dateValue.replaceAll('-', '.');
};

const formatDisplayTime = (timeValue: string): string => {
  if (!timeValue) return '';

  const [hourText, minuteText] = timeValue.split(':');
  const hour = Number(hourText);
  const minute = Number(minuteText);

  if (Number.isNaN(hour) || Number.isNaN(minute)) return timeValue;

  const period = hour >= 12 ? '오후' : '오전';
  const displayHour = hour % 12 === 0 ? 12 : hour % 12;

  return `${period} ${displayHour}:${String(minute).padStart(2, '0')}`;
};

export const CalendarScheduleForm: React.FC<CalendarScheduleFormProps> = ({
  mode,
  initialValues,
  isSubmitting,
  onSubmit,
  onCancel,
  onDelete,
}) => {
  const [values, setValues] = useState<CalendarScheduleFormValues>(initialValues);

  useEffect((): void => {
    setValues(initialValues);
  }, [initialValues]);

  const handleFieldChange = (field: keyof CalendarScheduleFormValues, value: string): void => {
    setValues((currentValues: CalendarScheduleFormValues): CalendarScheduleFormValues => ({
      ...currentValues,
      [field]: value,
    }));
  };

  const handleSubmit = (event: React.FormEvent<HTMLFormElement>): void => {
    event.preventDefault();

    if (!values.title.trim() || !values.date) {
      alert('제목과 날짜는 필수입니다.');
      return;
    }

    onSubmit({
      ...values,
      title: values.title.trim(),
      assignee: values.assignee.trim(),
      content: values.content.trim(),
    });
  };

  return (
    <form onSubmit={handleSubmit} className="flex min-h-[calc(100vh-3.5rem)] flex-col bg-white">
      <AppPageContent as="main" className="flex flex-1 flex-col gap-[1.25rem] py-[1.5rem] pb-[8.25rem]">
        <div className="flex flex-col gap-[0.375rem]">
          <label htmlFor="calendar-schedule-title" className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#364152]">
            일정 주제
          </label>
          <input
            id="calendar-schedule-title"
            value={values.title}
            onChange={(event: React.ChangeEvent<HTMLInputElement>): void => handleFieldChange('title', event.target.value)}
            placeholder="일정 주제 입력"
            className="h-[2.75rem] w-full rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF]"
          />
        </div>

        <div className="flex flex-col gap-[0.375rem]">
          <label htmlFor="calendar-schedule-assignee" className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#364152]">
            담당자
          </label>
          <input
            id="calendar-schedule-assignee"
            value={values.assignee}
            onChange={(event: React.ChangeEvent<HTMLInputElement>): void => handleFieldChange('assignee', event.target.value)}
            placeholder="담당자 이름 입력"
            className="h-[2.75rem] w-full rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF]"
          />
        </div>

        <div className="grid grid-cols-2 gap-[0.5rem]">
          <div className="flex min-w-0 flex-col gap-[0.375rem]">
            <label htmlFor="calendar-schedule-date" className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#364152]">
              날짜
            </label>
            <div className="relative flex h-[2.75rem] items-center rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] focus-within:border-[#2B7FFF]">
              <span className="min-w-0 flex-1 truncate text-[1rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
                {formatDisplayDate(values.date)}
              </span>
              <img src={`${CALENDAR_ASSET_BASE_PATH}/drop-down.svg`} alt="" aria-hidden="true" className="h-[1rem] w-[1rem] shrink-0" />
              <input
                id="calendar-schedule-date"
                type="date"
                value={values.date}
                onChange={(event: React.ChangeEvent<HTMLInputElement>): void => handleFieldChange('date', event.target.value)}
                className="absolute inset-0 h-full w-full cursor-pointer opacity-0"
                aria-label="날짜"
              />
            </div>
          </div>

          <div className="flex min-w-0 flex-col gap-[0.375rem]">
            <label htmlFor="calendar-schedule-time" className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#364152]">
              시간
            </label>
            <div className="relative flex h-[2.75rem] items-center rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] focus-within:border-[#2B7FFF]">
              <span className="min-w-0 flex-1 truncate text-[1rem] font-normal leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
                {formatDisplayTime(values.time)}
              </span>
              <img src={`${CALENDAR_ASSET_BASE_PATH}/drop-down.svg`} alt="" aria-hidden="true" className="h-[1rem] w-[1rem] shrink-0" />
              <input
                id="calendar-schedule-time"
                type="time"
                value={values.time}
                onChange={(event: React.ChangeEvent<HTMLInputElement>): void => handleFieldChange('time', event.target.value)}
                className="absolute inset-0 h-full w-full cursor-pointer opacity-0"
                aria-label="시간"
              />
            </div>
          </div>
        </div>

        <div className="flex flex-col gap-[0.375rem]">
          <label htmlFor="calendar-schedule-content" className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#364152]">
            일정 내용
          </label>
          <textarea
            id="calendar-schedule-content"
            value={values.content}
            onChange={(event: React.ChangeEvent<HTMLTextAreaElement>): void => handleFieldChange('content', event.target.value)}
            placeholder="일정 설명 입력"
            className="h-[9.625rem] w-full resize-none rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[0.9375rem] font-normal leading-[1.5] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF]"
          />
        </div>

        {mode === 'edit' && onDelete && (
          <button
            type="button"
            onClick={onDelete}
            disabled={isSubmitting}
            className="self-start text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#F97066] disabled:opacity-50"
          >
            일정 삭제
          </button>
        )}
      </AppPageContent>

      <AppBottomActionBar className="fixed inset-x-0 bottom-0 z-30 border-t border-[#EEF2F6] shadow-none" contentClassName="flex h-[4.6875rem] gap-[0.75rem] px-[1rem] pb-[0.75rem] pt-[0.5rem]">
        <button
          type="button"
          onClick={onCancel}
          disabled={isSubmitting}
          className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[1rem] py-[0.625rem] text-center text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99] disabled:opacity-50"
        >
          취소
        </button>
        <button
          type="submit"
          disabled={isSubmitting}
          className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] py-[1rem] text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99] disabled:opacity-50"
        >
          {isSubmitting ? '저장 중...' : '저장'}
        </button>
      </AppBottomActionBar>
    </form>
  );
};
