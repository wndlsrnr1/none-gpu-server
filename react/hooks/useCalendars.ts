import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import $axios from '../api/controller';
import type { CalendarUpdateRequest } from '../api/modules/calendars';

export const useCalendars = (year: number, month: number, day?: number) => {
    const { data, isLoading, error, refetch } = useQuery(
        $axios.calendars.getCalendars({ year, month, day })
    );

    return {
        calendars: data?.results || [],
        count: data?.count || 0,
        isLoading,
        error,
        refetch
    };
};

export const useCalendar = (id: number | string) => {
    const { data, isLoading, error, refetch } = useQuery(
        $axios.calendars.getCalendar(id)
    );

    return {
        calendar: data,
        isLoading,
        error,
        refetch
    };
};

export const useCreateCalendar = () => {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: $axios.calendars.createCalendar,
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ['calendars'] });
        },
    });
};

export const useUpdateCalendar = () => {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: ({ id, data }: { id: number | string; data: CalendarUpdateRequest }) =>
            $axios.calendars.updateCalendar(id, data),
        onSuccess: (_, variables) => {
            queryClient.invalidateQueries({ queryKey: ['calendar', String(variables.id)] });
            queryClient.invalidateQueries({ queryKey: ['calendars'] });
        },
    });
};

export const useDeleteCalendar = () => {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: $axios.calendars.deleteCalendar,
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ['calendars'] });
        },
    });
};
