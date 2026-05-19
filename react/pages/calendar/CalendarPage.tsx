import React, { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AppPageContent, AppPageHeader, AppPageShell } from '../../components/Components';
import { useCalendars } from '../../hooks/useCalendars';
import type { CalendarListItem } from '../../api/modules/calendars';

type CalendarViewMode = 'month' | 'week';

const CALENDAR_ASSET_BASE_PATH = '/assets/calendar';
const WEEK_DAYS = ['일', '월', '화', '수', '목', '금', '토'];

const toDateKey = (date: Date): string => {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');

  return `${year}-${month}-${day}`;
};

const formatFullDate = (date: Date): string => {
  return `${date.getFullYear()}.${String(date.getMonth() + 1).padStart(2, '0')}.${String(date.getDate()).padStart(2, '0')}`;
};

const getDayName = (date: Date): string => {
  return WEEK_DAYS[date.getDay()];
};

const parseDateKey = (dateKey: string): Date => {
  const [year, month, day] = dateKey.split('-').map(Number);

  return new Date(year, month - 1, day);
};

const formatScheduleTime = (dueAt: string | null): string => {
  if (!dueAt) return '하루 종일';

  return new Date(dueAt).toLocaleTimeString('ko-KR', {
    hour: 'numeric',
    minute: '2-digit',
    hour12: true,
  });
};

export const CalendarPage: React.FC = () => {
  const navigate = useNavigate();
  const [currentDate, setCurrentDate] = useState<Date>(new Date());
  const [selectedDate, setSelectedDate] = useState<Date>(new Date());
  const [selectedListDate, setSelectedListDate] = useState<Date | null>(null);
  const [viewMode, setViewMode] = useState<CalendarViewMode>('month');

  const year = currentDate.getFullYear();
  const month = currentDate.getMonth();

  const previousMonthDate = useMemo<Date>(() => new Date(year, month - 1, 1), [year, month]);
  const nextMonthDate = useMemo<Date>(() => new Date(year, month + 1, 1), [year, month]);

  const {
    calendars,
    count: monthlyEventCount,
    isLoading,
  } = useCalendars(year, month + 1);
  const {
    calendars: previousMonthCalendars,
    isLoading: isPreviousMonthLoading,
  } = useCalendars(previousMonthDate.getFullYear(), previousMonthDate.getMonth() + 1);
  const {
    calendars: nextMonthCalendars,
    isLoading: isNextMonthLoading,
  } = useCalendars(nextMonthDate.getFullYear(), nextMonthDate.getMonth() + 1);

  const [isMonthPickerOpen, setIsMonthPickerOpen] = useState(false);

  const monthWeeks = useMemo<Date[][]>(() => {
    const firstDate = new Date(year, month, 1);
    const gridStartDate = new Date(firstDate);
    gridStartDate.setDate(firstDate.getDate() - firstDate.getDay());

    return Array.from({ length: 6 }, (_week, weekIndex): Date[] =>
      Array.from({ length: 7 }, (_day, dayIndex): Date => {
        const date = new Date(gridStartDate);
        date.setDate(gridStartDate.getDate() + weekIndex * 7 + dayIndex);

        return date;
      }),
    );
  }, [year, month]);

  const weekRange = useMemo<{ start: Date; end: Date }>(() => {
    const start = new Date(selectedDate);
    start.setDate(selectedDate.getDate() - selectedDate.getDay());
    start.setHours(0, 0, 0, 0);

    const end = new Date(start);
    end.setDate(start.getDate() + 6);
    end.setHours(23, 59, 59, 999);

    return { start, end };
  }, [selectedDate]);

  const weekDays = useMemo<Date[]>(() => {
    return Array.from({ length: 7 }, (_day, index): Date => {
      const date = new Date(weekRange.start);
      date.setDate(weekRange.start.getDate() + index);

      return date;
    });
  }, [weekRange]);

  const gridSchedules = useMemo<CalendarListItem[]>(() => {
    return [...previousMonthCalendars, ...calendars, ...nextMonthCalendars];
  }, [previousMonthCalendars, calendars, nextMonthCalendars]);

  const monthlySchedules = useMemo<CalendarListItem[]>(() => {
    const startOfMonth = new Date(year, month, 1);
    const endOfMonth = new Date(year, month + 1, 0, 23, 59, 59, 999);

    return calendars
      .filter((schedule: CalendarListItem): schedule is CalendarListItem & { dueAt: string } => Boolean(schedule.dueAt))
      .filter((schedule: CalendarListItem & { dueAt: string }): boolean => {
        const dueDate = new Date(schedule.dueAt);

        return dueDate >= startOfMonth && dueDate <= endOfMonth;
      })
      .sort((a: CalendarListItem & { dueAt: string }, b: CalendarListItem & { dueAt: string }): number => {
        return new Date(a.dueAt).getTime() - new Date(b.dueAt).getTime();
      });
  }, [calendars, year, month]);

  const weeklySchedules = useMemo<CalendarListItem[]>(() => {
    return gridSchedules
      .filter((schedule: CalendarListItem): schedule is CalendarListItem & { dueAt: string } => Boolean(schedule.dueAt))
      .filter((schedule: CalendarListItem & { dueAt: string }): boolean => {
        const dueDate = new Date(schedule.dueAt);

        return dueDate >= weekRange.start && dueDate <= weekRange.end;
      })
      .sort((a: CalendarListItem & { dueAt: string }, b: CalendarListItem & { dueAt: string }): number => {
        return new Date(a.dueAt).getTime() - new Date(b.dueAt).getTime();
      });
  }, [gridSchedules, weekRange]);

  const dailySchedules = useMemo<CalendarListItem[]>(() => {
    if (!selectedListDate) return [];

    const selectedDateKey = toDateKey(selectedListDate);

    return gridSchedules
      .filter((schedule: CalendarListItem): schedule is CalendarListItem & { dueAt: string } => Boolean(schedule.dueAt))
      .filter((schedule: CalendarListItem & { dueAt: string }): boolean => schedule.dueAt.startsWith(selectedDateKey))
      .sort((a: CalendarListItem & { dueAt: string }, b: CalendarListItem & { dueAt: string }): number => {
        return new Date(a.dueAt).getTime() - new Date(b.dueAt).getTime();
      });
  }, [gridSchedules, selectedListDate]);

  const currentSchedules = useMemo<CalendarListItem[]>(() => {
    if (selectedListDate) return dailySchedules;
    if (viewMode === 'week') return weeklySchedules;

    return monthlySchedules;
  }, [dailySchedules, monthlySchedules, selectedListDate, viewMode, weeklySchedules]);

  const groupedSchedules = useMemo<Map<string, CalendarListItem[]>>(() => {
    const groups = new Map<string, CalendarListItem[]>();

    currentSchedules.forEach((schedule: CalendarListItem): void => {
      if (!schedule.dueAt) return;

      const dateKey = schedule.dueAt.split('T')[0];
      const existingSchedules = groups.get(dateKey) ?? [];
      groups.set(dateKey, [...existingSchedules, schedule]);
    });

    return groups;
  }, [currentSchedules]);

  const sortedDateKeys = useMemo<string[]>(() => {
    return Array.from(groupedSchedules.keys()).sort();
  }, [groupedSchedules]);

  const calendarTitle = useMemo<string>(() => {
    if (viewMode === 'week') {
      return `${formatFullDate(weekRange.start)} ~ ${formatFullDate(weekRange.end)}`;
    }

    return `${year}년 ${month + 1}월`;
  }, [month, viewMode, weekRange, year]);

  const listTitle = useMemo<string>(() => {
    if (selectedListDate) {
      return `${selectedListDate.getFullYear()}년 ${selectedListDate.getMonth() + 1}월 ${selectedListDate.getDate()}일`;
    }

    if (viewMode === 'week') {
      return `${formatFullDate(weekRange.start)} ~ ${formatFullDate(weekRange.end)}`;
    }

    return `${year}년 ${month + 1}월`;
  }, [month, selectedListDate, viewMode, weekRange, year]);

  const visibleEventCount = selectedListDate || viewMode === 'week'
    ? currentSchedules.length
    : monthlyEventCount;

  const isCalendarLoading = isLoading || isPreviousMonthLoading || isNextMonthLoading;
  const visibleCalendarWeeks = viewMode === 'month' ? monthWeeks : [weekDays];

  const handleViewModeChange = (nextViewMode: CalendarViewMode): void => {
    setViewMode(nextViewMode);
    setSelectedListDate(null);

    if (nextViewMode === 'week') {
      setCurrentDate(new Date(selectedDate.getFullYear(), selectedDate.getMonth(), 1));
    }
  };

  const handlePreviousPeriod = (): void => {
    if (viewMode === 'week') {
      const previousWeekDate = new Date(selectedDate);
      previousWeekDate.setDate(selectedDate.getDate() - 7);
      setSelectedDate(previousWeekDate);
      setCurrentDate(new Date(previousWeekDate.getFullYear(), previousWeekDate.getMonth(), 1));
      setSelectedListDate(null);
      return;
    }

    setCurrentDate(new Date(year, month - 1, 1));
    setSelectedListDate(null);
  };

  const handleNextPeriod = (): void => {
    if (viewMode === 'week') {
      const nextWeekDate = new Date(selectedDate);
      nextWeekDate.setDate(selectedDate.getDate() + 7);
      setSelectedDate(nextWeekDate);
      setCurrentDate(new Date(nextWeekDate.getFullYear(), nextWeekDate.getMonth(), 1));
      setSelectedListDate(null);
      return;
    }

    setCurrentDate(new Date(year, month + 1, 1));
    setSelectedListDate(null);
  };

  const handleDayClick = (day: Date): void => {
    setSelectedDate(day);
    setCurrentDate(new Date(day.getFullYear(), day.getMonth(), 1));

    if (viewMode === 'month') {
      setSelectedListDate(day);
      return;
    }

    setSelectedListDate(null);
  };

  const handleAddClick = (): void => {
    const targetDate = selectedListDate ?? selectedDate;

    navigate(`/calendar/new?date=${toDateKey(targetDate)}`);
  };

  const handleEditClick = (schedule: CalendarListItem): void => {
    navigate(`/calendar/${schedule.id}/edit`);
  };

  return (
    <AppPageShell className="font-sans text-[#121926] pb-[6rem]" background="bg-[#F8FAFC]">
      <AppPageHeader title="주요 일정" showBackButton={false} />

      <AppPageContent as="main" data-testid="calendar-page-content" className="py-[1.5rem]">
        <section className="mb-[1.5rem] flex items-center justify-between gap-[0.75rem]">
          <div className="flex h-[2.25rem] items-center rounded-[0.5rem] bg-[#EEF2F6] p-[0.1875rem]">
            {(['month', 'week'] as CalendarViewMode[]).map((mode: CalendarViewMode): React.ReactElement => (
              <button
                key={mode}
                type="button"
                onClick={() => handleViewModeChange(mode)}
                className={`flex h-[1.875rem] w-[2.75rem] items-center justify-center rounded-[0.375rem] text-[0.875rem] leading-[1.125rem] tracking-[-0.02em] transition ${
                  viewMode === mode
                    ? 'bg-white font-semibold text-[#2B7FFF] shadow-[0px_1px_2px_rgba(16,24,40,0.05)]'
                    : 'font-normal text-[#9AA4B2]'
                }`}
              >
                {mode === 'month' ? '월간' : '주간'}
              </button>
            ))}
          </div>

          <button
            type="button"
            onClick={handleAddClick}
            className="flex h-[2.125rem] shrink-0 items-center justify-center gap-[0.25rem] rounded-[0.5rem] bg-[#2B7FFF] px-[0.75rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-95"
          >
            <img src={`${CALENDAR_ASSET_BASE_PATH}/plus.svg`} alt="" aria-hidden="true" className="h-[1rem] w-[1rem] shrink-0" />
            <span>일정 추가</span>
          </button>
        </section>

        <section
          data-testid="calendar-grid-card"
          className="rounded-[0.5rem] bg-white px-[0.625rem] pb-[1rem] pt-[0.625rem] shadow-[0px_1px_3px_rgba(16,24,40,0.1),0px_1px_2px_rgba(16,24,40,0.06)]"
        >
          <div className="mb-[0.6875rem] flex h-[1.875rem] items-center justify-between gap-[0.625rem]">
            <button
              type="button"
              onClick={handlePreviousPeriod}
              aria-label="이전 기간"
              className="flex h-[1.875rem] w-[1.875rem] items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-95"
            >
              <img src={`${CALENDAR_ASSET_BASE_PATH}/chevron-left.svg`} alt="" aria-hidden="true" className="h-[0.875rem] w-[0.875rem]" />
            </button>

            <button
              type="button"
              onClick={() => viewMode === 'month' && setIsMonthPickerOpen(true)}
              className="flex min-w-0 flex-1 items-center justify-center gap-[0.25rem] text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]"
            >
              <span className="truncate">{calendarTitle}</span>
              {viewMode === 'month' && (
                <svg className="h-[0.875rem] w-[0.875rem] shrink-0 text-[#9AA4B2]" fill="none" viewBox="0 0 14 14" aria-hidden="true">
                  <path d="M3.5 5.25L7 8.75L10.5 5.25" stroke="currentColor" strokeWidth="1.66667" strokeLinecap="round" strokeLinejoin="round" />
                </svg>
              )}
            </button>

            <button
              type="button"
              onClick={handleNextPeriod}
              aria-label="다음 기간"
              className="flex h-[1.875rem] w-[1.875rem] items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-95"
            >
              <img src={`${CALENDAR_ASSET_BASE_PATH}/chevron-right.svg`} alt="" aria-hidden="true" className="h-[0.875rem] w-[0.875rem]" />
            </button>
          </div>

          <div className="grid h-[1.5625rem] grid-cols-7">
            {WEEK_DAYS.map((dayName: string, index: number): React.ReactElement => (
              <div
                key={dayName}
                className={`flex items-center justify-center text-[0.8125rem] font-medium leading-[1.0625rem] tracking-[-0.02em] ${
                  index === 0 ? 'text-[#F97066]' : 'text-[#9AA4B2]'
                }`}
              >
                {dayName}
              </div>
            ))}
          </div>

          {isCalendarLoading ? (
            <div className="flex h-[14.0625rem] items-center justify-center">
              <div className="h-[2rem] w-[2rem] animate-spin rounded-full border-4 border-[#EAF2FF] border-t-[#2B7FFF]" />
            </div>
          ) : (
            <div className="flex flex-col gap-[0.3125rem]">
              {visibleCalendarWeeks.map((week: Date[], weekIndex: number): React.ReactElement => (
                <div key={`${viewMode}-${weekIndex}`} className="grid h-[2.8125rem] grid-cols-7">
                  {week.map((day: Date): React.ReactElement => {
                    const dayKey = toDateKey(day);
                    const daySchedules = gridSchedules.filter((schedule: CalendarListItem): boolean => {
                      return Boolean(schedule.dueAt && schedule.dueAt.startsWith(dayKey));
                    });
                    const isOutsideMonth = day.getMonth() !== month || day.getFullYear() !== year;
                    const isSunday = day.getDay() === 0;
                    const isActiveSelectedDate = viewMode === 'week'
                      ? toDateKey(selectedDate) === dayKey
                      : Boolean(selectedListDate && toDateKey(selectedListDate) === dayKey);
                    const isSoftSelectedDate = viewMode === 'month' && !isActiveSelectedDate && toDateKey(selectedDate) === dayKey;

                    return (
                      <button
                        key={dayKey}
                        type="button"
                        onClick={() => handleDayClick(day)}
                        aria-pressed={isActiveSelectedDate}
                        style={isActiveSelectedDate ? {
                          backgroundColor: '#2B7FFF',
                          background: '#2B7FFF',
                          borderRadius: '0.375rem',
                          boxShadow: '0px 0.75rem 1rem -0.25rem rgba(16, 24, 40, 0.08), 0px 0.25rem 0.375rem -0.125rem rgba(16, 24, 40, 0.03)',
                        } : undefined}
                        className={`flex h-[2.8125rem] min-w-0 flex-col items-center justify-end px-[0.25rem] transition active:scale-95 ${
                          isActiveSelectedDate
                            ? 'rounded-[0.375rem] bg-[#2B7FFF] shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]'
                            : ''
                        } ${
                          isOutsideMonth ? 'opacity-40' : ''
                        }`}
                      >
                        <span
                          className={`flex h-[1.75rem] w-[1.75rem] items-center justify-center rounded-[99px] text-[0.875rem] font-medium leading-[0.9625rem] ${
                            isActiveSelectedDate
                              ? 'text-white'
                              : isSoftSelectedDate
                                ? 'bg-[#EAF2FF] text-[#2B7FFF]'
                                : isSunday
                                  ? 'text-[#F97066]'
                                  : 'text-[#364152]'
                          }`}
                        >
                          {day.getDate()}
                        </span>
                        <span className="flex h-[0.625rem] w-[1.875rem] items-center justify-center gap-[0.125rem]">
                          {daySchedules.slice(0, 3).map((schedule: CalendarListItem): React.ReactElement => (
                            <span
                              key={schedule.id}
                              style={{ backgroundColor: isActiveSelectedDate ? '#FFFFFF' : '#2B7FFF' }}
                              className={`h-[3px] w-[3px] rounded-full ${isActiveSelectedDate ? 'bg-white' : 'bg-[#2B7FFF]'}`}
                            />
                          ))}
                        </span>
                      </button>
                    );
                  })}
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="mt-[1.25rem] flex h-[1.25rem] items-center justify-between gap-[0.75rem]">
          <h2 className="min-w-0 truncate text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
            {listTitle}
          </h2>
          <span className="shrink-0 text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#9AA4B2]">
            {visibleEventCount}개의 이벤트
          </span>
        </section>

        <section data-testid="calendar-agenda-list" className="mt-[1.5rem] space-y-[1.5rem]">
          {sortedDateKeys.length > 0 ? (
            sortedDateKeys.map((dateKey: string): React.ReactElement => {
              const date = parseDateKey(dateKey);
              const daySchedules = groupedSchedules.get(dateKey) ?? [];

              return (
                <div key={dateKey} className="space-y-[0.75rem]">
                  <h3 className="text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#697586]">
                    {date.getMonth() + 1}월 {date.getDate()}일 ({getDayName(date)})
                  </h3>

                  <div className="space-y-[0.75rem]">
                    {daySchedules.map((schedule: CalendarListItem): React.ReactElement => (
                      <button
                        key={schedule.id}
                        type="button"
                        onClick={() => handleEditClick(schedule)}
                        className="flex h-[3.6875rem] w-full items-start justify-center gap-[0.1875rem] rounded-[0.5rem] bg-white py-[0.5rem] text-left shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.98]"
                      >
                        <span className="flex h-[2.6875rem] min-w-0 flex-1 flex-col justify-center gap-[0.3125rem] border-l-[3px] border-[#2B7FFF] py-[0.125rem] pl-[1rem]">
                          <span className="truncate text-[0.9375rem] font-semibold leading-[1.1875rem] tracking-[-0.02em] text-[#121926]">
                            {schedule.name}
                          </span>
                          <span className="text-[0.75rem] font-normal leading-[0.9375rem] tracking-[-0.02em] text-[#697586]">
                            {formatScheduleTime(schedule.dueAt)}
                          </span>
                        </span>
                      </button>
                    ))}
                  </div>
                </div>
              );
            })
          ) : (
            <div className="flex min-h-[10rem] flex-col items-center justify-center text-center">
              <p className="mb-[0.75rem] text-[0.875rem] font-medium leading-[1.125rem] tracking-[-0.02em] text-[#9AA4B2]">
                일정이 없습니다.
              </p>
              <button
                type="button"
                onClick={handleAddClick}
                className="flex h-[2.125rem] items-center justify-center gap-[0.25rem] rounded-[0.5rem] bg-[#2B7FFF] px-[0.75rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-95"
              >
                <img src={`${CALENDAR_ASSET_BASE_PATH}/plus.svg`} alt="" aria-hidden="true" className="h-[1rem] w-[1rem]" />
                <span>일정 추가</span>
              </button>
            </div>
          )}
        </section>
      </AppPageContent>

      {isMonthPickerOpen && (
        <div
          data-testid="calendar-month-picker-overlay"
          className="fixed inset-0 z-[100] flex items-center justify-center bg-black/40 px-[1rem]"
          onClick={(): void => setIsMonthPickerOpen(false)}
        >
          <section
            role="dialog"
            aria-modal="true"
            aria-labelledby="calendar-month-picker-title"
            className="w-full max-w-[20.5rem] overflow-hidden rounded-[1rem] bg-white shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]"
            onClick={(event: React.MouseEvent<HTMLElement>): void => event.stopPropagation()}
          >
            <header className="border-b border-[#EEF2F6] px-[1.25rem] py-[1rem]">
              <h2
                id="calendar-month-picker-title"
                className="text-[1.0625rem] font-semibold leading-[1.375rem] tracking-[-0.02em] text-[#121926]"
              >
                날짜 선택
              </h2>
            </header>

            <div className="grid grid-cols-3 gap-[0.5rem] p-[1.25rem]">
              {[1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12].map((monthNumber: number): React.ReactElement => {
                const isSelectedMonth = monthNumber === month + 1;

                return (
                  <button
                    key={monthNumber}
                    type="button"
                    aria-pressed={isSelectedMonth}
                    onClick={(): void => {
                      setCurrentDate(new Date(year, monthNumber - 1, 1));
                      setIsMonthPickerOpen(false);
                      setSelectedListDate(null);
                    }}
                    className={`flex h-[2.75rem] items-center justify-center rounded-[0.5rem] text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-95 focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-[#2B7FFF]/30 ${
                      isSelectedMonth
                        ? 'bg-[#2B7FFF] text-white'
                        : 'border border-[#E3E8EF] bg-white text-[#364152]'
                    }`}
                  >
                    {monthNumber}월
                  </button>
                );
              })}
            </div>

            <div className="border-t border-[#EEF2F6] p-[1.25rem] pt-0">
              <button
                type="button"
                onClick={(): void => setIsMonthPickerOpen(false)}
                className="flex h-[2.75rem] w-full items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99] focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-[#2B7FFF]/30"
              >
                닫기
              </button>
            </div>
          </section>
        </div>
      )}

    </AppPageShell>
  );
};
