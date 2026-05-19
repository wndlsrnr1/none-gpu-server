import axiosInstance from "../axiosInstance";
import { normalizeResponse } from "../utils";
import { AdminUserOverview } from "../../types";

export const adminUserOverviewApi = {
  getOverview: async (): Promise<AdminUserOverview> => {
    const { data } = await axiosInstance.get<unknown>("/admin/users/overview");
    return normalizeResponse<AdminUserOverview>(data);
  }
};
