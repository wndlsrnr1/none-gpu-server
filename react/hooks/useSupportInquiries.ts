import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import $axios from '../api/controller';
import type {
  PageResponse,
  SupportInquiry,
  SupportInquiryCreateRequest,
  SupportInquiryListParams,
} from '../api/modules/supportInquiries';

interface SupportInquiriesResult {
  inquiries: SupportInquiry[];
  count: number;
  next: string | null;
  previous: string | null;
  isLoading: boolean;
  isError: boolean;
  error: Error | null;
  refetch: () => Promise<unknown>;
}

interface SupportInquiryResult {
  inquiry: SupportInquiry | undefined;
  isLoading: boolean;
  isError: boolean;
  error: Error | null;
  refetch: () => Promise<unknown>;
}

export const useSupportInquiries = (params: SupportInquiryListParams = {}): SupportInquiriesResult => {
  const { data, isLoading, isError, error, refetch } = useQuery($axios.supportInquiries.getSupportInquiries(params));
  const page: PageResponse<SupportInquiry> = data ?? { count: 0, next: null, previous: null, results: [] };

  return {
    inquiries: page.results,
    count: page.count,
    next: page.next,
    previous: page.previous,
    isLoading,
    isError,
    error,
    refetch,
  };
};

export const useSupportInquiry = (id: number | string | undefined): SupportInquiryResult => {
  const { data, isLoading, isError, error, refetch } = useQuery($axios.supportInquiries.getSupportInquiry(id));

  return {
    inquiry: data,
    isLoading,
    isError,
    error,
    refetch,
  };
};

export const useCreateSupportInquiry = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (data: SupportInquiryCreateRequest): Promise<SupportInquiry> => $axios.supportInquiries.createSupportInquiry(data),
    onSuccess: (createdInquiry: SupportInquiry): void => {
      queryClient.invalidateQueries({ queryKey: ['support-inquiries'] });
      queryClient.setQueryData(['support-inquiry', String(createdInquiry.id)], createdInquiry);
    },
  });
};
