import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import $api from "../api/controller";
import {
  AdminCreditAccount,
  AdminCreditAdjustmentRequest,
  AdminCreditListParams,
  AdminCreditLog,
  AdminStorageAdjustmentRequest,
  PageResponse
} from "../types";

export function useAdminCreditAccounts(params: AdminCreditListParams) {
  return useQuery<PageResponse<AdminCreditAccount>>({
    queryKey: ["admin-credit-accounts", params],
    queryFn: (): Promise<PageResponse<AdminCreditAccount>> => $api.adminCredits.listCreditAccounts(params)
  });
}

export function useAdminCreditLogs(userId: number | null, params: AdminCreditListParams) {
  return useQuery<PageResponse<AdminCreditLog>>({
    queryKey: ["admin-credit-logs", userId, params],
    queryFn: (): Promise<PageResponse<AdminCreditLog>> => $api.adminCredits.listCreditLogs(userId as number, params),
    enabled: userId !== null && Number.isFinite(userId)
  });
}

export function useAdjustAdminCredit() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ userId, request }: { userId: number; request: AdminCreditAdjustmentRequest }): Promise<void> => (
      $api.adminCredits.adjustCredit(userId, request)
    ),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-credit-accounts"] });
      await queryClient.invalidateQueries({ queryKey: ["admin-credit-logs"] });
    }
  });
}

export function useAdjustAdminStorage() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ userId, request }: { userId: number; request: AdminStorageAdjustmentRequest }): Promise<void> => (
      $api.adminCredits.adjustStorage(userId, request)
    ),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-credit-accounts"] });
      await queryClient.invalidateQueries({ queryKey: ["admin-credit-logs"] });
    }
  });
}
