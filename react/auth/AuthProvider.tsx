import { createContext, useContext, ReactNode, useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { useLocation } from "react-router-dom";
import { authService } from "../services/authService";
import { User } from "../types";
import { migrateLegacyAuthState, saveUserInfo } from "./tokenStorage";

interface AuthContextValue {
  isLogin: boolean;
  user: User | null;
  isLoading: boolean;
  refetchProfile: () => Promise<any>;
}

const AuthContext = createContext<AuthContextValue>({
  isLogin: false,
  user: null,
  isLoading: true,
  refetchProfile: async () => {},
});

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return context;
}

interface AuthProviderProps {
  children: ReactNode;
}

export function AuthProvider({ children }: AuthProviderProps) {
  const location = useLocation();
  const [user, setUser] = useState<User | null>(null);

  useEffect(() => {
    migrateLegacyAuthState();
  }, []);

  const pathname = location.pathname;
  const isPublicPath = 
    pathname === "/login" || 
    pathname === "/signup" || 
    pathname.startsWith("/find-") || 
    pathname === "/reset-password" ||
    pathname === "/download" ||
    pathname.startsWith("/policies/");
    

  // Check for token existence
  const hasToken = authService.isAuthenticated();

  const {
    data: profile,
    isLoading,
    isError,
    refetch,
  } = useQuery({
    queryKey: ['userProfile'],
    queryFn: authService.getProfile,
    staleTime: 5 * 60 * 1000,
    retry: false,
    enabled: !isPublicPath && hasToken,
  });

  useEffect(() => {
    if (profile) {
      setUser(profile);
      saveUserInfo(profile);
    } else if (isError) {
      setUser(null);
    }
  }, [profile, isError]);

  useEffect(() => {
    if (!hasToken) {
      setUser(null);
    }
  }, [hasToken]);

  const isLogin = !isError && !!user;

  // Robust loading state: 
  // If we are on a private path, have a token, but no user and no error, 
  // we are still loading (waiting for query to kick in or effect to sync).
  const shouldShowLoading = !isPublicPath && hasToken && !user && !isError;

  const value: AuthContextValue = {
    isLogin,
    user,
    isLoading: shouldShowLoading || (isPublicPath ? false : isLoading),
    refetchProfile: refetch,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
