import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import $api from "../api/controller";
import { VendorConfig, VendorConfigCreateRequest, VendorConfigUpdateRequest } from "../types";

export function useVendorConfigs() {
  return useQuery<Array<VendorConfig>>({
    queryKey: ["admin-vendors"],
    queryFn: (): Promise<Array<VendorConfig>> => $api.admin.listVendorConfigs()
  });
}

export function useCreateVendorConfig() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (request: VendorConfigCreateRequest): Promise<VendorConfig> => $api.admin.createVendorConfig(request),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-vendors"] });
    }
  });
}

export function useUpdateVendorConfig(vendorId: number) {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (request: VendorConfigUpdateRequest): Promise<VendorConfig> => (
      $api.admin.updateVendorConfig(vendorId, request)
    ),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-vendors"] });
    }
  });
}

export function useDeleteVendorConfig() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (vendorId: number): Promise<void> => $api.admin.deleteVendorConfig(vendorId),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-vendors"] });
    }
  });
}

export function useActivateVendorConfig() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (vendorId: number): Promise<void> => $api.admin.activateVendorConfig(vendorId),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-vendors"] });
    }
  });
}

