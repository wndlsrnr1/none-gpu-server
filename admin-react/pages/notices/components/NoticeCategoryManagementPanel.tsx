import { FormEvent, useState } from "react";
import { ArrowDown, ArrowUp, Plus } from "lucide-react";
import { DragScrollArea } from "../../../components/DragScrollArea";
import { EmptyState } from "../../../components/EmptyState";
import { Modal } from "../../../components/Modal";
import { Pagination } from "../../../components/Pagination";
import { ActiveBadge } from "../../../components/StatusBadge";
import { formatDateTime, PAGE_SIZE } from "../../../constants";
import {
  useCreateNoticeCategory,
  useDeleteNoticeCategory,
  useNoticeCategories,
  useUpdateNoticeCategory,
  useUpdateNoticeCategoryDisplayOrder
} from "../../../hooks/useAdminNotices";
import { NoticeCategory, NoticeCategoryCreateRequest, NoticeCategoryUpdateRequest } from "../../../types";

type CategoryModalKind = "create" | "edit" | "delete";

interface CategoryModalState {
  kind: CategoryModalKind;
  category?: NoticeCategory;
}

interface CategoryFormValues {
  code: string;
  label: string;
  isActive: boolean;
}

const EMPTY_VALUES: CategoryFormValues = {
  code: "",
  label: "",
  isActive: true
};

function moveCategory(categories: Array<NoticeCategory>, fromIndex: number, toIndex: number): Array<NoticeCategory> {
  const nextCategories: Array<NoticeCategory> = [...categories];
  const movingCategory = nextCategories[fromIndex];
  nextCategories[fromIndex] = nextCategories[toIndex];
  nextCategories[toIndex] = movingCategory;
  return nextCategories;
}

export function NoticeCategoryManagementPanel(): JSX.Element {
  const [keyword, setKeyword] = useState("");
  const [isActive, setIsActive] = useState("");
  const [page, setPage] = useState(0);
  const [modalState, setModalState] = useState<CategoryModalState | null>(null);
  const [values, setValues] = useState<CategoryFormValues>(EMPTY_VALUES);
  const categoriesQuery = useNoticeCategories({ keyword, isActive, page, size: PAGE_SIZE, sort: "displayOrder,asc" });
  const createCategory = useCreateNoticeCategory();
  const updateCategory = useUpdateNoticeCategory(modalState?.category?.id ?? 0);
  const updateDisplayOrder = useUpdateNoticeCategoryDisplayOrder();
  const deleteCategory = useDeleteNoticeCategory();
  const categories = categoriesQuery.data?.results ?? [];

  const openCreate = (): void => {
    setValues(EMPTY_VALUES);
    setModalState({ kind: "create" });
  };

  const openEdit = (category: NoticeCategory): void => {
    setValues({
      code: category.code,
      label: category.label,
      isActive: category.isActive
    });
    setModalState({ kind: "edit", category });
  };

  const submitCategory = async (event: FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();

    if (modalState?.kind === "edit" && modalState.category) {
      const request: NoticeCategoryUpdateRequest = {
        label: values.label,
        isActive: values.isActive
      };
      await updateCategory.mutateAsync(request);
      setModalState(null);
      return;
    }

    const request: NoticeCategoryCreateRequest = {
      code: values.code,
      label: values.label,
      isActive: values.isActive
    };
    await createCategory.mutateAsync(request);
    setModalState(null);
  };

  const confirmDelete = async (): Promise<void> => {
    if (!modalState?.category) {
      return;
    }

    await deleteCategory.mutateAsync(modalState.category.id);
    setModalState(null);
  };

  const changeDisplayOrder = async (fromIndex: number, toIndex: number): Promise<void> => {
    if (toIndex < 0 || toIndex >= categories.length) {
      return;
    }

    const orderedCategories = moveCategory(categories, fromIndex, toIndex);
    await updateDisplayOrder.mutateAsync({
      categoryIds: orderedCategories.map((category: NoticeCategory): number => category.id)
    });
  };

  return (
    <section className="management-panel">
      <header className="panel-header">
        <div>
          <p className="eyebrow">프론트 공지 분류 코드와 노출 순서</p>
          <h2>공지 카테고리</h2>
        </div>
        <button className="primary-button" type="button" onClick={openCreate}>
          <Plus size={18} />
          카테고리 생성
        </button>
      </header>
      <section className="content-card">
        <div className="toolbar toolbar-wrap">
          <label className="search-field">
            카테고리 검색
            <input
              placeholder="코드 또는 이름"
              type="search"
              value={keyword}
              onChange={(event): void => {
                setKeyword(event.target.value);
                setPage(0);
              }}
            />
          </label>
          <label className="select-field">
            사용 상태
            <select
              value={isActive}
              onChange={(event): void => {
                setIsActive(event.target.value);
                setPage(0);
              }}
            >
              <option value="">전체</option>
              <option value="true">활성</option>
              <option value="false">비활성</option>
            </select>
          </label>
        </div>
        {categoriesQuery.isLoading ? <div className="loading-row">공지 카테고리를 불러오고 있습니다.</div> : null}
        {!categoriesQuery.isLoading && categories.length === 0 ? <EmptyState message="등록된 공지 카테고리가 없습니다." /> : null}
        {categories.length > 0 ? (
          <DragScrollArea className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>카테고리 ID</th>
                  <th>코드</th>
                  <th>이름</th>
                  <th>표시 순서</th>
                  <th>활성</th>
                  <th>생성일</th>
                  <th>수정일</th>
                  <th>작업</th>
                </tr>
              </thead>
              <tbody>
                {categories.map((category: NoticeCategory, index: number): JSX.Element => (
                  <tr key={category.id}>
                    <td>{category.id}</td>
                    <td>{category.code}</td>
                    <td><strong>{category.label}</strong></td>
                    <td className="action-cell">
                      <button
                        aria-label="위로"
                        className="icon-button"
                        disabled={index === 0 || updateDisplayOrder.isPending}
                        title="위로"
                        type="button"
                        onClick={(): void => {
                          void changeDisplayOrder(index, index - 1);
                        }}
                      >
                        <ArrowUp size={16} />
                      </button>
                      <button
                        aria-label="아래로"
                        className="icon-button"
                        disabled={index === categories.length - 1 || updateDisplayOrder.isPending}
                        title="아래로"
                        type="button"
                        onClick={(): void => {
                          void changeDisplayOrder(index, index + 1);
                        }}
                      >
                        <ArrowDown size={16} />
                      </button>
                    </td>
                    <td><ActiveBadge active={category.isActive} /></td>
                    <td>{formatDateTime(category.createdAt)}</td>
                    <td>{formatDateTime(category.updatedAt)}</td>
                    <td className="action-cell">
                      <button className="secondary-button compact" type="button" onClick={(): void => openEdit(category)}>
                        수정
                      </button>
                      <button className="danger-button compact" type="button" onClick={(): void => setModalState({ kind: "delete", category })}>
                        삭제
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </DragScrollArea>
        ) : null}
        <Pagination count={categoriesQuery.data?.count ?? 0} page={page} pageSize={PAGE_SIZE} onPageChange={setPage} />
      </section>
      {modalState?.kind === "create" || modalState?.kind === "edit" ? (
        <Modal
          title={modalState.kind === "create" ? "공지 카테고리 생성" : "공지 카테고리 수정"}
          onClose={(): void => setModalState(null)}
          footer={(
            <>
              <button className="ghost-button" type="button" onClick={(): void => setModalState(null)}>취소</button>
              <button className="primary-button" form="notice-category-form" type="submit">카테고리 저장</button>
            </>
          )}
        >
          <form className="form-stack" id="notice-category-form" onSubmit={submitCategory}>
            <label>
              코드
              <input
                readOnly={modalState.kind === "edit"}
                required
                value={values.code}
                onChange={(event): void => setValues((current): CategoryFormValues => ({ ...current, code: event.target.value }))}
              />
              <span className="field-help">영문 식별자입니다. 예: RELEASE, EVENT. 생성 후 변경되지 않습니다.</span>
            </label>
            <label>
              이름
              <input
                required
                value={values.label}
                onChange={(event): void => setValues((current): CategoryFormValues => ({ ...current, label: event.target.value }))}
              />
            </label>
            <label className="checkbox-row">
              <input
                checked={values.isActive}
                type="checkbox"
                onChange={(event): void => setValues((current): CategoryFormValues => ({ ...current, isActive: event.target.checked }))}
              />
              활성
            </label>
          </form>
        </Modal>
      ) : null}
      {modalState?.kind === "delete" && modalState.category ? (
        <Modal
          title="공지 카테고리 삭제 확인"
          onClose={(): void => setModalState(null)}
          footer={(
            <>
              <button className="ghost-button" type="button" onClick={(): void => setModalState(null)}>취소</button>
              <button className="danger-button" type="button" onClick={confirmDelete}>삭제 확정</button>
            </>
          )}
        >
          <div className="summary-box">
            <span>{modalState.category.code}</span>
            <strong>{modalState.category.label}</strong>
          </div>
          <p>이 공지 카테고리를 삭제하시겠습니까?</p>
        </Modal>
      ) : null}
    </section>
  );
}
