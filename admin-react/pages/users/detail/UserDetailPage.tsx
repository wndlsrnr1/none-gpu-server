import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { AccountStateIcon, UserTypeIcon } from "../../../components/StatusBadge";
import { useAuth } from "../../../auth/AuthProvider";
import { agreementLabel, formatDateTime } from "../../../constants";
import { useAdminUser, useGrantAdminRole, useRevokeAdminRole } from "../../../hooks/useAdminUsers";
import { UserAccountModals, UserModalKind, UserModalState } from "../components/UserAccountModals";

export function UserDetailPage(): JSX.Element {
  const { userId } = useParams();
  const numericUserId = Number(userId);
  const { profile } = useAuth();
  const [modalState, setModalState] = useState<UserModalState | null>(null);
  const userQuery = useAdminUser(numericUserId);
  const grantAdminRole = useGrantAdminRole();
  const revokeAdminRole = useRevokeAdminRole();
  const user = userQuery.data;

  const openModal = (kind: UserModalKind): void => {
    if (!user) {
      return;
    }

    setModalState({ kind, user });
  };

  const closeModal = (): void => setModalState(null);

  const submitAdminRole = async (): Promise<void> => {
    if (!modalState) {
      return;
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
          <p className="eyebrow">기본 정보와 약관 동의 정보</p>
          <h1>사용자 상세</h1>
        </div>
        <div className="button-row">
          {user && profile?.id !== user.id && user.type === "USER" ? (
            <button className="secondary-button" type="button" onClick={(): void => openModal("grantAdminRole")}>
              관리자 권한 부여
            </button>
          ) : null}
          {user && profile?.id !== user.id && user.type === "ADMIN" ? (
            <button className="danger-button" type="button" onClick={(): void => openModal("revokeAdminRole")}>
              관리자 권한 취소
            </button>
          ) : null}
          <Link className="ghost-button" to="/users">목록으로</Link>
        </div>
      </header>
      {userQuery.isLoading ? <div className="content-card">사용자를 불러오고 있습니다.</div> : null}
      {user ? (
        <section className="detail-grid">
          <article className="content-card">
            <h2>기본 정보</h2>
            <dl className="detail-list">
              <dt>사용자 ID</dt><dd>{user.id}</dd>
              <dt>이메일</dt><dd>{user.email}</dd>
              <dt>사용자명</dt><dd>{user.username}</dd>
              <dt>전화번호</dt><dd>{user.phoneNumber ?? "-"}</dd>
              <dt>사용자 유형</dt><dd><UserTypeIcon userType={user.type} /></dd>
              <dt>계정 활성 여부</dt><dd><AccountStateIcon active={user.isActive} /></dd>
              <dt>생성일</dt><dd>{formatDateTime(user.createdAt)}</dd>
              <dt>수정일</dt><dd>{formatDateTime(user.updatedAt)}</dd>
            </dl>
          </article>
          <article className="content-card">
            <h2>약관 및 동의 정보</h2>
            <dl className="detail-list">
              <dt>서비스 이용약관 동의</dt><dd>{agreementLabel(user.termsOfService)}</dd>
              <dt>개인정보 처리방침 동의</dt><dd>{agreementLabel(user.privacyPolicy)}</dd>
              <dt>14세 이상 여부</dt><dd>{agreementLabel(user.over14)}</dd>
              <dt>마케팅 수신 동의</dt><dd>{agreementLabel(user.marketingOptIn)}</dd>
            </dl>
          </article>
        </section>
      ) : null}
      <UserAccountModals
        modalState={modalState}
        onClose={closeModal}
        onSubmitAccountState={submitAdminRole}
      />
    </section>
  );
}
