import { ChangeEvent, useState } from "react";
import { Plus } from "lucide-react";
import { Link, useNavigate } from "react-router-dom";
import { ClickableTableRow } from "../../components/ClickableTableRow";
import { DragScrollArea } from "../../components/DragScrollArea";
import { EmptyState } from "../../components/EmptyState";
import { Pagination } from "../../components/Pagination";
import { AccountStateIcon, UserTypeIcon } from "../../components/StatusBadge";
import { useAuth } from "../../auth/AuthProvider";
import { formatDateTime, PAGE_SIZE, USER_TYPE_LABELS } from "../../constants";
import {
  useAdminUsers,
  useGrantAdminRole,
  useReactivateUser,
  useRevokeAdminRole,
  useSuspendUser
} from "../../hooks/useAdminUsers";
import { AdminUserType, UserListItem } from "../../types";
import { UserAccountModals, UserModalKind, UserModalState } from "./components/UserAccountModals";

export function UsersPage(): JSX.Element {
  const navigate = useNavigate();
  const [keyword, setKeyword] = useState("");
  const [type, setType] = useState<AdminUserType | "">("");
  const [isActive, setIsActive] = useState("");
  const [page, setPage] = useState(0);
  const [modalState, setModalState] = useState<UserModalState | null>(null);
  const { profile } = useAuth();
  const usersQuery = useAdminUsers({ keyword, type, isActive, page, size: PAGE_SIZE });
  const suspendUser = useSuspendUser();
  const reactivateUser = useReactivateUser();
  const grantAdminRole = useGrantAdminRole();
  const revokeAdminRole = useRevokeAdminRole();
  const users = usersQuery.data?.results ?? [];

  const openModal = (kind: UserModalKind, user: UserListItem): void => {
    setModalState({ kind, user });
  };

  const openAccountStateModal = (user: UserListItem): void => {
    openModal(user.isActive ? "suspend" : "reactivate", user);
  };

  const openUserDetail = (user: UserListItem): void => {
    navigate(`/users/${user.id}`);
  };

  const closeModal = (): void => setModalState(null);

  const submitAccountState = async (): Promise<void> => {
    if (!modalState) {
      return;
    }

    if (modalState.kind === "suspend") {
      await suspendUser.mutateAsync(modalState.user.id);
    }

    if (modalState.kind === "reactivate") {
      await reactivateUser.mutateAsync(modalState.user.id);
    }

    if (modalState.kind === "grantAdminRole") {
      await grantAdminRole.mutateAsync(modalState.user.id);
    }

    if (modalState.kind === "revokeAdminRole") {
      await revokeAdminRole.mutateAsync(modalState.user.id);
    }

    closeModal();
  };

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">사용자 검색과 계정 상태 관리</p>
          <h1>사용자 목록</h1>
        </div>
        <Link className="primary-button" to="/users/new">
          <Plus size={18} />
          사용자 생성
        </Link>
      </header>
      <section className="content-card">
        <div className="toolbar toolbar-wrap">
          <label className="search-field">
            사용자 검색
            <input
              placeholder="이메일 또는 사용자명"
              type="search"
              value={keyword}
              onChange={(event): void => {
                setKeyword(event.target.value);
                setPage(0);
              }}
            />
          </label>
          <label className="select-field">
            사용자 유형
            <select
              value={type}
              onChange={(event: ChangeEvent<HTMLSelectElement>): void => {
                setType(event.target.value as AdminUserType | "");
                setPage(0);
              }}
            >
              <option value="">전체</option>
              <option value="ADMIN">{USER_TYPE_LABELS.ADMIN}</option>
              <option value="USER">{USER_TYPE_LABELS.USER}</option>
            </select>
          </label>
          <label className="select-field">
            계정 상태
            <select
              value={isActive}
              onChange={(event): void => {
                setIsActive(event.target.value);
                setPage(0);
              }}
            >
              <option value="">전체</option>
              <option value="true">활성</option>
              <option value="false">정지</option>
            </select>
          </label>
        </div>
        {usersQuery.isLoading ? <div className="loading-row">사용자를 불러오고 있습니다.</div> : null}
        {!usersQuery.isLoading && users.length === 0 ? <EmptyState message="표시할 사용자가 없습니다." /> : null}
        {users.length > 0 ? (
          <DragScrollArea className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>사용자 ID</th>
                  <th>이메일</th>
                  <th>사용자명</th>
                  <th>사용자 유형</th>
                  <th>관리자 권한</th>
                  <th>계정 활성 여부</th>
                  <th>생성일</th>
                  <th>수정일</th>
                  <th>작업</th>
                </tr>
              </thead>
              <tbody>
                {users.map((user: UserListItem): JSX.Element => (
                  <ClickableTableRow key={user.id} onActivate={(): void => openUserDetail(user)}>
                    <td>{user.id}</td>
                    <td>{user.email}</td>
                    <td><strong>{user.username}</strong></td>
                    <td><UserTypeIcon userType={user.type} /></td>
                    <td className="action-cell">
                      <div className="table-actions">
                        {profile?.id !== user.id && user.type === "USER" ? (
                          <button className="secondary-button compact" type="button" onClick={(): void => openModal("grantAdminRole", user)}>
                            관리자 권한 부여
                          </button>
                        ) : null}
                        {profile?.id !== user.id && user.type === "ADMIN" ? (
                          <button className="danger-button compact" type="button" onClick={(): void => openModal("revokeAdminRole", user)}>
                            관리자 권한 취소
                          </button>
                        ) : null}
                      </div>
                    </td>
                    <td><AccountStateIcon active={user.isActive} /></td>
                    <td>{formatDateTime(user.createdAt)}</td>
                    <td>{formatDateTime(user.updatedAt)}</td>
                    <td className="action-cell">
                      <div className="table-actions">
                        <button className="secondary-button compact" type="button" onClick={(): void => openAccountStateModal(user)}>
                          {user.isActive ? "계정 정지" : "계정 재활성화"}
                        </button>
                      </div>
                    </td>
                  </ClickableTableRow>
                ))}
              </tbody>
            </table>
          </DragScrollArea>
        ) : null}
        <Pagination count={usersQuery.data?.count ?? 0} page={page} pageSize={PAGE_SIZE} onPageChange={setPage} />
      </section>
      <UserAccountModals
        modalState={modalState}
        onClose={closeModal}
        onSubmitAccountState={submitAccountState}
      />
    </section>
  );
}
