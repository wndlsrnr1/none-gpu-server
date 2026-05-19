import { useQuery } from '@tanstack/react-query';
import $axios from '../api/controller';

export const useMeetings = (query: string = '', page: number = 0, size: number = 10) => {
    const { data, isLoading, error, refetch } = useQuery(
        $axios.meetings.getMeetings({ keyword: query, page, size })
    );

    return {
        meetings: data?.meetings || [],
        totalCount: data?.totalCount || 0,
        isLoading,
        error,
        refetch
    };
};
