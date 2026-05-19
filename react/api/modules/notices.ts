import type { UseQueryOptions } from '@tanstack/react-query';
import axiosInstance from '../axiosInstance';
import { normalizeResponse } from '../utils';
import type { NoticeCategory, NoticeCategoryOption, NoticeItem } from '../../pages/notice/types';

export interface Notice extends NoticeItem {
  createdAt?: string;
  updatedAt?: string;
}

export interface PageResponse<TItem> {
  count: number;
  next: string | null;
  previous: string | null;
  results: Array<TItem>;
}

interface RestResponse<TBody> {
  errorCode: string | null;
  errorMessage: string | null;
  body: TBody | null;
}

export interface NoticeListParams {
  page?: number;
  size?: number;
  category?: NoticeCategory;
  keyword?: string;
}

const emptyNoticePage: PageResponse<Notice> = {
  count: 0,
  next: null,
  previous: null,
  results: [],
};

const noticesApi = {
  getNoticeCategories: (): UseQueryOptions<
    Array<NoticeCategoryOption>,
    Error,
    Array<NoticeCategoryOption>,
    Array<string>
  > => ({
    queryKey: ['notice-categories'],
    queryFn: async (): Promise<Array<NoticeCategoryOption>> => {
      const response = await axiosInstance.get<RestResponse<Array<NoticeCategoryOption>>>('/notices/categories');
      return normalizeResponse<Array<NoticeCategoryOption> | null>(response.data) ?? [];
    },
  }),

  getNotices: (
    params: NoticeListParams = {},
  ): UseQueryOptions<PageResponse<Notice>, Error, PageResponse<Notice>, Array<string>> => ({
    queryKey: [
      'notices',
      String(params.page ?? 0),
      String(params.size ?? 20),
      params.category ?? '',
      params.keyword ?? '',
    ],
    queryFn: async (): Promise<PageResponse<Notice>> => {
      const response = await axiosInstance.get<RestResponse<PageResponse<Notice>>>("/notices", {
        params: {
          page: params.page ?? 0,
          size: params.size ?? 20,
          category: params.category,
          keyword: params.keyword || undefined,
        },
      });

      return normalizeResponse<PageResponse<Notice> | null>(response.data) ?? emptyNoticePage;
    },
  }),

  getNotice: (
    id: string | undefined,
  ): UseQueryOptions<Notice, Error, Notice, Array<string>> => ({
    queryKey: ['notice', id ?? ''],
    queryFn: async (): Promise<Notice> => {
      const response = await axiosInstance.get<RestResponse<Notice>>(`/notices/${id}`);
      const body = normalizeResponse<Notice | null>(response.data);

      if (!body) {
        throw new Error('공지 내용을 찾지 못했습니다.');
      }

      return body;
    },
    enabled: Boolean(id),
    retry: false,
  }),
};

export default noticesApi;
