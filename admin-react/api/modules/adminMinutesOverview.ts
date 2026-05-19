import axiosInstance from "../axiosInstance";
import { normalizeResponse } from "../utils";
import { AdminMinutesOverview } from "../../types";

export const adminMinutesOverviewApi = {
  getOverview: async (): Promise<AdminMinutesOverview> => {
    const { data } = await axiosInstance.get<unknown>("/admin/minutes/overview");
    return normalizeResponse<AdminMinutesOverview>(data);
  }
};
