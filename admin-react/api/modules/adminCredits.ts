import axiosInstance from "../axiosInstance";
import { normalizeResponse, normalizeVoidResponse } from "../utils";
import {
  AdminCreditAccount,
  AdminCreditAdjustmentRequest,
  AdminCreditListParams,
  AdminCreditLog,
  AdminStorageAdjustmentRequest,
  PageResponse
} from "../../types";

function toPageParams(params: AdminCreditListParams): Record<string, string | number | undefined> {
  return {
    keyword: params.keyword || undefined,
    page: params.page ?? 0,
    size: params.size ?? 10
  };
}

export const adminCreditsApi = {
  listCreditAccounts: async (params: AdminCreditListParams): Promise<PageResponse<AdminCreditAccount>> => {
    const { data } = await axiosInstance.get<unknown>("/admin/credits/users", {
      params: toPageParams(params)
    });
    return normalizeResponse<PageResponse<AdminCreditAccount>>(data);
  },

  getCreditAccount: async (userId: number): Promise<AdminCreditAccount> => {
    const { data } = await axiosInstance.get<unknown>(`/admin/credits/users/${userId}`);
    return normalizeResponse<AdminCreditAccount>(data);
  },

  listCreditLogs: async (userId: number, params: AdminCreditListParams): Promise<PageResponse<AdminCreditLog>> => {
    const { data } = await axiosInstance.get<unknown>(`/admin/credits/users/${userId}/logs`, {
      params: toPageParams(params)
    });
    return normalizeResponse<PageResponse<AdminCreditLog>>(data);
  },

  adjustCredit: async (userId: number, request: AdminCreditAdjustmentRequest): Promise<void> => {
    const { data } = await axiosInstance.post<unknown>(
      `/admin/credits/users/${userId}/credit-adjustments`,
      request
    );
    normalizeVoidResponse(data);
  },

  adjustStorage: async (userId: number, request: AdminStorageAdjustmentRequest): Promise<void> => {
    const { data } = await axiosInstance.post<unknown>(
      `/admin/credits/users/${userId}/storage-adjustments`,
      request
    );
    normalizeVoidResponse(data);
  }
};
