export type AdminUserType = "ADMIN" | "USER";
export type NoticeAudience = "ALL" | "USER" | "ADMIN";
export type OrderStatus = "PENDING" | "PAID" | "FULFILLED" | "CANCELLED" | "FAILED";
export type ResourceType = "CREDIT" | "STORAGE_BYTE";
export type SupportInquiryStatus = "PENDING" | "ANSWERED";
export type MinutesAsyncJobStatus = "PENDING" | "RUNNING" | "SUCCEEDED" | "FAILED" | "CANCELLED";

export interface RestResponse<T> {
  errorCode: string | null;
  errorMessage: string | null;
  body: T;
}

export interface PageResponse<T> {
  count: number;
  next: string | null;
  previous: string | null;
  results: Array<T>;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  accessToken: string;
  refreshToken: string;
}

export interface AdminProfile {
  id: number;
  email: string;
  username: string;
  type: AdminUserType;
  isActive: boolean;
}

export interface OrderItem {
  id: number;
  productId: number;
  productName: string;
  quantity: number;
  price: number | string;
}

export interface AdminOrder {
  id: number;
  userId: number;
  userEmail: string;
  username: string;
  totalPrice: number | string;
  orderItems: Array<OrderItem>;
  status: OrderStatus;
  createdAt: string;
  updatedAt: string;
}

export interface Product {
  id: number;
  name: string;
  amount: number | string;
  price: number | string;
  resourceType: ResourceType;
  createdAt: string;
  updatedAt: string;
}

export interface ProductFormValues {
  name: string;
  amount: string;
  price: string;
  resourceType: ResourceType;
}

export interface UserListItem {
  id: number;
  email: string;
  username: string;
  type: AdminUserType;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface UserDetail extends UserListItem {
  phoneNumber: string | null;
  termsOfService: boolean | null;
  privacyPolicy: boolean | null;
  over14: boolean | null;
  marketingOptIn: boolean | null;
}

export interface AdminUserCreateRequest {
  email: string;
  username: string;
  password: string;
}

export interface AdminCreditAccount {
  userId: number;
  email: string;
  username: string;
  companyId: number | null;
  companyName: string | null;
  creditBalance: number | string;
  storageBytes: number | string;
  storageExpiresAt: string | null;
  walletUpdatedAt: string | null;
}

export interface AdminCreditLog {
  id: number;
  transactionType: "PURCHASE" | "USAGE_CREDIT" | "USAGE_STORAGE" | "ADMIN_CREDIT" | "ADMIN_DEBIT" | "EXPIRATION";
  resourceType: ResourceType;
  amount: number | string;
  orderId: number | null;
  description: string | null;
  createdAt: string;
}

export interface AdminOrderOverview {
  generatedAt: string;
  today: AdminOrderTodayMetrics;
  trends: Array<AdminOrderTrendPoint>;
  failedOrders: Array<AdminFailedOrderItem>;
  recentOrders: Array<AdminRecentOrderItem>;
}

export interface AdminOrderTodayMetrics {
  orderCount: number;
  paidRevenue: number | string;
}

export interface AdminOrderTrendPoint {
  date: string;
  orderCount: number;
  paidRevenue: number | string;
  failedOrCancelledCount: number;
}

export interface AdminFailedOrderItem {
  id: number;
  userEmail: string;
  totalPrice: number | string;
  status: OrderStatus;
  updatedAt: string;
}

export interface AdminRecentOrderItem {
  id: number;
  userEmail: string;
  totalPrice: number | string;
  status: OrderStatus;
  createdAt: string;
}

export interface AdminUserOverview {
  generatedAt: string;
  newUserCount: number;
  suspendedUserCount: number;
  trends: Array<AdminUserTrendPoint>;
}

export interface AdminUserTrendPoint {
  date: string;
  newUserCount: number;
}

export interface AdminSupportOverview {
  generatedAt: string;
  pendingInquiryCount: number;
  trends: Array<AdminInquiryTrendPoint>;
  pendingInquiries: Array<AdminPendingInquiryItem>;
  recentInquiries: Array<AdminRecentInquiryItem>;
}

export interface AdminInquiryTrendPoint {
  date: string;
  createdCount: number;
  answeredCount: number;
}

export interface AdminPendingInquiryItem {
  id: number;
  title: string;
  userEmail: string;
  createdAt: string;
}

export interface AdminRecentInquiryItem {
  id: number;
  title: string;
  userEmail: string;
  status: SupportInquiryStatus;
  createdAt: string;
}

export interface AdminMinutesOverview {
  generatedAt: string;
  failedProcessingCount: number;
  activeVendorCount: number;
  totalVendorCount: number;
  trends: Array<AdminProcessingTrendPoint>;
  failedProcessingJobs: Array<AdminFailedProcessingJobItem>;
  vendorAlerts: Array<AdminVendorAlertItem>;
}

export interface AdminProcessingTrendPoint {
  date: string;
  succeededCount: number;
  failedCount: number;
}

export interface AdminFailedProcessingJobItem {
  id: number;
  sessionId: number;
  userId: number | null;
  userEmail: string | null;
  username: string | null;
  companyId: number | null;
  companyName: string | null;
  status: MinutesAsyncJobStatus;
  sttStatus: MinutesAsyncJobStatus;
  minutesStatus: MinutesAsyncJobStatus;
  errorMessage: string | null;
  updatedAt: string;
}

export interface AdminVendorAlertItem {
  id: number;
  vendorName: string;
  configAlias: string;
  active: boolean;
  updatedAt: string;
}

export interface AdminCreditOverview {
  generatedAt: string;
  lowCreditWalletCount: number;
  storageExpiringWalletCount: number;
  trends: Array<AdminCreditTrendPoint>;
  walletAlerts: Array<AdminWalletAlertItem>;
}

export interface AdminCreditTrendPoint {
  date: string;
  purchasedCredit: number | string;
  usedCredit: number | string;
  adminAdjustedCredit: number | string;
}

export interface AdminWalletAlertItem {
  companyId: number;
  companyName: string;
  creditBalance: number;
  storageBytes: number;
  storageExpiresAt: string | null;
  reason: "LOW_CREDIT" | "STORAGE_EXPIRING";
}

export interface AdminCreditAdjustmentRequest {
  amount: string;
  description: string;
}

export interface AdminStorageAdjustmentRequest {
  amountBytes: string;
  expiresAt: string | null;
  description: string;
}

export interface VendorConfig {
  id: number;
  vendorName: string;
  configAlias: string;
  baseUrl: string;
  apiKey: string;
  adminKey: string | null;
  projectId: string | null;
  organizationId: string | null;
  modelName: string | null;
  config: Record<string, unknown> | null;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface VendorConfigCreateRequest {
  vendorName: string;
  configAlias: string;
  baseUrl: string;
  apiKey: string;
  adminKey: string | null;
  projectId: string | null;
  organizationId: string | null;
  modelName: string | null;
  config: Record<string, unknown> | null;
  isActive: boolean;
}

export type VendorConfigUpdateRequest = Omit<VendorConfigCreateRequest, "configAlias">;

export interface Notice {
  id: string;
  title: string;
  summary: string;
  content: Array<string>;
  category: string | null;
  categoryId: number | null;
  categoryLabel: string | null;
  audience: NoticeAudience;
  isPinned: boolean;
  isNew: boolean;
  publishedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface NoticeFormValues {
  title: string;
  summary: string;
  content: string;
  category: string;
  categoryId: string;
  audience: NoticeAudience;
  isPinned: boolean;
  isNew: boolean;
  publishedAt: string;
}

export interface NoticeCreateRequest {
  title: string;
  summary: string;
  content: Array<string>;
  categoryId: number | null;
  category: string | null;
  audience: NoticeAudience;
  isPinned: boolean;
  isNew: boolean;
  publishedAt: string | null;
}

export interface NoticeUpdateRequest {
  title: string;
  summary: string;
  content: Array<string>;
  categoryId: number | null;
  category: string | null;
  audience: NoticeAudience;
  isPinned: boolean;
  isNew: boolean;
  publishedAt: string | null;
}

export interface NoticeCategory {
  id: number;
  code: string;
  label: string;
  displayOrder: number;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface NoticeCategoryCreateRequest {
  code: string;
  label: string;
  isActive: boolean;
}

export interface NoticeCategoryUpdateRequest {
  label: string;
  isActive: boolean;
}

export interface NoticeCategoryDisplayOrderRequest {
  categoryIds: Array<number>;
}

export interface SupportInquiry {
  id: number;
  userId: number;
  userEmail: string;
  title: string;
  content: string;
  createdAt: string;
  status: SupportInquiryStatus;
  answer: string | null;
  answeredByUserId: number | null;
  answeredAt: string | null;
}

export interface SupportInquiryAnswerRequest {
  answer: string;
}

export interface ListParams {
  keyword?: string;
  page?: number;
  size?: number;
  sort?: string;
}

export interface OrderListParams extends ListParams {
  status?: OrderStatus | "";
}

export interface ProductListParams extends ListParams {
  resourceType?: ResourceType | "";
}

export interface UserListParams extends ListParams {
  type?: AdminUserType | "";
  isActive?: string;
  createdAtFrom?: string;
  createdAtTo?: string;
  updatedAtFrom?: string;
  updatedAtTo?: string;
}

export type AdminCreditListParams = ListParams;

export interface NoticeListParams extends ListParams {
  category?: string;
  audience?: NoticeAudience | "";
  isPinned?: string;
}

export interface NoticeCategoryListParams extends ListParams {
  isActive?: string;
}
