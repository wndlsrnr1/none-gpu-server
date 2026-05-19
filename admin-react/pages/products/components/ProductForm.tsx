import { FormEvent, useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { formatProductAmountPreview, PRODUCT_AMOUNT_UNIT_LABELS, RESOURCE_TYPE_LABELS } from "../../../constants";
import { useAdminProduct, useCreateProduct, useUpdateProduct } from "../../../hooks/useAdminProducts";
import { ProductFormValues, ResourceType } from "../../../types";

interface ProductFormProps {
  mode: "create" | "edit";
  productId: number | null;
}

const DEFAULT_VALUES: ProductFormValues = {
  name: "",
  amount: "1",
  price: "0",
  resourceType: "CREDIT"
};

export function ProductForm({ mode, productId }: ProductFormProps): JSX.Element {
  const isEditMode = mode === "edit";
  const targetProductId = isEditMode && productId !== null ? productId : Number.NaN;
  const navigate = useNavigate();
  const productQuery = useAdminProduct(targetProductId);
  const createProduct = useCreateProduct();
  const updateProduct = useUpdateProduct(targetProductId);
  const [values, setValues] = useState<ProductFormValues>(DEFAULT_VALUES);
  const amountUnitLabel = PRODUCT_AMOUNT_UNIT_LABELS[values.resourceType];
  const amountPreview = formatProductAmountPreview(values.resourceType, values.amount);

  useEffect((): void => {
    if (isEditMode && productQuery.data) {
      setValues({
        name: productQuery.data.name,
        amount: String(productQuery.data.amount),
        price: String(productQuery.data.price),
        resourceType: productQuery.data.resourceType
      });
    }
  }, [isEditMode, productQuery.data]);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();

    if (isEditMode && productId !== null) {
      await updateProduct.mutateAsync(values);
      navigate(`/products/${productId}`);
      return;
    }

    const product = await createProduct.mutateAsync(values);
    navigate(`/products/${product.id}`);
  };

  return (
    <form className="form-grid" onSubmit={handleSubmit}>
      <label className="full-span">
        상품명
        <input
          required
          value={values.name}
          onChange={(event): void => setValues((current): ProductFormValues => ({ ...current, name: event.target.value }))}
        />
      </label>
      <label className="form-field">
        <span className="field-heading">수량</span>
        <span className="input-with-unit">
          <input
            aria-label="수량"
            min="1"
            required
            type="number"
            value={values.amount}
            onChange={(event): void => setValues((current): ProductFormValues => ({ ...current, amount: event.target.value }))}
          />
          <span className="field-unit">{amountUnitLabel}</span>
        </span>
        <span className="field-hint">{amountPreview ?? ""}</span>
      </label>
      <label className="form-field">
        <span className="field-heading">가격</span>
        <input
          min="0"
          required
          type="number"
          value={values.price}
          onChange={(event): void => setValues((current): ProductFormValues => ({ ...current, price: event.target.value }))}
        />
        <span className="field-hint" aria-hidden="true" />
      </label>
      <label className="full-span">
        상품 타입
        <select
          value={values.resourceType}
          onChange={(event): void => setValues((current): ProductFormValues => ({
            ...current,
            resourceType: event.target.value as ResourceType
          }))}
        >
          <option value="CREDIT">{RESOURCE_TYPE_LABELS.CREDIT}</option>
          <option value="STORAGE_BYTE">{RESOURCE_TYPE_LABELS.STORAGE_BYTE}</option>
        </select>
      </label>
      <div className="form-actions full-span">
        <Link className="ghost-button" to="/products">취소</Link>
        <button className="primary-button" type="submit">
          {isEditMode ? "상품 저장" : "상품 생성"}
        </button>
      </div>
    </form>
  );
}
