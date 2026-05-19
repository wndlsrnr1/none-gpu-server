import { useQuery } from '@tanstack/react-query';
import $axios from '../api/controller';
import type {
  Notice,
  NoticeCategoryOption,
  NoticeListParams,
  PageResponse,
} from '../api/modules/notices';
import type { NoticeFilter } from '../pages/notice/types';
import { toNoticeFilterOptions } from '../pages/notice/categoryLabels';
import type { NoticeFilterOption } from '../pages/notice/types';

interface UseNoticesParams {
  page?: number;
  size?: number;
  category?: NoticeFilter;
  keyword?: string;
}

interface NoticesResult {
  notices: Array<Notice>;
  totalCount: number;
  next: string | null;
  previous: string | null;
  isLoading: boolean;
  isError: boolean;
  error: Error | null;
  refetch: () => Promise<unknown>;
}

interface NoticeResult {
  notice: Notice | undefined;
  isLoading: boolean;
  isError: boolean;
  error: Error | null;
  refetch: () => Promise<unknown>;
}

interface NoticeCategoriesResult {
  categories: Array<NoticeCategoryOption>;
  filterOptions: Array<NoticeFilterOption>;
  isLoading: boolean;
  isError: boolean;
  error: Error | null;
}

const emptyNoticePage: PageResponse<Notice> = {
  count: 0,
  next: null,
  previous: null,
  results: [],
};

function toBackendPage(page: number | undefined): number {
  return Math.max(0, (page ?? 1) - 1);
}

export function useNotices(params: UseNoticesParams = {}): NoticesResult {
  const requestParams: NoticeListParams = {
    page: toBackendPage(params.page),
    size: params.size ?? 20,
    category: params.category && params.category !== 'ALL' ? params.category : undefined,
    keyword: params.keyword?.trim() || undefined,
  };
  const { data, isLoading, isError, error, refetch } = useQuery($axios.notices.getNotices(requestParams));
  const page = data ?? emptyNoticePage;

  return {
    notices: page.results,
    totalCount: page.count,
    next: page.next,
    previous: page.previous,
    isLoading,
    isError,
    error,
    refetch,
  };
}

export function useNoticeCategories(): NoticeCategoriesResult {
  const { data, isLoading, isError, error } = useQuery($axios.notices.getNoticeCategories());
  const categories: Array<NoticeCategoryOption> = data ?? [];

  return {
    categories,
    filterOptions: toNoticeFilterOptions(categories),
    isLoading,
    isError,
    error,
  };
}

export function useNotice(id: string | undefined): NoticeResult {
  const { data, isLoading, isError, error, refetch } = useQuery($axios.notices.getNotice(id));

  return {
    notice: data,
    isLoading,
    isError,
    error,
    refetch,
  };
}
