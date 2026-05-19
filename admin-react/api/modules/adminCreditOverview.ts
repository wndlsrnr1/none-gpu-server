import axiosInstance from "../axiosInstance";
import { normalizeResponse } from "../utils";
import { AdminCreditOverview } from "../../types";

export const adminCreditOverviewApi = {
  getOverview: async (): Promise<AdminCreditOverview> => {
    const { data } = await axiosInstance.get<unknown>("/admin/credits/overview");
    return normalizeResponse<AdminCreditOverview>(data);
  }
};
