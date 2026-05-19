import { ChangeEvent, FormEvent, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { ClickableTableRow } from "../../components/ClickableTableRow";
import { DragScrollArea } from "../../components/DragScrollArea";
import { Modal } from "../../components/Modal";
import { Pagination } from "../../components/Pagination";
import { OrderStatusBadge } from "../../components/StatusBadge";
import { EmptyState } from "../../components/EmptyState";
import { formatDateTime, formatMoney, ORDER_STATUS_LABELS, PAGE_SIZE } from "../../constants";
import { useAdminOrders, useUpdateOrderStatus } from "../../hooks/useAdminOrders";
import { AdminOrder, OrderStatus } from "../../types";

export function OrdersPage(): JSX.Element {
  const navigate = useNavigate();
  const [keyword, setKeyword] = useState("");
  const [status, setStatus] = useState<OrderStatus | "">("");
  const [page, setPage] = useState(0);
  const [selectedOrder, setSelectedOrder] = useState<AdminOrder | null>(null);
  const [nextStatus, setNextStatus] = useState<OrderStatus>("PAID");
  const ordersQuery = useAdminOrders({ keyword, status, page, size: PAGE_SIZE });
  const updateStatus = useUpdateOrderStatus();
  const orders = ordersQuery.data?.results ?? [];
  const count = ordersQuery.data?.count ?? 0;

  const statusOptions = useMemo<Array<OrderStatus>>(() => (
    ["PENDING", "PAID", "FULFILLED", "CANCELLED", "FAILED"]
  ), []);

  const openStatusModal = (order: AdminOrder): void => {
    setSelectedOrder(order);
    setNextStatus(order.status);
  };

  const openOrderDetail = (order: AdminOrder): void => {
    navigate(`/orders/${order.id}`);
  };

  const handleStatusSubmit = async (event: FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();

    if (!selectedOrder) {
      return;
    }

    await updateStatus.mutateAsync({ orderId: selectedOrder.id, status: nextStatus });
    setSelectedOrder(null);
  };

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">상태 필터와 주문 상품 요약</p>
          <h1>주문 목록</h1>
        </div>
      </header>
      <section className="content-card">
        <div className="toolbar">
          <label className="search-field">
            주문 검색
            <input
              placeholder="주문 번호, 사용자 이메일"
              type="search"
              value={keyword}
              onChange={(event): void => {
                setKeyword(event.target.value);
                setPage(0);
              }}
            />
          </label>
          <label className="select-field">
            주문 상태
            <select
              value={status}
              onChange={(event: ChangeEvent<HTMLSelectElement>): void => {
                setStatus(event.target.value as OrderStatus | "");
                setPage(0);
              }}
            >
              <option value="">전체</option>
              {statusOptions.map((option: OrderStatus): JSX.Element => (
                <option key={option} value={option}>{ORDER_STATUS_LABELS[option]}</option>
              ))}
            </select>
          </label>
        </div>
        {ordersQuery.isLoading ? <div className="loading-row">주문을 불러오고 있습니다.</div> : null}
        {!ordersQuery.isLoading && orders.length === 0 ? <EmptyState message="표시할 주문이 없습니다." /> : null}
        {orders.length > 0 ? (
          <DragScrollArea className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>주문 번호</th>
                  <th>주문자</th>
                  <th>총 결제 금액</th>
                  <th>주문 상태</th>
                  <th>주문 상품 요약</th>
                  <th>생성일</th>
                  <th>수정일</th>
                  <th>작업</th>
                </tr>
              </thead>
              <tbody>
                {orders.map((order: AdminOrder): JSX.Element => (
                  <ClickableTableRow key={order.id} onActivate={(): void => openOrderDetail(order)}>
                    <td>#{order.id}</td>
                    <td>
                      <strong>{order.username}</strong>
                      <span>{order.userEmail}</span>
                    </td>
                    <td>{formatMoney(order.totalPrice)}</td>
                    <td><OrderStatusBadge status={order.status} /></td>
                    <td>{order.orderItems[0]?.productName ?? "상품 없음"} · {order.orderItems.length}개</td>
                    <td>{formatDateTime(order.createdAt)}</td>
                    <td>{formatDateTime(order.updatedAt)}</td>
                    <td className="action-cell">
                      <div className="table-actions">
                        <button className="secondary-button compact" type="button" onClick={(): void => openStatusModal(order)}>
                          상태 변경
                        </button>
                      </div>
                    </td>
                  </ClickableTableRow>
                ))}
              </tbody>
            </table>
          </DragScrollArea>
        ) : null}
        <Pagination count={count} page={page} pageSize={PAGE_SIZE} onPageChange={setPage} />
      </section>
      {selectedOrder ? (
        <Modal
          title="주문 상태 변경"
          onClose={(): void => setSelectedOrder(null)}
          footer={(
            <>
              <button className="ghost-button" type="button" onClick={(): void => setSelectedOrder(null)}>취소</button>
              <button className="primary-button" form="order-status-form" type="submit">
                상태 저장
              </button>
            </>
          )}
        >
          <form className="form-stack" id="order-status-form" onSubmit={handleStatusSubmit}>
            <div className="summary-box">
              <span>주문 번호 #{selectedOrder.id}</span>
              <strong>현재 상태: {ORDER_STATUS_LABELS[selectedOrder.status]}</strong>
            </div>
            <label>
              변경할 상태
              <select value={nextStatus} onChange={(event): void => setNextStatus(event.target.value as OrderStatus)}>
                {statusOptions.map((option: OrderStatus): JSX.Element => (
                  <option key={option} value={option}>{ORDER_STATUS_LABELS[option]}</option>
                ))}
              </select>
            </label>
          </form>
        </Modal>
      ) : null}
    </section>
  );
}
