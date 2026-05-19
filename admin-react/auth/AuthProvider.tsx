import { createContext, ReactNode, useContext, useMemo, useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import $api from "../api/controller";
import {
  clearAdminSession,
  hasAdminSession,
  saveAdminProfile,
  saveAdminTokens
} from "./tokenStorage";
import { AdminProfile, LoginRequest } from "../types";

interface AuthContextValue {
  profile: AdminProfile | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (request: LoginRequest) => Promise<AdminProfile>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function assertAdminProfile(profile: AdminProfile): void {
  if (profile.type !== "ADMIN" || !profile.isActive) {
    clearAdminSession();
    throw new Error("관리자 권한이 있는 활성 계정으로만 접속할 수 있습니다.");
  }
}

export function AuthProvider({ children }: { children: ReactNode }): JSX.Element {
  const queryClient = useQueryClient();
  const [profile, setProfile] = useState<AdminProfile | null>(null);
  const profileQuery = useQuery({
    queryKey: ["admin-profile"],
    queryFn: async (): Promise<AdminProfile> => {
      const currentProfile = await $api.auth.getProfile();
      assertAdminProfile(currentProfile);
      saveAdminProfile(currentProfile);
      setProfile(currentProfile);
      return currentProfile;
    },
    enabled: hasAdminSession() && profile === null,
    retry: false
  });

  const value = useMemo<AuthContextValue>(() => ({
    profile: profile ?? profileQuery.data ?? null,
    isAuthenticated: Boolean(profile ?? profileQuery.data),
    isLoading: profileQuery.isFetching,
    login: async (request: LoginRequest): Promise<AdminProfile> => {
      const tokens = await $api.auth.login(request);
      saveAdminTokens(tokens);

      const nextProfile = await $api.auth.getProfile();
      assertAdminProfile(nextProfile);
      saveAdminProfile(nextProfile);
      setProfile(nextProfile);
      queryClient.setQueryData(["admin-profile"], nextProfile);
      return nextProfile;
    },
    logout: (): void => {
      clearAdminSession();
      setProfile(null);
      queryClient.clear();
    }
  }), [profile, profileQuery.data, profileQuery.isFetching, queryClient]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);

  if (!context) {
    throw new Error("useAuth는 AuthProvider 내부에서만 사용할 수 있습니다.");
  }

  return context;
}

