import { ChangeEvent, useState } from "react";
import { Plus } from "lucide-react";
import { Link, useNavigate } from "react-router-dom";
import { ClickableTableRow } from "../../components/ClickableTableRow";
import { DragScrollArea } from "../../components/DragScrollArea";
import { EmptyState } from "../../components/EmptyState";
import { Modal } from "../../components/Modal";
import { Pagination } from "../../components/Pagination";
import { ResourceTypeBadge } from "../../components/StatusBadge";
import { formatDateTime, formatMoney, formatResourceAmount, PAGE_SIZE, RESOURCE_TYPE_LABELS } from "../../constants";
import { useAdminProducts, useDeleteProduct } from "../../hooks/useAdminProducts";
import { Product, ResourceType } from "../../types";

export function ProductsPage(): JSX.Element {
  const navigate = useNavigate();
  const [keyword, setKeyword] = useState("");
  const [resourceType, setResourceType] = useState<ResourceType | "">("");
  const [page, setPage] = useState(0);
  const [deleteTarget, setDeleteTarget] = useState<Product | null>(null);
  const productsQuery = useAdminProducts({ keyword, resourceType, page, size: PAGE_SIZE });
  const deleteProduct = useDeleteProduct();
  const products = productsQuery.data?.results ?? [];

  const handleDelete = async (): Promise<void> => {
    if (!deleteTarget) {
      return;
    }

    await deleteProduct.mutateAsync(deleteTarget.id);
    setDeleteTarget(null);
  };

  const openProductDetail = (product: Product): void => {
    navigate(`/products/${product.id}`);
  };

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">크레딧과 저장 용량 상품</p>
          <h1>상품 목록</h1>
        </div>
        <Link className="primary-button" to="/products/new">
          <Plus size={18} />
          상품 생성
        </Link>
      </header>
      <section className="content-card">
        <div className="toolbar">
          <label className="search-field">
            상품 검색
            <input
              placeholder="상품명"
              type="search"
              value={keyword}
              onChange={(event): void => {
                setKeyword(event.target.value);
                setPage(0);
              }}
            />
          </label>
          <label className="select-field">
            상품 타입
            <select
              value={resourceType}
              onChange={(event: ChangeEvent<HTMLSelectElement>): void => {
                setResourceType(event.target.value as ResourceType | "");
                setPage(0);
              }}
            >
              <option value="">전체</option>
              <option value="CREDIT">{RESOURCE_TYPE_LABELS.CREDIT}</option>
              <option value="STORAGE_BYTE">{RESOURCE_TYPE_LABELS.STORAGE_BYTE}</option>
            </select>
          </label>
        </div>
        {productsQuery.isLoading ? <div className="loading-row">상품을 불러오고 있습니다.</div> : null}
        {!productsQuery.isLoading && products.length === 0 ? <EmptyState message="등록된 상품이 없습니다." /> : null}
        {products.length > 0 ? (
          <DragScrollArea className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>상품 ID</th>
                  <th>상품명</th>
                  <th>수량</th>
                  <th>가격</th>
                  <th>상품 타입</th>
                  <th>생성일</th>
                  <th>수정일</th>
                  <th>작업</th>
                </tr>
              </thead>
              <tbody>
                {products.map((product: Product): JSX.Element => (
                  <ClickableTableRow
                    key={product.id}
                    onActivate={(): void => openProductDetail(product)}
                  >
                    <td>{product.id}</td>
                    <td><strong>{product.name}</strong></td>
                    <td>{formatResourceAmount(product.resourceType, product.amount)}</td>
                    <td>{formatMoney(product.price)}</td>
                    <td><ResourceTypeBadge resourceType={product.resourceType} /></td>
                    <td>{formatDateTime(product.createdAt)}</td>
                    <td>{formatDateTime(product.updatedAt)}</td>
                    <td className="action-cell">
                      <div className="table-actions">
                        <Link
                          className="secondary-button compact"
                          to={`/products/${product.id}/edit`}
                        >
                          수정
                        </Link>
                        <button
                          className="danger-button compact"
                          type="button"
                          onClick={(): void => {
                            setDeleteTarget(product);
                          }}
                        >
                          삭제
                        </button>
                      </div>
                    </td>
                  </ClickableTableRow>
                ))}
              </tbody>
            </table>
          </DragScrollArea>
        ) : null}
        <Pagination
          count={productsQuery.data?.count ?? 0}
          page={page}
          pageSize={PAGE_SIZE}
          onPageChange={setPage}
        />
      </section>
      {deleteTarget ? (
        <Modal
          title="상품 삭제 확인"
          onClose={(): void => setDeleteTarget(null)}
          footer={(
            <>
              <button className="ghost-button" type="button" onClick={(): void => setDeleteTarget(null)}>취소</button>
              <button className="danger-button" type="button" onClick={handleDelete}>삭제 확정</button>
            </>
          )}
        >
          <div className="summary-box">
            <span>{deleteTarget.name}</span>
            <strong>{RESOURCE_TYPE_LABELS[deleteTarget.resourceType]} · {formatMoney(deleteTarget.price)}</strong>
          </div>
          <p>이 상품을 삭제하시겠습니까?</p>
        </Modal>
      ) : null}
    </section>
  );
}
