import axiosInstance from "../axiosInstance";
import { normalizeResponse, normalizeVoidResponse } from "../utils";
import {
  AdminOrder,
  AdminUserCreateRequest,
  ListParams,
  Notice,
  NoticeCategory,
  NoticeCategoryCreateRequest,
  NoticeCategoryDisplayOrderRequest,
  NoticeCategoryListParams,
  NoticeCategoryUpdateRequest,
  NoticeCreateRequest,
  NoticeListParams,
  NoticeUpdateRequest,
  OrderListParams,
  OrderStatus,
  PageResponse,
  Product,
  ProductFormValues,
  ProductListParams,
  SupportInquiry,
  SupportInquiryAnswerRequest,
  UserDetail,
  UserListItem,
  UserListParams,
  VendorConfig,
  VendorConfigCreateRequest,
  VendorConfigUpdateRequest
} from "../../types";

function toPageParams(params: ListParams): Record<string, string | number | undefined> {
  return {
    keyword: params.keyword || undefined,
    page: params.page ?? 0,
    size: params.size ?? 10,
    sort: params.sort || undefined
  };
}

export const adminApi = {
  listOrders: async (params: OrderListParams): Promise<PageResponse<AdminOrder>> => {
    const { data } = await axiosInstance.get<unknown>("/admin/orders", {
      params: {
        ...toPageParams(params),
        status: params.status || undefined
      }
    });
    return normalizeResponse<PageResponse<AdminOrder>>(data);
  },

  getOrder: async (orderId: number): Promise<AdminOrder> => {
    const { data } = await axiosInstance.get<unknown>(`/admin/orders/${orderId}`);
    return normalizeResponse<AdminOrder>(data);
  },

  updateOrderStatus: async (orderId: number, status: OrderStatus): Promise<AdminOrder | null> => {
    const { data } = await axiosInstance.put<unknown>(`/admin/orders/${orderId}/status`, { status });
    return normalizeResponse<AdminOrder | null>(data);
  },

  listProducts: async (params: ProductListParams): Promise<PageResponse<Product>> => {
    const { data } = await axiosInstance.get<unknown>("/admin/products", {
      params: {
        ...toPageParams(params),
        resourceType: params.resourceType || undefined
      }
    });
    return normalizeResponse<PageResponse<Product>>(data);
  },

  getProduct: async (productId: number): Promise<Product> => {
    const { data } = await axiosInstance.get<unknown>(`/admin/products/${productId}`);
    return normalizeResponse<Product>(data);
  },

  createProduct: async (values: ProductFormValues): Promise<Product> => {
    const { data } = await axiosInstance.post<unknown>("/admin/products", values);
    return normalizeResponse<Product>(data);
  },

  updateProduct: async (productId: number, values: ProductFormValues): Promise<Product> => {
    const { data } = await axiosInstance.put<unknown>(`/admin/products/${productId}`, values);
    return normalizeResponse<Product>(data);
  },

  deleteProduct: async (productId: number): Promise<void> => {
    const { data } = await axiosInstance.delete<unknown>(`/admin/products/${productId}`);
    normalizeVoidResponse(data);
  },

  listUsers: async (params: UserListParams): Promise<PageResponse<UserListItem>> => {
    const { data } = await axiosInstance.get<unknown>("/admin/users", {
      params: {
        ...toPageParams(params),
        type: params.type || undefined,
        isActive: params.isActive || undefined,
        createdAtFrom: params.createdAtFrom || undefined,
        createdAtTo: params.createdAtTo || undefined,
        updatedAtFrom: params.updatedAtFrom || undefined,
        updatedAtTo: params.updatedAtTo || undefined
      }
    });
    return normalizeResponse<PageResponse<UserListItem>>(data);
  },

  getUser: async (userId: number): Promise<UserDetail> => {
    const { data } = await axiosInstance.get<unknown>(`/admin/users/${userId}`);
    return normalizeResponse<UserDetail>(data);
  },

  createUser: async (request: AdminUserCreateRequest): Promise<UserDetail> => {
    const { data } = await axiosInstance.post<unknown>("/admin/users", request);
    return normalizeResponse<UserDetail>(data);
  },

  suspendUser: async (userId: number): Promise<void> => {
    const { data } = await axiosInstance.post<unknown>(`/admin/users/${userId}/suspend`);
    normalizeVoidResponse(data);
  },

  reactivateUser: async (userId: number): Promise<void> => {
    const { data } = await axiosInstance.post<unknown>(`/admin/users/${userId}/reactivate`);
    normalizeVoidResponse(data);
  },

  grantAdminRole: async (userId: number): Promise<void> => {
    const { data } = await axiosInstance.post<unknown>(`/admin/users/${userId}/admin-role/grant`);
    normalizeVoidResponse(data);
  },

  revokeAdminRole: async (userId: number): Promise<void> => {
    const { data } = await axiosInstance.post<unknown>(`/admin/users/${userId}/admin-role/revoke`);
    normalizeVoidResponse(data);
  },

  listVendorConfigs: async (): Promise<Array<VendorConfig>> => {
    const { data } = await axiosInstance.get<unknown>("/admin/minutes/vendors");
    return normalizeResponse<Array<VendorConfig>>(data);
  },

  createVendorConfig: async (request: VendorConfigCreateRequest): Promise<VendorConfig> => {
    const { data } = await axiosInstance.post<unknown>("/admin/minutes/vendors", request);
    return normalizeResponse<VendorConfig>(data);
  },

  updateVendorConfig: async (vendorId: number, request: VendorConfigUpdateRequest): Promise<VendorConfig> => {
    const { data } = await axiosInstance.put<unknown>(`/admin/minutes/vendors/${vendorId}`, request);
    return normalizeResponse<VendorConfig>(data);
  },

  deleteVendorConfig: async (vendorId: number): Promise<void> => {
    const { data } = await axiosInstance.delete<unknown>(`/admin/minutes/vendors/${vendorId}`);
    normalizeVoidResponse(data);
  },

  activateVendorConfig: async (vendorId: number): Promise<void> => {
    const { data } = await axiosInstance.post<unknown>(`/admin/minutes/vendors/${vendorId}/activate`);
    normalizeVoidResponse(data);
  },

  listNotices: async (params: NoticeListParams): Promise<PageResponse<Notice>> => {
    const { data } = await axiosInstance.get<unknown>("/admin/notices", {
      params: {
        ...toPageParams(params),
        category: params.category || undefined,
        audience: params.audience || undefined,
        isPinned: params.isPinned || undefined
      }
    });
    return normalizeResponse<PageResponse<Notice>>(data);
  },

  getNotice: async (noticeId: string): Promise<Notice> => {
    const { data } = await axiosInstance.get<unknown>(`/admin/notices/${noticeId}`);
    return normalizeResponse<Notice>(data);
  },

  createNotice: async (request: NoticeCreateRequest): Promise<Notice> => {
    const { data } = await axiosInstance.post<unknown>("/admin/notices", request);
    return normalizeResponse<Notice>(data);
  },

  updateNotice: async (noticeId: string, request: NoticeUpdateRequest): Promise<Notice> => {
    const { data } = await axiosInstance.put<unknown>(`/admin/notices/${noticeId}`, request);
    return normalizeResponse<Notice>(data);
  },

  deleteNotice: async (noticeId: string): Promise<void> => {
    const { data } = await axiosInstance.delete<unknown>(`/admin/notices/${noticeId}`);
    normalizeVoidResponse(data);
  },

  listNoticeCategories: async (params: NoticeCategoryListParams): Promise<PageResponse<NoticeCategory>> => {
    const { data } = await axiosInstance.get<unknown>("/admin/notice-categories", {
      params: {
        ...toPageParams(params),
        isActive: params.isActive || undefined
      }
    });
    return normalizeResponse<PageResponse<NoticeCategory>>(data);
  },

  createNoticeCategory: async (request: NoticeCategoryCreateRequest): Promise<NoticeCategory> => {
    const { data } = await axiosInstance.post<unknown>("/admin/notice-categories", request);
    return normalizeResponse<NoticeCategory>(data);
  },

  updateNoticeCategory: async (
    categoryId: number,
    request: NoticeCategoryUpdateRequest
  ): Promise<NoticeCategory> => {
    const { data } = await axiosInstance.put<unknown>(`/admin/notice-categories/${categoryId}`, request);
    return normalizeResponse<NoticeCategory>(data);
  },

  updateNoticeCategoryDisplayOrder: async (
    request: NoticeCategoryDisplayOrderRequest
  ): Promise<Array<NoticeCategory>> => {
    const { data } = await axiosInstance.put<unknown>("/admin/notice-categories/display-order", request);
    return normalizeResponse<Array<NoticeCategory>>(data);
  },

  deleteNoticeCategory: async (categoryId: number): Promise<void> => {
    const { data } = await axiosInstance.delete<unknown>(`/admin/notice-categories/${categoryId}`);
    normalizeVoidResponse(data);
  },

  listSupportInquiries: async (params: ListParams): Promise<PageResponse<SupportInquiry>> => {
    const { data } = await axiosInstance.get<unknown>("/admin/support-inquiries", {
      params: toPageParams(params)
    });
    return normalizeResponse<PageResponse<SupportInquiry>>(data);
  },

  getSupportInquiry: async (inquiryId: number): Promise<SupportInquiry> => {
    const { data } = await axiosInstance.get<unknown>(`/admin/support-inquiries/${inquiryId}`);
    return normalizeResponse<SupportInquiry>(data);
  },

  answerSupportInquiry: async (
    inquiryId: number,
    request: SupportInquiryAnswerRequest
  ): Promise<SupportInquiry> => {
    const { data } = await axiosInstance.patch<unknown>(`/admin/support-inquiries/${inquiryId}/answer`, request);
    return normalizeResponse<SupportInquiry>(data);
  }
};
