import axiosInstance from '../axiosInstance';
import { UseQueryOptions } from '@tanstack/react-query';

/**
 * Calendar domain type - represents a schedule/task extracted from meeting minutes
 */
export interface Calendar {
  id: number;
  minutesId: number | null;
  minutesTitle: string | null;
  name: string;
  assignee: string | null;
  speaker: string | null;
  dueAt: string | null;
  originText: string | null;
  utteredAt: string | null;
  createdAt: string;
}

/**
 * Calendar list response type (simplified for list views)
 */
export interface CalendarListItem {
  id: number;
  minutesId: number | null;
  minutesTitle: string | null;
  name: string;
  assignee: string | null;
  speaker: string | null;
  dueAt: string | null;
  createdAt: string;
}

/**
 * Request type for creating a new calendar
 */
export interface CalendarCreateRequest {
  minutesId?: number;
  departmentId?: number;
  name: string;
  dueAt: string;
  assignee?: string;
  speaker?: string;
  originText?: string;
}

/**
 * Request type for updating an existing calendar
 */
export interface CalendarUpdateRequest {
  name?: string;
  dueAt?: string;
  assignee?: string;
  speaker?: string;
  originText?: string;
}

/**
 * Paginated list response wrapper
 */
export interface CalendarListResponse {
  errorCode: string | null;
  errorMessage: string | null;
  body: {
    count: number;
    next: string | null;
    previous: string | null;
    results: CalendarListItem[];
  };
}

/**
 * Single item response wrapper
 */
export interface CalendarResponse {
  errorCode: string | null;
  errorMessage: string | null;
  body: Calendar;
}

/**
 * Query parameters for calendar list endpoint
 */
export interface CalendarListParams {
  year?: number;
  month?: number;
  day?: number;
  departmentId?: number;
  page?: number;
  size?: number;
}

const calendars = {
  /**
   * Get list of calendars with optional filtering
   * @param params - Query parameters (year, month, day, departmentId, page, size)
   * @returns UseQueryOptions for fetching calendar list
   */
  getCalendars: (params: CalendarListParams = {}): UseQueryOptions<CalendarListResponse['body'], Error, CalendarListResponse['body'], string[]> => ({
    queryKey: ['calendars', String(params.year ?? ''), String(params.month ?? ''), String(params.day ?? '')],
    queryFn: async () => {
      const response = await axiosInstance.get<CalendarListResponse>('/calendars', {
        params: {
          year: params.year,
          month: params.month,
          day: params.day,
          departmentId: params.departmentId,
          page: params.page ?? 0,
          size: params.size ?? 20,
        }
      });

      const body = response.data.body;
      if (!body) return { count: 0, next: null, previous: null, results: [] };

      return body;
    },
  }),

  /**
   * Get a single calendar by ID
   * @param id - Calendar ID
   * @returns UseQueryOptions for fetching single calendar
   */
  getCalendar: (id: number | string): UseQueryOptions<Calendar, Error, Calendar, string[]> => ({
    queryKey: ['calendar', String(id)],
    queryFn: async () => {
      const response = await axiosInstance.get<CalendarResponse>(`/calendars/${id}`);
      const body = response.data.body;
      if (!body) throw new Error('Calendar not found');
      return body;
    },
    enabled: !!id,
  }),

  /**
   * Create a new calendar
   * @param data - Calendar creation request
   * @returns Created calendar
   */
  createCalendar: async (data: CalendarCreateRequest): Promise<Calendar> => {
    const response = await axiosInstance.post<CalendarResponse>('/calendars', data);
    if (response.data.errorCode) {
      throw new Error(response.data.errorMessage || 'Failed to create calendar');
    }
    return response.data.body;
  },

  /**
   * Update an existing calendar
   * @param id - Calendar ID
   * @param data - Calendar update request
   * @returns Updated calendar
   */
  updateCalendar: async (id: number | string, data: CalendarUpdateRequest): Promise<Calendar> => {
    const response = await axiosInstance.patch<CalendarResponse>(`/calendars/${id}`, data);
    if (response.data.errorCode) {
      throw new Error(response.data.errorMessage || 'Failed to update calendar');
    }
    return response.data.body;
  },

  /**
   * Delete a calendar
   * @param id - Calendar ID
   */
  deleteCalendar: async (id: number | string): Promise<void> => {
    await axiosInstance.delete(`/calendars/${id}`);
  },
};

export default calendars;
