import type { UseQueryOptions } from '@tanstack/react-query';
import axiosInstance from '../axiosInstance';
import { normalizeResponse } from '../utils';

export type SupportInquiryStatus = 'PENDING' | 'ANSWERED';

export interface SupportInquiry {
  id: number;
  title: string;
  content: string;
  createdAt: string;
  status: SupportInquiryStatus;
  answer: string | null;
}

export interface AdminSupportInquiry extends SupportInquiry {
  userId: number;
  userEmail: string | null;
  answeredByUserId: number | null;
  answeredAt: string | null;
}

export interface PageResponse<TItem> {
  count: number;
  next: string | null;
  previous: string | null;
  results: TItem[];
}

interface RestResponse<TBody> {
  errorCode: string | null;
  errorMessage: string | null;
  body: TBody | null;
}

export interface SupportInquiryListParams {
  page?: number;
  size?: number;
  sort?: string;
}

export interface SupportInquiryCreateRequest {
  title: string;
  content: string;
}

export interface SupportInquiryAnswerRequest {
  answer: string;
}

const emptySupportInquiryPage: PageResponse<SupportInquiry> = {
  count: 0,
  next: null,
  previous: null,
  results: [],
};

const emptyAdminSupportInquiryPage: PageResponse<AdminSupportInquiry> = {
  count: 0,
  next: null,
  previous: null,
  results: [],
};

const supportInquiriesApi = {
  getSupportInquiries: (
    params: SupportInquiryListParams = {},
  ): UseQueryOptions<PageResponse<SupportInquiry>, Error, PageResponse<SupportInquiry>, string[]> => ({
    queryKey: ['support-inquiries', String(params.page ?? 0), String(params.size ?? 20), params.sort ?? 'createdAt,desc'],
    queryFn: async (): Promise<PageResponse<SupportInquiry>> => {
      const response = await axiosInstance.get<RestResponse<PageResponse<SupportInquiry>>>('/support-inquiries', {
        params: {
          page: params.page ?? 0,
          size: params.size ?? 20,
          sort: params.sort ?? 'createdAt,desc',
        },
      });

      return normalizeResponse<PageResponse<SupportInquiry> | null>(response.data) ?? emptySupportInquiryPage;
    },
  }),

  getSupportInquiry: (
    id: number | string | undefined,
  ): UseQueryOptions<SupportInquiry, Error, SupportInquiry, string[]> => ({
    queryKey: ['support-inquiry', String(id ?? '')],
    queryFn: async (): Promise<SupportInquiry> => {
      const response = await axiosInstance.get<RestResponse<SupportInquiry>>(`/support-inquiries/${id}`);
      const body = normalizeResponse<SupportInquiry | null>(response.data);

      if (!body) {
        throw new Error('Support inquiry not found');
      }

      return body;
    },
    enabled: Boolean(id),
  }),

  createSupportInquiry: async (data: SupportInquiryCreateRequest): Promise<SupportInquiry> => {
    const response = await axiosInstance.post<RestResponse<SupportInquiry>>('/support-inquiries', data);
    const body = normalizeResponse<SupportInquiry | null>(response.data);

    if (!body) {
      throw new Error('Failed to create support inquiry');
    }

    return body;
  },

  getAdminSupportInquiries: (
    params: SupportInquiryListParams = {},
  ): UseQueryOptions<PageResponse<AdminSupportInquiry>, Error, PageResponse<AdminSupportInquiry>, string[]> => ({
    queryKey: ['admin-support-inquiries', String(params.page ?? 0), String(params.size ?? 20), params.sort ?? 'createdAt,desc'],
    queryFn: async (): Promise<PageResponse<AdminSupportInquiry>> => {
      const response = await axiosInstance.get<RestResponse<PageResponse<AdminSupportInquiry>>>('/admin/support-inquiries', {
        params: {
          page: params.page ?? 0,
          size: params.size ?? 20,
          sort: params.sort ?? 'createdAt,desc',
        },
      });

      return normalizeResponse<PageResponse<AdminSupportInquiry> | null>(response.data) ?? emptyAdminSupportInquiryPage;
    },
  }),

  getAdminSupportInquiry: (
    id: number | string | undefined,
  ): UseQueryOptions<AdminSupportInquiry, Error, AdminSupportInquiry, string[]> => ({
    queryKey: ['admin-support-inquiry', String(id ?? '')],
    queryFn: async (): Promise<AdminSupportInquiry> => {
      const response = await axiosInstance.get<RestResponse<AdminSupportInquiry>>(`/admin/support-inquiries/${id}`);
      const body = normalizeResponse<AdminSupportInquiry | null>(response.data);

      if (!body) {
        throw new Error('Support inquiry not found');
      }

      return body;
    },
    enabled: Boolean(id),
  }),

  answerSupportInquiry: async (
    id: number | string,
    data: SupportInquiryAnswerRequest,
  ): Promise<AdminSupportInquiry> => {
    const response = await axiosInstance.patch<RestResponse<AdminSupportInquiry>>(
      `/admin/support-inquiries/${id}/answer`,
      data,
    );
    const body = normalizeResponse<AdminSupportInquiry | null>(response.data);

    if (!body) {
      throw new Error('Failed to answer support inquiry');
    }

    return body;
  },
};

export default supportInquiriesApi;
