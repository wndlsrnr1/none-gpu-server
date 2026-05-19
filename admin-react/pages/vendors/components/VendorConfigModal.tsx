import { FormEvent } from "react";
import { Modal } from "../../../components/Modal";
import { VendorConfig } from "../../../types";

export type VendorModalKind = "create" | "edit" | "delete";

export interface VendorModalState {
  kind: VendorModalKind;
  vendor?: VendorConfig;
}

export interface VendorFormState {
  vendorName: string;
  configAlias: string;
  baseUrl: string;
  apiKey: string;
  adminKey: string;
  projectId: string;
  organizationId: string;
  modelName: string;
  config: string;
  isActive: boolean;
}

export const EMPTY_VENDOR_FORM: VendorFormState = {
  vendorName: "",
  configAlias: "",
  baseUrl: "",
  apiKey: "",
  adminKey: "",
  projectId: "",
  organizationId: "",
  modelName: "",
  config: "{}",
  isActive: false
};

interface VendorConfigModalProps {
  modalState: VendorModalState | null;
  formState: VendorFormState;
  formError: string | null;
  onClose: () => void;
  onConfirmDelete: () => Promise<void>;
  onSubmitVendor: (event: FormEvent<HTMLFormElement>) => Promise<void>;
  onFormStateChange: (formState: VendorFormState) => void;
}

export function VendorConfigModal({
  modalState,
  formState,
  formError,
  onClose,
  onConfirmDelete,
  onSubmitVendor,
  onFormStateChange
}: VendorConfigModalProps): JSX.Element | null {
  if (!modalState) {
    return null;
  }

  if (modalState.kind === "delete" && modalState.vendor) {
    return (
      <Modal
        title="벤더 설정 삭제 확인"
        onClose={onClose}
        footer={(
          <>
            <button className="ghost-button" type="button" onClick={onClose}>취소</button>
            <button className="danger-button" type="button" onClick={onConfirmDelete}>삭제 확정</button>
          </>
        )}
      >
        <div className="summary-box">
          <span>{modalState.vendor.vendorName}</span>
          <strong>{modalState.vendor.configAlias}</strong>
        </div>
        <p>이 벤더 설정을 삭제하시겠습니까?</p>
      </Modal>
    );
  }

  if (modalState.kind !== "create" && modalState.kind !== "edit") {
    return null;
  }

  return (
    <Modal
      title={modalState.kind === "create" ? "벤더 설정 생성" : "벤더 설정 수정"}
      onClose={onClose}
      footer={(
        <>
          <button className="ghost-button" type="button" onClick={onClose}>취소</button>
          <button className="primary-button" form="vendor-form" type="submit">저장</button>
        </>
      )}
    >
      <form className="form-grid" id="vendor-form" onSubmit={onSubmitVendor}>
        <label>
          벤더 이름
          <input required value={formState.vendorName} onChange={(event): void => onFormStateChange({ ...formState, vendorName: event.target.value })} />
        </label>
        <label>
          설정 별칭
          <input
            readOnly={modalState.kind === "edit"}
            required
            value={formState.configAlias}
            onChange={(event): void => onFormStateChange({ ...formState, configAlias: event.target.value })}
          />
        </label>
        <label className="full-span">
          Base URL
          <input required value={formState.baseUrl} onChange={(event): void => onFormStateChange({ ...formState, baseUrl: event.target.value })} />
        </label>
        <label>
          API Key
          <input required type="password" value={formState.apiKey} onChange={(event): void => onFormStateChange({ ...formState, apiKey: event.target.value })} />
        </label>
        <label>
          Admin Key
          <input type="password" value={formState.adminKey} onChange={(event): void => onFormStateChange({ ...formState, adminKey: event.target.value })} />
        </label>
        <label>
          Project ID
          <input value={formState.projectId} onChange={(event): void => onFormStateChange({ ...formState, projectId: event.target.value })} />
        </label>
        <label>
          Organization ID
          <input value={formState.organizationId} onChange={(event): void => onFormStateChange({ ...formState, organizationId: event.target.value })} />
        </label>
        <label className="full-span">
          모델명
          <input value={formState.modelName} onChange={(event): void => onFormStateChange({ ...formState, modelName: event.target.value })} />
        </label>
        <label className="full-span">
          추가 설정값
          <textarea rows={6} value={formState.config} onChange={(event): void => onFormStateChange({ ...formState, config: event.target.value })} />
        </label>
        <label className="checkbox-row full-span">
          <input checked={formState.isActive} type="checkbox" onChange={(event): void => onFormStateChange({ ...formState, isActive: event.target.checked })} />
          활성 상태로 저장
        </label>
        {formError ? <p className="form-error full-span">{formError}</p> : null}
      </form>
    </Modal>
  );
}
