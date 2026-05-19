import React, { useMemo } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { AppPageHeader, AppPageShell } from '../../components/Components';
import { useCreateCalendar } from '../../hooks/useCalendars';
import {
  buildCalendarScheduleRequest,
  CalendarScheduleForm,
  CalendarScheduleFormValues,
} from './components/CalendarScheduleForm';

const DEFAULT_CREATE_TIME = '16:00';

const toDateInputValue = (date: Date): string => {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');

  return `${year}-${month}-${day}`;
};

const isDateInputValue = (value: string | null): value is string => {
  return Boolean(value && /^\d{4}-\d{2}-\d{2}$/.test(value));
};

export const CalendarCreatePage: React.FC = () => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const createMutation = useCreateCalendar();

  const initialValues = useMemo<CalendarScheduleFormValues>(() => {
    const dateQuery = searchParams.get('date');

    return {
      title: '',
      assignee: '',
      date: isDateInputValue(dateQuery) ? dateQuery : toDateInputValue(new Date()),
      time: DEFAULT_CREATE_TIME,
      content: '',
    };
  }, [searchParams]);

  const handleBack = (): void => {
    if (window.history.length > 1) {
      navigate(-1);
      return;
    }

    navigate('/calendar');
  };

  const handleSubmit = (values: CalendarScheduleFormValues): void => {
    createMutation.mutate(buildCalendarScheduleRequest(values), {
      onSuccess: (): void => {
        navigate('/calendar');
      },
    });
  };

  return (
    <AppPageShell background="bg-white" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader title="일정 생성" />
      <CalendarScheduleForm
        mode="create"
        initialValues={initialValues}
        isSubmitting={createMutation.isPending}
        onSubmit={handleSubmit}
        onCancel={handleBack}
      />
    </AppPageShell>
  );
};
