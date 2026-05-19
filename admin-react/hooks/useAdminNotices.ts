import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import $api from "../api/controller";
import {
  Notice,
  NoticeCategory,
  NoticeCategoryCreateRequest,
  NoticeCategoryDisplayOrderRequest,
  NoticeCategoryListParams,
  NoticeCategoryUpdateRequest,
  NoticeCreateRequest,
  NoticeListParams,
  NoticeUpdateRequest,
  PageResponse
} from "../types";

export function useAdminNotices(params: NoticeListParams) {
  return useQuery<PageResponse<Notice>>({
    queryKey: ["admin-notices", params],
    queryFn: (): Promise<PageResponse<Notice>> => $api.admin.listNotices(params)
  });
}

export function useAdminNotice(noticeId: string) {
  return useQuery<Notice>({
    queryKey: ["admin-notice", noticeId],
    queryFn: (): Promise<Notice> => $api.admin.getNotice(noticeId),
    enabled: noticeId.length > 0
  });
}

export function useCreateNotice() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (request: NoticeCreateRequest): Promise<Notice> => $api.admin.createNotice(request),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-notices"] });
    }
  });
}

export function useUpdateNotice(noticeId: string) {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (request: NoticeUpdateRequest): Promise<Notice> => $api.admin.updateNotice(noticeId, request),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-notices"] });
      await queryClient.invalidateQueries({ queryKey: ["admin-notice", noticeId] });
    }
  });
}

export function useDeleteNotice() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (noticeId: string): Promise<void> => $api.admin.deleteNotice(noticeId),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-notices"] });
    }
  });
}

export function useNoticeCategories(params: NoticeCategoryListParams) {
  return useQuery<PageResponse<NoticeCategory>>({
    queryKey: ["admin-notice-categories", params],
    queryFn: (): Promise<PageResponse<NoticeCategory>> => $api.admin.listNoticeCategories(params)
  });
}

export function useActiveNoticeCategories() {
  return useNoticeCategories({ isActive: "true", page: 0, size: 100, sort: "displayOrder,asc" });
}

export function useCreateNoticeCategory() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (request: NoticeCategoryCreateRequest): Promise<NoticeCategory> => (
      $api.admin.createNoticeCategory(request)
    ),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-notice-categories"] });
    }
  });
}

export function useUpdateNoticeCategory(categoryId: number) {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (request: NoticeCategoryUpdateRequest): Promise<NoticeCategory> => (
      $api.admin.updateNoticeCategory(categoryId, request)
    ),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-notice-categories"] });
    }
  });
}

export function useDeleteNoticeCategory() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (categoryId: number): Promise<void> => $api.admin.deleteNoticeCategory(categoryId),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-notice-categories"] });
    }
  });
}

export function useUpdateNoticeCategoryDisplayOrder() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (request: NoticeCategoryDisplayOrderRequest): Promise<Array<NoticeCategory>> => (
      $api.admin.updateNoticeCategoryDisplayOrder(request)
    ),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-notice-categories"] });
    }
  });
}
