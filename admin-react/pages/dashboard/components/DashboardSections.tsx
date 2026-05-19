import {
  AlertTriangle,
  CircleDollarSign,
  Clock3,
  Inbox,
  Server,
  TrendingUp,
  Users
} from "lucide-react";
import type { ReactNode } from "react";
import { Link } from "react-router-dom";
import { EmptyState } from "../../../components/EmptyState";
import { OrderStatusBadge, StatusBadge, SupportStatusBadge } from "../../../components/StatusBadge";
import {
  AdminCreditOverview,
  AdminFailedOrderItem,
  AdminFailedProcessingJobItem,
  AdminMinutesOverview,
  AdminOrderOverview,
  AdminOrderTrendPoint,
  AdminPendingInquiryItem,
  AdminRecentInquiryItem,
  AdminRecentOrderItem,
  AdminSupportOverview,
  AdminUserOverview,
  AdminUserTrendPoint,
  AdminVendorAlertItem,
  AdminWalletAlertItem
} from "../../../types";
import { AdminTrendLineChart } from "./AdminTrendLineChart";

interface MetricCardProps {
  title: string;
  value: string;
  detail: string;
  icon: ReactNode;
  tone: "blue" | "green" | "orange" | "purple";
}

interface QuerySectionState {
  isLoading: boolean;
  isError: boolean;
}

function toNumber(value: number | string): number {
  return Number(value);
}

export function formatNumber(value: number | string): string {
  return new Intl.NumberFormat("ko-KR").format(toNumber(value));
}

export function formatCurrency(value: number | string): string {
  return new Intl.NumberFormat("ko-KR", {
    style: "currency",
    currency: "KRW",
    maximumFractionDigits: 0
  }).format(toNumber(value));
}

function formatDateTime(value: string): string {
  return new Intl.DateTimeFormat("ko-KR", {
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit"
  }).format(new Date(value));
}

function MetricCard({ title, value, detail, icon, tone }: MetricCardProps): JSX.Element {
  return (
    <article className="metric-card dashboard-metric-card">
      <div>
        <p>{title}</p>
        <strong>{value}</strong>
        <span>{detail}</span>
      </div>
      <div className={`metric-icon metric-icon-${tone}`}>{icon}</div>
    </article>
  );
}

function MetricFallbackCard({ title, tone, icon, state }: Omit<MetricCardProps, "value" | "detail"> & {
  state: QuerySectionState;
}): JSX.Element {
  return (
    <MetricCard
      title={title}
      value="-"
      detail={state.isError ? "불러오기 실패" : "불러오는 중"}
      icon={icon}
      tone={tone}
    />
  );
}

function SectionError({ message }: { message: string }): JSX.Element {
  return (
    <article className="content-card dashboard-error">
      <p>{message}</p>
    </article>
  );
}

function SectionLoading({ message }: { message: string }): JSX.Element {
  return <div className="loading-row">{message}</div>;
}

function QueueEmpty({ message }: { message: string }): JSX.Element {
  return <p className="dashboard-empty-line">{message}</p>;
}

function PendingInquiryQueue({ inquiries }: { inquiries: Array<AdminPendingInquiryItem> }): JSX.Element {
  if (inquiries.length === 0) {
    return <QueueEmpty message="답변 대기 문의가 없습니다." />;
  }

  return (
    <ul className="dashboard-list">
      {inquiries.map((inquiry: AdminPendingInquiryItem): JSX.Element => (
        <li key={inquiry.id}>
          <Link to={`/support-inquiries/${inquiry.id}`}>
            <strong>{inquiry.title}</strong>
            <span>{inquiry.userEmail} · {formatDateTime(inquiry.createdAt)}</span>
          </Link>
        </li>
      ))}
    </ul>
  );
}

function FailedOrderQueue({ orders }: { orders: Array<AdminFailedOrderItem> }): JSX.Element {
  if (orders.length === 0) {
    return <QueueEmpty message="실패 또는 취소 주문이 없습니다." />;
  }

  return (
    <ul className="dashboard-list">
      {orders.map((order: AdminFailedOrderItem): JSX.Element => (
        <li key={order.id}>
          <Link to={`/orders/${order.id}`}>
            <strong>{order.userEmail}</strong>
            <span>{formatCurrency(order.totalPrice)} · {formatDateTime(order.updatedAt)}</span>
          </Link>
          <OrderStatusBadge status={order.status} />
        </li>
      ))}
    </ul>
  );
}

function FailedProcessingQueue({ jobs }: { jobs: Array<AdminFailedProcessingJobItem> }): JSX.Element {
  if (jobs.length === 0) {
    return <QueueEmpty message="실패한 처리 작업이 없습니다." />;
  }

  return (
    <ul className="dashboard-list">
      {jobs.map((job: AdminFailedProcessingJobItem): JSX.Element => {
        const content = (
          <>
            <strong>{job.userEmail ?? "사용자 정보 없음"}</strong>
            <span>{job.username ?? "이름 정보 없음"} · {job.companyName ?? "회사 정보 없음"} · 세션 {job.sessionId} · {formatDateTime(job.updatedAt)}</span>
            <span>{job.errorMessage ?? "오류 메시지 없음"}</span>
          </>
        );

        return (
          <li key={job.id}>
            {job.userId ? <Link to={`/users/${job.userId}`}>{content}</Link> : <div>{content}</div>}
            <StatusBadge label={job.status} tone="red" />
          </li>
        );
      })}
    </ul>
  );
}

function VendorAlerts({ alerts }: { alerts: Array<AdminVendorAlertItem> }): JSX.Element {
  if (alerts.length === 0) {
    return <QueueEmpty message="비활성 벤더 경고가 없습니다." />;
  }

  return (
    <ul className="dashboard-list">
      {alerts.map((alert: AdminVendorAlertItem): JSX.Element => (
        <li key={alert.id}>
          <Link to="/vendors">
            <strong>{alert.vendorName}</strong>
            <span>{alert.configAlias} · {formatDateTime(alert.updatedAt)}</span>
          </Link>
          <StatusBadge label={alert.active ? "활성" : "비활성"} tone={alert.active ? "green" : "red"} />
        </li>
      ))}
    </ul>
  );
}

function WalletAlerts({ alerts }: { alerts: Array<AdminWalletAlertItem> }): JSX.Element {
  if (alerts.length === 0) {
    return <QueueEmpty message="크레딧/스토리지 경고가 없습니다." />;
  }

  return (
    <ul className="dashboard-list">
      {alerts.map((alert: AdminWalletAlertItem): JSX.Element => (
        <li key={`${alert.companyId}-${alert.reason}`}>
          <Link to="/credits">
            <strong>{alert.companyName}</strong>
            <span>크레딧 {formatNumber(alert.creditBalance)} · 저장 {formatNumber(alert.storageBytes)}B</span>
          </Link>
          <StatusBadge label={alert.reason === "LOW_CREDIT" ? "크레딧 부족" : "스토리지 만료 임박"} tone="yellow" />
        </li>
      ))}
    </ul>
  );
}

function RecentOrders({ orders }: { orders: Array<AdminRecentOrderItem> }): JSX.Element {
  if (orders.length === 0) {
    return <EmptyState message="최근 주문이 없습니다." />;
  }

  return (
    <ul className="dashboard-list">
      {orders.map((order: AdminRecentOrderItem): JSX.Element => (
        <li key={order.id}>
          <Link to={`/orders/${order.id}`}>
            <strong>{order.userEmail}</strong>
            <span>{formatCurrency(order.totalPrice)} · {formatDateTime(order.createdAt)}</span>
          </Link>
          <OrderStatusBadge status={order.status} />
        </li>
      ))}
    </ul>
  );
}

function RecentInquiries({ inquiries }: { inquiries: Array<AdminRecentInquiryItem> }): JSX.Element {
  if (inquiries.length === 0) {
    return <EmptyState message="최근 문의가 없습니다." />;
  }

  return (
    <ul className="dashboard-list">
      {inquiries.map((inquiry: AdminRecentInquiryItem): JSX.Element => (
        <li key={inquiry.id}>
          <Link to={`/support-inquiries/${inquiry.id}`}>
            <strong>{inquiry.title}</strong>
            <span>{inquiry.userEmail} · {formatDateTime(inquiry.createdAt)}</span>
          </Link>
          <SupportStatusBadge status={inquiry.status} />
        </li>
      ))}
    </ul>
  );
}

function orderTrendPoints(points: Array<AdminOrderTrendPoint>): Array<{ date: string; value: number }> {
  return points.map((point: AdminOrderTrendPoint): { date: string; value: number } => ({
    date: point.date,
    value: toNumber(point.paidRevenue)
  }));
}

function userTrendPoints(points: Array<AdminUserTrendPoint>): Array<{ date: string; value: number }> {
  return points.map((point: AdminUserTrendPoint): { date: string; value: number } => ({
    date: point.date,
    value: point.newUserCount
  }));
}

export function DashboardMetrics({
  orderOverview,
  userOverview,
  supportOverview,
  minutesOverview,
  orderState,
  userState,
  supportState,
  minutesState
}: {
  orderOverview?: AdminOrderOverview;
  userOverview?: AdminUserOverview;
  supportOverview?: AdminSupportOverview;
  minutesOverview?: AdminMinutesOverview;
  orderState: QuerySectionState;
  userState: QuerySectionState;
  supportState: QuerySectionState;
  minutesState: QuerySectionState;
}): JSX.Element {
  return (
    <section className="metric-grid">
      {orderOverview ? (
        <MetricCard
          title="오늘 매출"
          value={formatCurrency(orderOverview.today.paidRevenue)}
          detail={`${formatNumber(orderOverview.today.orderCount)}건 주문`}
          icon={<CircleDollarSign size={28} aria-hidden="true" />}
          tone="blue"
        />
      ) : (
        <MetricFallbackCard title="오늘 매출" icon={<CircleDollarSign size={28} aria-hidden="true" />} tone="blue" state={orderState} />
      )}
      {userOverview ? (
        <MetricCard
          title="신규 사용자"
          value={`${formatNumber(userOverview.newUserCount)}명`}
          detail={`정지 계정 ${formatNumber(userOverview.suspendedUserCount)}명`}
          icon={<Users size={28} aria-hidden="true" />}
          tone="green"
        />
      ) : (
        <MetricFallbackCard title="신규 사용자" icon={<Users size={28} aria-hidden="true" />} tone="green" state={userState} />
      )}
      {supportOverview ? (
        <MetricCard
          title="대기 문의"
          value={`${formatNumber(supportOverview.pendingInquiryCount)}건`}
          detail="답변 대기 중"
          icon={<Inbox size={28} aria-hidden="true" />}
          tone="purple"
        />
      ) : (
        <MetricFallbackCard title="대기 문의" icon={<Inbox size={28} aria-hidden="true" />} tone="purple" state={supportState} />
      )}
      {minutesOverview ? (
        <MetricCard
          title="처리 실패"
          value={`${formatNumber(minutesOverview.failedProcessingCount)}건`}
          detail="STT/회의록 작업"
          icon={<AlertTriangle size={28} aria-hidden="true" />}
          tone="orange"
        />
      ) : (
        <MetricFallbackCard title="처리 실패" icon={<AlertTriangle size={28} aria-hidden="true" />} tone="orange" state={minutesState} />
      )}
    </section>
  );
}

export function DashboardTrends({
  orderOverview,
  userOverview,
  orderState,
  userState
}: {
  orderOverview?: AdminOrderOverview;
  userOverview?: AdminUserOverview;
  orderState: QuerySectionState;
  userState: QuerySectionState;
}): JSX.Element {
  return (
    <section className="dashboard-grid">
      {orderOverview ? (
        <AdminTrendLineChart
          title="30일 주문/매출 추이"
          points={orderTrendPoints(orderOverview.trends)}
          summary={`오늘 주문 ${formatNumber(orderOverview.today.orderCount)}건`}
          valueFormatter={formatCurrency}
          emptyMessage="주문/매출 추이 데이터가 없습니다."
          tone="blue"
          testId="admin-trend-chart-order-revenue"
        />
      ) : orderState.isError ? (
        <SectionError message="주문/매출 추이를 불러오지 못했습니다." />
      ) : (
        <SectionLoading message="주문/매출 추이를 불러오고 있습니다." />
      )}
      {userOverview ? (
        <AdminTrendLineChart
          title="30일 사용자 증가 추이"
          points={userTrendPoints(userOverview.trends)}
          summary={`오늘 신규 ${formatNumber(userOverview.newUserCount)}명`}
          valueFormatter={(value: number): string => `${formatNumber(value)}명`}
          emptyMessage="사용자 증가 추이 데이터가 없습니다."
          tone="green"
          testId="admin-trend-chart-user-growth"
        />
      ) : userState.isError ? (
        <SectionError message="사용자 증가 추이를 불러오지 못했습니다." />
      ) : (
        <SectionLoading message="사용자 증가 추이를 불러오고 있습니다." />
      )}
    </section>
  );
}

export function DashboardOperations({
  orderOverview,
  supportOverview,
  minutesOverview,
  creditOverview
}: {
  orderOverview?: AdminOrderOverview;
  supportOverview?: AdminSupportOverview;
  minutesOverview?: AdminMinutesOverview;
  creditOverview?: AdminCreditOverview;
}): JSX.Element {
  return (
    <section className="dashboard-grid">
      <article className="content-card dashboard-queue-card">
        <div className="dashboard-section-header">
          <div>
            <h2>운영 작업 큐</h2>
            <p>오늘 바로 확인해야 할 항목입니다.</p>
          </div>
          <Clock3 size={22} aria-hidden="true" />
        </div>
        <h3>답변 대기 문의</h3>
        {supportOverview ? <PendingInquiryQueue inquiries={supportOverview.pendingInquiries} /> : <QueueEmpty message="문의 데이터를 불러오는 중입니다." />}
        <h3>실패 주문</h3>
        {orderOverview ? <FailedOrderQueue orders={orderOverview.failedOrders} /> : <QueueEmpty message="주문 데이터를 불러오는 중입니다." />}
        <h3>실패 처리 작업</h3>
        {minutesOverview ? <FailedProcessingQueue jobs={minutesOverview.failedProcessingJobs} /> : <QueueEmpty message="처리 작업 데이터를 불러오는 중입니다." />}
      </article>

      <article className="content-card dashboard-queue-card">
        <div className="dashboard-section-header">
          <div>
            <h2>시스템/벤더 상태</h2>
            <p>
              활성 벤더 {formatNumber(minutesOverview?.activeVendorCount ?? 0)} /
              전체 {formatNumber(minutesOverview?.totalVendorCount ?? 0)}
            </p>
          </div>
          <Server size={22} aria-hidden="true" />
        </div>
        <h3>벤더 경고</h3>
        {minutesOverview ? <VendorAlerts alerts={minutesOverview.vendorAlerts} /> : <QueueEmpty message="벤더 데이터를 불러오는 중입니다." />}
        <h3>크레딧/스토리지 경고</h3>
        {creditOverview ? <WalletAlerts alerts={creditOverview.walletAlerts} /> : <QueueEmpty message="크레딧 데이터를 불러오는 중입니다." />}
      </article>
    </section>
  );
}

export function DashboardRecent({
  orderOverview,
  supportOverview
}: {
  orderOverview?: AdminOrderOverview;
  supportOverview?: AdminSupportOverview;
}): JSX.Element {
  return (
    <section className="dashboard-grid">
      <article className="content-card">
        <div className="dashboard-section-header">
          <div>
            <h2>최근 주문</h2>
            <p>최근 생성된 주문입니다.</p>
          </div>
          <TrendingUp size={22} aria-hidden="true" />
        </div>
        {orderOverview ? <RecentOrders orders={orderOverview.recentOrders} /> : <EmptyState message="최근 주문을 불러오는 중입니다." />}
      </article>

      <article className="content-card">
        <div className="dashboard-section-header">
          <div>
            <h2>최근 문의</h2>
            <p>최근 접수된 1:1 문의입니다.</p>
          </div>
          <Inbox size={22} aria-hidden="true" />
        </div>
        {supportOverview ? <RecentInquiries inquiries={supportOverview.recentInquiries} /> : <EmptyState message="최근 문의를 불러오는 중입니다." />}
      </article>
    </section>
  );
}
