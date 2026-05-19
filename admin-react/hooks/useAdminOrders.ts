import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import $api from "../api/controller";
import { AdminOrder, OrderListParams, OrderStatus, PageResponse } from "../types";

export function useAdminOrders(params: OrderListParams) {
  return useQuery<PageResponse<AdminOrder>>({
    queryKey: ["admin-orders", params],
    queryFn: (): Promise<PageResponse<AdminOrder>> => $api.admin.listOrders(params)
  });
}

export function useAdminOrder(orderId: number) {
  return useQuery<AdminOrder>({
    queryKey: ["admin-order", orderId],
    queryFn: (): Promise<AdminOrder> => $api.admin.getOrder(orderId),
    enabled: Number.isFinite(orderId)
  });
}

export function useUpdateOrderStatus() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ orderId, status }: { orderId: number; status: OrderStatus }) => (
      $api.admin.updateOrderStatus(orderId, status)
    ),
    onSuccess: async (): Promise<void> => {
      await queryClient.invalidateQueries({ queryKey: ["admin-orders"] });
      await queryClient.invalidateQueries({ queryKey: ["admin-order"] });
    }
  });
}

