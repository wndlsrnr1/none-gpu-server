import { useMutation, useQuery, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import $api from "../api/controller";
import {
  AdminUserCreateRequest,
  PageResponse,
  UserDetail,
  UserListItem,
  UserListParams
} from "../types";

export function useAdminUsers(params: UserListParams) {
  return useQuery<PageResponse<UserListItem>>({
    queryKey: ["admin-users", params],
    queryFn: (): Promise<PageResponse<UserListItem>> => $api.admin.listUsers(params)
  });
}

export function useAdminUser(userId: number) {
  return useQuery<UserDetail>({
    queryKey: ["admin-user", userId],
    queryFn: (): Promise<UserDetail> => $api.admin.getUser(userId),
    enabled: Number.isFinite(userId)
  });
}

export function useCreateAdminUser() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (request: AdminUserCreateRequest): Promise<UserDetail> => $api.admin.createUser(request),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-users"] });
    }
  });
}

export function useSuspendUser() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (userId: number): Promise<void> => $api.admin.suspendUser(userId),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-users"] });
      await queryClient.invalidateQueries({ queryKey: ["admin-user"] });
    }
  });
}

export function useReactivateUser() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (userId: number): Promise<void> => $api.admin.reactivateUser(userId),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-users"] });
      await queryClient.invalidateQueries({ queryKey: ["admin-user"] });
    }
  });
}

export function useGrantAdminRole(): UseMutationResult<void, Error, number> {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (userId: number): Promise<void> => $api.admin.grantAdminRole(userId),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-users"] });
      await queryClient.invalidateQueries({ queryKey: ["admin-user"] });
    }
  });
}

export function useRevokeAdminRole(): UseMutationResult<void, Error, number> {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (userId: number): Promise<void> => $api.admin.revokeAdminRole(userId),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-users"] });
      await queryClient.invalidateQueries({ queryKey: ["admin-user"] });
    }
  });
}
