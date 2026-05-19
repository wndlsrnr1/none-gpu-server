import { Link, useParams } from "react-router-dom";
import { DragScrollArea } from "../../../components/DragScrollArea";
import { OrderStatusBadge } from "../../../components/StatusBadge";
import { formatDateTime, formatMoney } from "../../../constants";
import { useAdminOrder } from "../../../hooks/useAdminOrders";
import { OrderItem } from "../../../types";

export function OrderDetailPage(): JSX.Element {
  const { orderId } = useParams();
  const numericOrderId = Number(orderId);
  const orderQuery = useAdminOrder(numericOrderId);
  const order = orderQuery.data;

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">주문자와 주문 상품 확인</p>
          <h1>주문 상세</h1>
        </div>
        <Link className="ghost-button" to="/orders">목록으로</Link>
      </header>
      {orderQuery.isLoading ? <div className="content-card">주문을 불러오고 있습니다.</div> : null}
      {order ? (
        <>
          <section className="detail-grid">
            <article className="content-card">
              <h2>주문 요약</h2>
              <dl className="detail-list">
                <dt>주문 번호</dt><dd>#{order.id}</dd>
                <dt>총 결제 금액</dt><dd>{formatMoney(order.totalPrice)}</dd>
                <dt>주문 상태</dt><dd><OrderStatusBadge status={order.status} /></dd>
                <dt>생성일</dt><dd>{formatDateTime(order.createdAt)}</dd>
                <dt>수정일</dt><dd>{formatDateTime(order.updatedAt)}</dd>
              </dl>
            </article>
            <article className="content-card">
              <h2>주문자 정보</h2>
              <dl className="detail-list">
                <dt>사용자 ID</dt><dd>{order.userId}</dd>
                <dt>이메일</dt><dd>{order.userEmail}</dd>
                <dt>사용자명</dt><dd>{order.username}</dd>
              </dl>
            </article>
          </section>
          <section className="content-card">
            <h2>주문 상품</h2>
            <DragScrollArea className="table-scroll">
              <table>
                <thead>
                  <tr>
                    <th>주문 항목 ID</th>
                    <th>상품 ID</th>
                    <th>상품명</th>
                    <th>수량</th>
                    <th>개별 가격</th>
                  </tr>
                </thead>
                <tbody>
                  {order.orderItems.map((item: OrderItem): JSX.Element => (
                    <tr key={item.id}>
                      <td>{item.id}</td>
                      <td>{item.productId}</td>
                      <td>{item.productName}</td>
                      <td>{item.quantity}</td>
                      <td>{formatMoney(item.price)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </DragScrollArea>
          </section>
        </>
      ) : null}
    </section>
  );
}
