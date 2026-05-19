
import axiosInstance from '../axiosInstance';
import { UseQueryOptions } from '@tanstack/react-query';

export interface MyStats {
  totalUsedMinutes: number;
  totalMeetingCount: number;
  activeDepartmentCount: number;
  totalAudioStorageBytes: number;
  storedDocumentCount: number;
}

export interface DashboardResponse {
  errorCode: string | null;
  errorMessage: string | null;
  body: MyStats;
}

const dashboard = {
  getMyStats: (): UseQueryOptions<MyStats, Error, MyStats, string[]> => ({
    queryKey: ['myStats'],
    queryFn: async () => {
      const { data } = await axiosInstance.get<DashboardResponse>('/dashboard/my-stats');
      const isSuccess = data.errorCode === null || data.errorCode === 'SUCCESS' || data.errorCode === 'null';
      
      if (!isSuccess) {
        throw new Error(data.errorMessage || `통계 조회 실패: ${data.errorCode}`);
      }
      
      return data.body;
    },
  }),
};

export default dashboard;
