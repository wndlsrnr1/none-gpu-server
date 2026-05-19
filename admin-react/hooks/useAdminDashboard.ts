import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import $api from "../api/controller";
import {
  AdminCreditOverview,
  AdminMinutesOverview,
  AdminOrderOverview,
  AdminSupportOverview,
  AdminUserOverview
} from "../types";

export interface AdminDashboardQueries {
  orderOverviewQuery: UseQueryResult<AdminOrderOverview>;
  userOverviewQuery: UseQueryResult<AdminUserOverview>;
  supportOverviewQuery: UseQueryResult<AdminSupportOverview>;
  minutesOverviewQuery: UseQueryResult<AdminMinutesOverview>;
  creditOverviewQuery: UseQueryResult<AdminCreditOverview>;
  isLoading: boolean;
}

export function useAdminDashboard(): AdminDashboardQueries {
  const orderOverviewQuery = useQuery<AdminOrderOverview>({
    queryKey: ["admin-order-overview"],
    queryFn: (): Promise<AdminOrderOverview> => $api.adminOrderOverview.getOverview()
  });
  const userOverviewQuery = useQuery<AdminUserOverview>({
    queryKey: ["admin-user-overview"],
    queryFn: (): Promise<AdminUserOverview> => $api.adminUserOverview.getOverview()
  });
  const supportOverviewQuery = useQuery<AdminSupportOverview>({
    queryKey: ["admin-support-overview"],
    queryFn: (): Promise<AdminSupportOverview> => $api.adminSupportOverview.getOverview()
  });
  const minutesOverviewQuery = useQuery<AdminMinutesOverview>({
    queryKey: ["admin-minutes-overview"],
    queryFn: (): Promise<AdminMinutesOverview> => $api.adminMinutesOverview.getOverview()
  });
  const creditOverviewQuery = useQuery<AdminCreditOverview>({
    queryKey: ["admin-credit-overview"],
    queryFn: (): Promise<AdminCreditOverview> => $api.adminCreditOverview.getOverview()
  });

  return {
    orderOverviewQuery,
    userOverviewQuery,
    supportOverviewQuery,
    minutesOverviewQuery,
    creditOverviewQuery,
    isLoading: orderOverviewQuery.isLoading ||
      userOverviewQuery.isLoading ||
      supportOverviewQuery.isLoading ||
      minutesOverviewQuery.isLoading ||
      creditOverviewQuery.isLoading
  };
}
