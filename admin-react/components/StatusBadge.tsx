import { CircleCheck, CircleSlash, ShieldCheck, UserRound } from "lucide-react";
import type { ReactNode } from "react";
import { AdminUserType, OrderStatus, ResourceType, SupportInquiryStatus } from "../types";
import { ORDER_STATUS_LABELS, RESOURCE_TYPE_LABELS, SUPPORT_STATUS_LABELS, USER_TYPE_LABELS } from "../constants";

type BadgeTone = "blue" | "green" | "gray" | "red" | "yellow" | "purple";
type UserStatusIconTone = "admin" | "user" | "active" | "suspended";

interface StatusBadgeProps {
  label: string;
  tone?: BadgeTone;
}

interface UserStatusIconProps {
  children: ReactNode;
  label: string;
  tone: UserStatusIconTone;
}

const ORDER_TONES: Record<OrderStatus, BadgeTone> = {
  PENDING: "yellow",
  PAID: "blue",
  FULFILLED: "green",
  CANCELLED: "gray",
  FAILED: "red"
};

function UserStatusIcon({ children, label, tone }: UserStatusIconProps): JSX.Element {
  return (
    <span aria-label={label} className={`status-icon status-icon-${tone}`} title={label}>
      {children}
      <span className="visually-hidden">{label}</span>
    </span>
  );
}

export function StatusBadge({ label, tone = "gray" }: StatusBadgeProps): JSX.Element {
  return <span className={`badge badge-${tone}`}>{label}</span>;
}

export function OrderStatusBadge({ status }: { status: OrderStatus }): JSX.Element {
  return <StatusBadge label={ORDER_STATUS_LABELS[status]} tone={ORDER_TONES[status]} />;
}

export function ResourceTypeBadge({ resourceType }: { resourceType: ResourceType }): JSX.Element {
  return <StatusBadge label={RESOURCE_TYPE_LABELS[resourceType]} tone={resourceType === "CREDIT" ? "blue" : "purple"} />;
}

export function UserTypeBadge({ userType }: { userType: AdminUserType }): JSX.Element {
  return <StatusBadge label={USER_TYPE_LABELS[userType]} tone={userType === "ADMIN" ? "purple" : "gray"} />;
}

export function UserTypeIcon({ userType }: { userType: AdminUserType }): JSX.Element {
  if (userType === "ADMIN") {
    return (
      <UserStatusIcon label={USER_TYPE_LABELS.ADMIN} tone="admin">
        <ShieldCheck aria-hidden="true" size={16} />
      </UserStatusIcon>
    );
  }

  return (
    <UserStatusIcon label={USER_TYPE_LABELS.USER} tone="user">
      <UserRound aria-hidden="true" size={16} />
    </UserStatusIcon>
  );
}

export function ActiveBadge({ active }: { active: boolean }): JSX.Element {
  return <StatusBadge label={active ? "활성" : "정지"} tone={active ? "green" : "red"} />;
}

export function AccountStateIcon({ active }: { active: boolean }): JSX.Element {
  if (active) {
    return (
      <UserStatusIcon label="활성" tone="active">
        <CircleCheck aria-hidden="true" size={16} />
      </UserStatusIcon>
    );
  }

  return (
    <UserStatusIcon label="정지" tone="suspended">
      <CircleSlash aria-hidden="true" size={16} />
    </UserStatusIcon>
  );
}

export function SupportStatusBadge({ status }: { status: SupportInquiryStatus }): JSX.Element {
  return <StatusBadge label={SUPPORT_STATUS_LABELS[status]} tone={status === "ANSWERED" ? "green" : "yellow"} />;
}
