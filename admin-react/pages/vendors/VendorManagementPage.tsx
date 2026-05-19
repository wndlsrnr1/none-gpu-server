import { FormEvent, useState } from "react";
import { Plus } from "lucide-react";
import { ClickableTableRow } from "../../components/ClickableTableRow";
import { DragScrollArea } from "../../components/DragScrollArea";
import { EmptyState } from "../../components/EmptyState";
import { ActiveBadge } from "../../components/StatusBadge";
import { formatDateTime } from "../../constants";
import {
  useActivateVendorConfig,
  useCreateVendorConfig,
  useDeleteVendorConfig,
  useUpdateVendorConfig,
  useVendorConfigs
} from "../../hooks/useAdminVendors";
import { VendorConfig, VendorConfigCreateRequest, VendorConfigUpdateRequest } from "../../types";
import {
  EMPTY_VENDOR_FORM,
  VendorConfigModal,
  VendorFormState,
  VendorModalState
} from "./components/VendorConfigModal";

function maskSecret(value: string | null): string {
  if (!value) {
    return "-";
  }

  return `${value.slice(0, 2)}••••${value.slice(-2)}`;
}

function parseConfig(value: string): Record<string, unknown> | null {
  if (!value.trim()) {
    return null;
  }

  const parsed = JSON.parse(value) as unknown;

  if (typeof parsed !== "object" || parsed === null || Array.isArray(parsed)) {
    throw new Error("추가 설정값은 JSON 객체여야 합니다.");
  }

  return parsed as Record<string, unknown>;
}

function toFormState(vendor: VendorConfig): VendorFormState {
  return {
    vendorName: vendor.vendorName,
    configAlias: vendor.configAlias,
    baseUrl: vendor.baseUrl,
    apiKey: vendor.apiKey,
    adminKey: vendor.adminKey ?? "",
    projectId: vendor.projectId ?? "",
    organizationId: vendor.organizationId ?? "",
    modelName: vendor.modelName ?? "",
    config: JSON.stringify(vendor.config ?? {}, null, 2),
    isActive: vendor.isActive
  };
}

export function VendorManagementPage(): JSX.Element {
  const vendorsQuery = useVendorConfigs();
  const createVendor = useCreateVendorConfig();
  const deleteVendor = useDeleteVendorConfig();
  const activateVendor = useActivateVendorConfig();
  const [modalState, setModalState] = useState<VendorModalState | null>(null);
  const [formState, setFormState] = useState<VendorFormState>(EMPTY_VENDOR_FORM);
  const [formError, setFormError] = useState<string | null>(null);
  const updateVendor = useUpdateVendorConfig(modalState?.vendor?.id ?? 0);
  const vendors = vendorsQuery.data ?? [];

  const openCreate = (): void => {
    setFormError(null);
    setFormState(EMPTY_VENDOR_FORM);
    setModalState({ kind: "create" });
  };

  const openEdit = (vendor: VendorConfig): void => {
    setFormError(null);
    setFormState(toFormState(vendor));
    setModalState({ kind: "edit", vendor });
  };

  const submitVendor = async (event: FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();
    setFormError(null);

    try {
      const commonRequest = {
        vendorName: formState.vendorName,
        baseUrl: formState.baseUrl,
        apiKey: formState.apiKey,
        adminKey: formState.adminKey || null,
        projectId: formState.projectId || null,
        organizationId: formState.organizationId || null,
        modelName: formState.modelName || null,
        config: parseConfig(formState.config),
        isActive: formState.isActive
      };

      if (modalState?.kind === "edit") {
        await updateVendor.mutateAsync(commonRequest satisfies VendorConfigUpdateRequest);
      } else {
        await createVendor.mutateAsync({
          ...commonRequest,
          configAlias: formState.configAlias
        } satisfies VendorConfigCreateRequest);
      }

      setModalState(null);
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : "벤더 설정 저장에 실패했습니다.";
      setFormError(message);
    }
  };

  const confirmDelete = async (): Promise<void> => {
    if (!modalState?.vendor) {
      return;
    }

    await deleteVendor.mutateAsync(modalState.vendor.id);
    setModalState(null);
  };

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">벤더, Base URL, 모델명, 활성 설정</p>
          <h1>벤더 설정 관리</h1>
        </div>
        <button className="primary-button" type="button" onClick={openCreate}>
          <Plus size={18} />
          새 설정
        </button>
      </header>
      <section className="content-card">
        {vendorsQuery.isLoading ? <div className="loading-row">벤더 설정을 불러오고 있습니다.</div> : null}
        {!vendorsQuery.isLoading && vendors.length === 0 ? <EmptyState message="등록된 벤더 설정이 없습니다." /> : null}
        {vendors.length > 0 ? (
          <DragScrollArea className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>설정 ID</th>
                  <th>벤더 이름</th>
                  <th>설정 별칭</th>
                  <th>연결 주소</th>
                  <th>모델명</th>
                  <th>민감정보</th>
                  <th>활성 여부</th>
                  <th>수정일</th>
                  <th>작업</th>
                </tr>
              </thead>
              <tbody>
                {vendors.map((vendor: VendorConfig): JSX.Element => (
                  <ClickableTableRow key={vendor.id} onActivate={(): void => openEdit(vendor)}>
                    <td>{vendor.id}</td>
                    <td><strong>{vendor.vendorName}</strong></td>
                    <td>{vendor.configAlias}</td>
                    <td>{vendor.baseUrl}</td>
                    <td>{vendor.modelName ?? "-"}</td>
                    <td>{maskSecret(vendor.apiKey)} / {maskSecret(vendor.adminKey)}</td>
                    <td><ActiveBadge active={vendor.isActive} /></td>
                    <td>{formatDateTime(vendor.updatedAt)}</td>
                    <td className="action-cell">
                      <div className="table-actions">
                        {vendor.isActive ? (
                          <button className="ghost-button compact" disabled type="button">활성</button>
                        ) : (
                          <button className="secondary-button compact" type="button" onClick={(): void => { void activateVendor.mutateAsync(vendor.id); }}>
                            활성화
                          </button>
                        )}
                        <button className="danger-button compact" type="button" onClick={(): void => setModalState({ kind: "delete", vendor })}>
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
      </section>
      <VendorConfigModal
        modalState={modalState}
        formState={formState}
        formError={formError}
        onClose={(): void => setModalState(null)}
        onConfirmDelete={confirmDelete}
        onSubmitVendor={submitVendor}
        onFormStateChange={setFormState}
      />
    </section>
  );
}
