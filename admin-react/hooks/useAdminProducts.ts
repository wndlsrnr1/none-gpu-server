import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import $api from "../api/controller";
import { PageResponse, Product, ProductFormValues, ProductListParams } from "../types";

export function useAdminProducts(params: ProductListParams) {
  return useQuery<PageResponse<Product>>({
    queryKey: ["admin-products", params],
    queryFn: (): Promise<PageResponse<Product>> => $api.admin.listProducts(params)
  });
}

export function useAdminProduct(productId: number) {
  return useQuery<Product>({
    queryKey: ["admin-product", productId],
    queryFn: (): Promise<Product> => $api.admin.getProduct(productId),
    enabled: Number.isFinite(productId)
  });
}

export function useCreateProduct() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (values: ProductFormValues): Promise<Product> => $api.admin.createProduct(values),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-products"] });
    }
  });
}

export function useUpdateProduct(productId: number) {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (values: ProductFormValues): Promise<Product> => $api.admin.updateProduct(productId, values),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-products"] });
      await queryClient.invalidateQueries({ queryKey: ["admin-product", productId] });
    }
  });
}

export function useDeleteProduct() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (productId: number): Promise<void> => $api.admin.deleteProduct(productId),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-products"] });
    }
  });
}

