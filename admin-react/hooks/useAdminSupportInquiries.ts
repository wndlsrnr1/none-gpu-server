import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import $api from "../api/controller";
import { ListParams, PageResponse, SupportInquiry, SupportInquiryAnswerRequest } from "../types";

export function useSupportInquiries(params: ListParams) {
  return useQuery<PageResponse<SupportInquiry>>({
    queryKey: ["admin-support-inquiries", params],
    queryFn: (): Promise<PageResponse<SupportInquiry>> => $api.admin.listSupportInquiries(params)
  });
}

export function useSupportInquiry(inquiryId: number) {
  return useQuery<SupportInquiry>({
    queryKey: ["admin-support-inquiry", inquiryId],
    queryFn: (): Promise<SupportInquiry> => $api.admin.getSupportInquiry(inquiryId),
    enabled: Number.isFinite(inquiryId)
  });
}

export function useAnswerSupportInquiry(inquiryId: number) {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (request: SupportInquiryAnswerRequest): Promise<SupportInquiry> => (
      $api.admin.answerSupportInquiry(inquiryId, request)
    ),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-support-inquiries"] });
      await queryClient.invalidateQueries({ queryKey: ["admin-support-inquiry", inquiryId] });
    }
  });
}

