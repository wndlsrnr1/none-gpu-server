import React, { useEffect, useMemo } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { AppPageContent, AppPageHeader, AppPageShell } from '../../components/Components';
import { useCalendar, useDeleteCalendar, useUpdateCalendar } from '../../hooks/useCalendars';
import {
  buildCalendarScheduleRequest,
  CalendarScheduleForm,
  CalendarScheduleFormValues,
} from './components/CalendarScheduleForm';

const DEFAULT_EDIT_TIME = '16:00';

const toDateInputValue = (date: Date): string => {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');

  return `${year}-${month}-${day}`;
};

const toTimeInputValue = (date: Date): string => {
  return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`;
};

export const CalendarEditPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { calendar, isLoading, error } = useCalendar(id ?? '');
  const updateMutation = useUpdateCalendar();
  const deleteMutation = useDeleteCalendar();

  useEffect((): void => {
    if (!error) return;

    alert('일정 정보를 불러오는데 실패했습니다.');
    navigate('/calendar');
  }, [error, navigate]);

  const initialValues = useMemo<CalendarScheduleFormValues>(() => {
    const dueDate = calendar?.dueAt ? new Date(calendar.dueAt) : new Date();
    const hasValidDueDate = !Number.isNaN(dueDate.getTime());

    return {
      title: calendar?.name ?? '',
      assignee: calendar?.assignee ?? '',
      date: hasValidDueDate ? toDateInputValue(dueDate) : toDateInputValue(new Date()),
      time: hasValidDueDate ? toTimeInputValue(dueDate) : DEFAULT_EDIT_TIME,
      content: calendar?.originText ?? '',
    };
  }, [calendar]);

  const handleBack = (): void => {
    if (window.history.length > 1) {
      navigate(-1);
      return;
    }

    navigate('/calendar');
  };

  const handleSubmit = (values: CalendarScheduleFormValues): void => {
    if (!id) return;

    updateMutation.mutate({ id, data: buildCalendarScheduleRequest(values) }, {
      onSuccess: (): void => {
        navigate('/calendar');
      },
    });
  };

  const handleDelete = (): void => {
    if (!id || !confirm('일정을 삭제하시겠습니까?')) return;

    deleteMutation.mutate(id, {
      onSuccess: (): void => {
        navigate('/calendar');
      },
    });
  };

  if (isLoading || !calendar) {
    return (
      <AppPageShell background="bg-white" className="flex min-h-screen flex-col font-sans text-[#121926]">
        <AppPageHeader title="일정 수정" />
        <AppPageContent as="main" className="flex flex-1 flex-col items-center justify-center gap-[1rem]">
          <div className="h-[3rem] w-[3rem] animate-spin rounded-full border-[0.25rem] border-[#EAF2FF] border-t-[#2B7FFF]" />
          <p className="text-[0.9375rem] font-medium leading-[1.25rem] tracking-[-0.02em] text-[#697586]">
            일정 정보를 불러오는 중...
          </p>
        </AppPageContent>
      </AppPageShell>
    );
  }

  return (
    <AppPageShell background="bg-white" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader title="일정 수정" />
      <CalendarScheduleForm
        mode="edit"
        initialValues={initialValues}
        isSubmitting={updateMutation.isPending || deleteMutation.isPending}
        onSubmit={handleSubmit}
        onCancel={handleBack}
        onDelete={handleDelete}
      />
    </AppPageShell>
  );
};
