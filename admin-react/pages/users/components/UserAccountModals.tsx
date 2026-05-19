import { Modal } from "../../../components/Modal";
import { UserListItem } from "../../../types";

export type UserModalKind = "suspend" | "reactivate" | "grantAdminRole" | "revokeAdminRole";

export interface UserModalState {
  kind: UserModalKind;
  user: UserListItem;
}

interface UserAccountModalsProps {
  modalState: UserModalState | null;
  onClose: () => void;
  onSubmitAccountState: () => Promise<void>;
}

export function UserAccountModals({
  modalState,
  onClose,
  onSubmitAccountState
}: UserAccountModalsProps): JSX.Element | null {
  if (!modalState) {
    return null;
  }

  if (modalState.kind === "suspend") {
    return (
      <Modal
        title="사용자 계정 정지 확인"
        onClose={onClose}
        footer={(
          <>
            <button className="ghost-button" type="button" onClick={onClose}>취소</button>
            <button className="danger-button" type="button" onClick={onSubmitAccountState}>정지 확정</button>
          </>
        )}
      >
        <div className="summary-box">
          <span>{modalState.user.email}</span>
          <strong>현재 상태: {modalState.user.isActive ? "활성" : "정지"}</strong>
        </div>
        <p>이 사용자 계정을 정지하시겠습니까?</p>
      </Modal>
    );
  }

  if (modalState.kind === "grantAdminRole") {
    return (
      <Modal
        title="관리자 권한 부여 확인"
        onClose={onClose}
        footer={(
          <>
            <button className="ghost-button" type="button" onClick={onClose}>취소</button>
            <button className="primary-button" type="button" onClick={onSubmitAccountState}>권한 부여 확정</button>
          </>
        )}
      >
        <div className="summary-box">
          <span>{modalState.user.email}</span>
          <strong>현재 권한: {modalState.user.type === "ADMIN" ? "관리자" : "사용자"}</strong>
        </div>
        <p>이 사용자에게 관리자 권한을 부여하시겠습니까?</p>
      </Modal>
    );
  }

  if (modalState.kind === "revokeAdminRole") {
    return (
      <Modal
        title="관리자 권한 취소 확인"
        onClose={onClose}
        footer={(
          <>
            <button className="ghost-button" type="button" onClick={onClose}>취소</button>
            <button className="danger-button" type="button" onClick={onSubmitAccountState}>권한 취소 확정</button>
          </>
        )}
      >
        <div className="summary-box">
          <span>{modalState.user.email}</span>
          <strong>현재 권한: {modalState.user.type === "ADMIN" ? "관리자" : "사용자"}</strong>
        </div>
        <p>이 사용자의 관리자 권한을 취소하시겠습니까?</p>
      </Modal>
    );
  }

  return (
    <Modal
      title="사용자 계정 재활성화 확인"
      onClose={onClose}
      footer={(
        <>
          <button className="ghost-button" type="button" onClick={onClose}>취소</button>
          <button className="primary-button" type="button" onClick={onSubmitAccountState}>재활성화 확정</button>
        </>
      )}
    >
      <div className="summary-box">
        <span>{modalState.user.email}</span>
        <strong>현재 상태: {modalState.user.isActive ? "활성" : "정지"}</strong>
      </div>
      <p>이 사용자 계정을 다시 활성화하시겠습니까?</p>
    </Modal>
  );
}
