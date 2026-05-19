import axiosInstance from "../axiosInstance";
import { normalizeResponse } from "../utils";
import { AdminSupportOverview } from "../../types";

export const adminSupportOverviewApi = {
  getOverview: async (): Promise<AdminSupportOverview> => {
    const { data } = await axiosInstance.get<unknown>("/admin/support-inquiries/overview");
    return normalizeResponse<AdminSupportOverview>(data);
  }
};
