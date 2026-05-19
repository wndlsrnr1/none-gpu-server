import { Link, useParams } from "react-router-dom";
import { ResourceTypeBadge } from "../../../components/StatusBadge";
import { formatDateTime, formatMoney, formatResourceAmount } from "../../../constants";
import { useAdminProduct } from "../../../hooks/useAdminProducts";

export function ProductDetailPage(): JSX.Element {
  const { productId } = useParams();
  const numericProductId = Number(productId);
  const productQuery = useAdminProduct(numericProductId);
  const product = productQuery.data;

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">상품 정보 확인</p>
          <h1>상품 상세</h1>
        </div>
        <div className="button-row">
          <Link className="ghost-button" to="/products">목록으로</Link>
          <Link className="primary-button" to={`/products/${numericProductId}/edit`}>수정</Link>
        </div>
      </header>
      {productQuery.isLoading ? <div className="content-card">상품을 불러오고 있습니다.</div> : null}
      {product ? (
        <section className="content-card narrow-card">
          <h2>{product.name}</h2>
          <dl className="detail-list">
            <dt>상품 ID</dt><dd>{product.id}</dd>
            <dt>수량</dt><dd>{formatResourceAmount(product.resourceType, product.amount)}</dd>
            <dt>가격</dt><dd>{formatMoney(product.price)}</dd>
            <dt>상품 타입</dt><dd><ResourceTypeBadge resourceType={product.resourceType} /></dd>
            <dt>생성일</dt><dd>{formatDateTime(product.createdAt)}</dd>
            <dt>수정일</dt><dd>{formatDateTime(product.updatedAt)}</dd>
          </dl>
        </section>
      ) : null}
    </section>
  );
}
