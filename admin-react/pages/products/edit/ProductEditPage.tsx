import { Link, useParams } from "react-router-dom";
import { ProductForm } from "../components/ProductForm";

export function ProductEditPage(): JSX.Element {
  const { productId } = useParams();
  const numericProductId = Number(productId);
  const validProductId = Number.isFinite(numericProductId) ? numericProductId : null;

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">상품명, 수량, 가격, 타입</p>
          <h1>상품 수정</h1>
        </div>
        <Link className="ghost-button" to="/products">목록으로</Link>
      </header>
      <section className="content-card narrow-card">
        <ProductForm mode="edit" productId={validProductId} />
      </section>
    </section>
  );
}
