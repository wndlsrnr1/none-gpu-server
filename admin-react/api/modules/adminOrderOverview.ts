import axiosInstance from "../axiosInstance";
import { normalizeResponse } from "../utils";
import { AdminOrderOverview } from "../../types";

export const adminOrderOverviewApi = {
  getOverview: async (): Promise<AdminOrderOverview> => {
    const { data } = await axiosInstance.get<unknown>("/admin/orders/overview");
    return normalizeResponse<AdminOrderOverview>(data);
  }
};
