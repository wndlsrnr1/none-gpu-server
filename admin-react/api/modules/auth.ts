import axiosInstance from "../axiosInstance";
import { normalizeResponse } from "../utils";
import { AdminProfile, LoginRequest, LoginResponse } from "../../types";

export const authApi = {
  login: async (request: LoginRequest): Promise<LoginResponse> => {
    const { data } = await axiosInstance.post<unknown>("/auth/login", request);
    return normalizeResponse<LoginResponse>(data);
  },

  getProfile: async (): Promise<AdminProfile> => {
    const { data } = await axiosInstance.get<unknown>("/users/me/profile");
    return normalizeResponse<AdminProfile>(data);
  }
};
