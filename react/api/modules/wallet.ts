
import axiosInstance from '../axiosInstance';
import { UseQueryOptions } from '@tanstack/react-query';

export interface WalletBody {
  id: number;
  companyId: number;
  creditBalance: number;
  storageBytes: number;
  storageExpiresAt: string;
  createdAt: string;
  updatedAt: string;
}

export interface WalletResponse {
  errorCode: string | null;
  errorMessage: string | null;
  body: WalletBody;
}

const wallet = {
  getWallet: (): UseQueryOptions<WalletBody, Error, WalletBody, string[]> => ({
    queryKey: ['wallet'],
    queryFn: async () => {
      const { data } = await axiosInstance.get<WalletResponse>('/wallet');
      const isSuccess = data.errorCode === null || data.errorCode === 'SUCCESS' || data.errorCode === 'null';
      
      if (!isSuccess) {
        throw new Error(data.errorMessage || `지갑 정보 조회 실패: ${data.errorCode}`);
      }
      
      return data.body;
    },
  }),
  
  getTransactions: (params?: { page: number; size: number; sort?: string }): UseQueryOptions<{ results: any[]; count: number }, Error, { results: any[]; count: number }, string[]> => ({
    queryKey: ['transactions', String(params?.page || 0)],
    queryFn: async () => {
      const { data } = await axiosInstance.get<any>('/wallet/transactions', { 
        params: {
          page: params?.page ?? 1, // Legacy default is 1
          size: params?.size ?? 10,
          sort: params?.sort ?? "createdAt,desc"
        } 
      });
      const isSuccess = data.errorCode === null || data.errorCode === 'SUCCESS' || data.errorCode === 'null';
      
      if (!isSuccess) {
        throw new Error(data.errorMessage || `거래 내역 조회 실패: ${data.errorCode}`);
      }
      
      return data.body; // Assuming body contains { results: [], count: number } or similar
    },
  }),
};

export default wallet;
