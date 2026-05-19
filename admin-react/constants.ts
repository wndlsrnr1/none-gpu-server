import { AdminUserType, NoticeAudience, OrderStatus, ResourceType, SupportInquiryStatus } from "./types";

export const ORDER_STATUS_LABELS: Record<OrderStatus, string> = {
  PENDING: "결제 대기",
  PAID: "결제 완료",
  FULFILLED: "처리 완료",
  CANCELLED: "취소",
  FAILED: "실패"
};

export const RESOURCE_TYPE_LABELS: Record<ResourceType, string> = {
  CREDIT: "크레딧",
  STORAGE_BYTE: "저장 용량"
};

export const PRODUCT_AMOUNT_UNIT_LABELS: Record<ResourceType, string> = {
  CREDIT: "분",
  STORAGE_BYTE: "bytes"
};

export const USER_TYPE_LABELS: Record<AdminUserType, string> = {
  ADMIN: "관리자",
  USER: "사용자"
};

export const NOTICE_AUDIENCE_LABELS: Record<NoticeAudience, string> = {
  ALL: "전체",
  USER: "사용자",
  ADMIN: "관리자"
};

export const SUPPORT_STATUS_LABELS: Record<SupportInquiryStatus, string> = {
  PENDING: "답변 대기",
  ANSWERED: "답변 완료"
};

export const PAGE_SIZE = 10;

export function formatDateTime(value: string | null | undefined): string {
  if (!value) {
    return "-";
  }

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat("ko-KR", {
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit"
  }).format(date);
}

export function formatMoney(value: number | string): string {
  const amount = typeof value === "number" ? value : Number(value);

  if (Number.isNaN(amount)) {
    return `${value}원`;
  }

  return `${amount.toLocaleString("ko-KR")}원`;
}

export function formatResourceAmount(type: ResourceType, value: number | string): string {
  if (type === "CREDIT") {
    return `${Number(value).toLocaleString("ko-KR")} 크레딧`;
  }

  const bytes = Number(value);

  if (Number.isNaN(bytes)) {
    return `${value} bytes`;
  }

  const gigabytes = bytes / 1024 / 1024 / 1024;

  if (gigabytes >= 1) {
    return `${gigabytes.toLocaleString("ko-KR", { maximumFractionDigits: 2 })} GB`;
  }

  const megabytes = bytes / 1024 / 1024;
  return `${megabytes.toLocaleString("ko-KR", { maximumFractionDigits: 2 })} MB`;
}

export function formatProductAmountPreview(type: ResourceType, value: string): string | null {
  const amount = Number(value);

  if (!value || Number.isNaN(amount) || amount <= 0) {
    return null;
  }

  if (type === "CREDIT") {
    if (amount < 60) {
      return `약 ${amount.toLocaleString("ko-KR", { maximumFractionDigits: 0 })}분`;
    }

    const hours = amount / 60;
    return `약 ${hours.toLocaleString("ko-KR", { maximumFractionDigits: 2 })}시간`;
  }

  return formatResourceAmount(type, amount);
}

export function agreementLabel(value: boolean | null): string {
  if (value === null) {
    return "미기록";
  }

  return value ? "동의함" : "동의하지 않음";
}
