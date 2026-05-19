import { FormEvent, useState } from "react";
import { CreditCard } from "lucide-react";
import { ClickableTableRow } from "../../components/ClickableTableRow";
import { DragScrollArea } from "../../components/DragScrollArea";
import { EmptyState } from "../../components/EmptyState";
import { Modal } from "../../components/Modal";
import { Pagination } from "../../components/Pagination";
import { ResourceTypeBadge } from "../../components/StatusBadge";
import { formatDateTime, formatResourceAmount, PAGE_SIZE } from "../../constants";
import {
  useAdjustAdminCredit,
  useAdjustAdminStorage,
  useAdminCreditAccounts,
  useAdminCreditLogs
} from "../../hooks/useAdminCredits";
import { AdminCreditAccount, AdminCreditLog } from "../../types";

type CreditModalKind = "credit" | "storage";

const TRANSACTION_TYPE_LABELS: Record<AdminCreditLog["transactionType"], string> = {
  PURCHASE: "구매 지급",
  USAGE_CREDIT: "크레딧 사용",
  USAGE_STORAGE: "저장 용량 사용",
  ADMIN_CREDIT: "관리자 증가",
  ADMIN_DEBIT: "관리자 차감",
  EXPIRATION: "기간 만료"
};

function formatPlainNumber(value: number | string): string {
  const amount = typeof value === "number" ? value : Number(value);

  if (Number.isNaN(amount)) {
    return `${value}`;
  }

  return amount.toLocaleString("ko-KR");
}

export function CreditsPage(): JSX.Element {
  const [keyword, setKeyword] = useState("");
  const [page, setPage] = useState(0);
  const [logPage, setLogPage] = useState(0);
  const [selectedAccount, setSelectedAccount] = useState<AdminCreditAccount | null>(null);
  const [modalKind, setModalKind] = useState<CreditModalKind | null>(null);
  const [creditAmount, setCreditAmount] = useState("");
  const [creditReason, setCreditReason] = useState("");
  const [storageAmount, setStorageAmount] = useState("");
  const [storageExpiresAt, setStorageExpiresAt] = useState("");
  const [storageReason, setStorageReason] = useState("");

  const accountsQuery = useAdminCreditAccounts({ keyword, page, size: PAGE_SIZE });
  const logsQuery = useAdminCreditLogs(selectedAccount?.userId ?? null, { page: logPage, size: PAGE_SIZE });
  const adjustCredit = useAdjustAdminCredit();
  const adjustStorage = useAdjustAdminStorage();
  const accounts = accountsQuery.data?.results ?? [];
  const logs = logsQuery.data?.results ?? [];

  const openModal = (kind: CreditModalKind, account: AdminCreditAccount): void => {
    setSelectedAccount(account);
    setModalKind(kind);
    setCreditAmount("");
    setCreditReason("");
    setStorageAmount("");
    setStorageExpiresAt("");
    setStorageReason("");
  };

  const closeModal = (): void => setModalKind(null);

  const selectAccountLogs = (account: AdminCreditAccount): void => {
    setSelectedAccount(account);
    setLogPage(0);
  };

  const submitCredit = async (event: FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();

    if (!selectedAccount) {
      return;
    }

    await adjustCredit.mutateAsync({
      userId: selectedAccount.userId,
      request: { amount: creditAmount, description: creditReason }
    });
    closeModal();
  };

  const submitStorage = async (event: FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();

    if (!selectedAccount) {
      return;
    }

    await adjustStorage.mutateAsync({
      userId: selectedAccount.userId,
      request: {
        amountBytes: storageAmount,
        expiresAt: storageExpiresAt || null,
        description: storageReason
      }
    });
    closeModal();
  };

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">사용자별 회사 크레딧과 저장 용량</p>
          <h1>크레딧 관리</h1>
        </div>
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
        </div>

        {accountsQuery.isLoading ? <div className="loading-row">크레딧 현황을 불러오고 있습니다.</div> : null}
        {!accountsQuery.isLoading && accounts.length === 0 ? <EmptyState message="표시할 크레딧 계정이 없습니다." /> : null}

        {accounts.length > 0 ? (
          <DragScrollArea className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>사용자</th>
                  <th>회사</th>
                  <th>현재 크레딧</th>
                  <th>현재 저장 용량</th>
                  <th>만료일</th>
                  <th>갱신일</th>
                  <th>작업</th>
                </tr>
              </thead>
              <tbody>
                {accounts.map((account: AdminCreditAccount): JSX.Element => (
                  <ClickableTableRow key={account.userId} onActivate={(): void => selectAccountLogs(account)}>
                    <td>
                      <strong>{account.username}</strong>
                      <span>{account.email}</span>
                    </td>
                    <td>{account.companyName ?? "활성 회사 없음"}</td>
                    <td><strong>현재 크레딧 {formatPlainNumber(account.creditBalance)}</strong></td>
                    <td>{formatResourceAmount("STORAGE_BYTE", account.storageBytes)}</td>
                    <td>{formatDateTime(account.storageExpiresAt)}</td>
                    <td>{formatDateTime(account.walletUpdatedAt)}</td>
                    <td className="action-cell">
                      <div className="table-actions">
                        <button className="secondary-button compact" type="button" onClick={(): void => openModal("credit", account)}>
                          회사 크레딧 조정
                        </button>
                        <button className="secondary-button compact" type="button" onClick={(): void => openModal("storage", account)}>
                          회사 저장 용량 조정
                        </button>
                      </div>
                    </td>
                  </ClickableTableRow>
                ))}
              </tbody>
            </table>
          </DragScrollArea>
        ) : null}

        <Pagination count={accountsQuery.data?.count ?? 0} page={page} pageSize={PAGE_SIZE} onPageChange={setPage} />
      </section>

      <section className="content-card">
        <div className="section-title-row">
          <div>
            <p className="eyebrow">사용자별 크레딧 로그</p>
            <h2>{selectedAccount ? `${selectedAccount.username} 로그` : "로그 조회"}</h2>
          </div>
          <CreditCard size={24} />
        </div>

        {!selectedAccount ? <EmptyState message="로그를 볼 사용자를 선택해 주세요." /> : null}
        {selectedAccount && logsQuery.isLoading ? <div className="loading-row">크레딧 로그를 불러오고 있습니다.</div> : null}
        {selectedAccount && !logsQuery.isLoading && logs.length === 0 ? <EmptyState message="표시할 크레딧 로그가 없습니다." /> : null}

        {logs.length > 0 ? (
          <DragScrollArea className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>로그 ID</th>
                  <th>거래 유형</th>
                  <th>리소스</th>
                  <th>수량</th>
                  <th>설명</th>
                  <th>생성일</th>
                </tr>
              </thead>
              <tbody>
                {logs.map((log: AdminCreditLog): JSX.Element => (
                  <tr key={log.id}>
                    <td>{log.id}</td>
                    <td>{TRANSACTION_TYPE_LABELS[log.transactionType]}</td>
                    <td><ResourceTypeBadge resourceType={log.resourceType} /></td>
                    <td>{formatResourceAmount(log.resourceType, log.amount)}</td>
                    <td>{log.description ?? "-"}</td>
                    <td>{formatDateTime(log.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </DragScrollArea>
        ) : null}

        {selectedAccount ? (
          <Pagination count={logsQuery.data?.count ?? 0} page={logPage} pageSize={PAGE_SIZE} onPageChange={setLogPage} />
        ) : null}
      </section>

      {modalKind === "credit" && selectedAccount ? (
        <Modal
          title="크레딧 조정"
          onClose={closeModal}
          footer={(
            <>
              <button className="ghost-button" type="button" onClick={closeModal}>취소</button>
              <button className="primary-button" form="credit-form" type="submit">크레딧 저장</button>
            </>
          )}
        >
          <form className="form-stack" id="credit-form" onSubmit={submitCredit}>
            <div className="summary-box">
              <span>{selectedAccount.email}</span>
              <strong>{selectedAccount.companyName ?? "활성 회사 없음"} · 현재 크레딧 {formatPlainNumber(selectedAccount.creditBalance)}</strong>
            </div>
            <label>
              조정 수량
              <input
                required
                step="1"
                type="number"
                value={creditAmount}
                onChange={(event): void => setCreditAmount(event.target.value)}
              />
            </label>
            <label>
              사유
              <input required value={creditReason} onChange={(event): void => setCreditReason(event.target.value)} />
            </label>
          </form>
        </Modal>
      ) : null}

      {modalKind === "storage" && selectedAccount ? (
        <Modal
          title="저장 용량 조정"
          onClose={closeModal}
          footer={(
            <>
              <button className="ghost-button" type="button" onClick={closeModal}>취소</button>
              <button className="primary-button" form="storage-form" type="submit">저장 용량 저장</button>
            </>
          )}
        >
          <form className="form-stack" id="storage-form" onSubmit={submitStorage}>
            <div className="summary-box">
              <span>{selectedAccount.email}</span>
              <strong>{selectedAccount.companyName ?? "활성 회사 없음"} · {formatResourceAmount("STORAGE_BYTE", selectedAccount.storageBytes)}</strong>
            </div>
            <label>
              조정 용량
              <input
                required
                step="1"
                type="number"
                value={storageAmount}
                onChange={(event): void => setStorageAmount(event.target.value)}
              />
            </label>
            <label>
              만료일
              <input type="datetime-local" value={storageExpiresAt} onChange={(event): void => setStorageExpiresAt(event.target.value)} />
            </label>
            <label>
              사유
              <input required value={storageReason} onChange={(event): void => setStorageReason(event.target.value)} />
            </label>
          </form>
        </Modal>
      ) : null}
    </section>
  );
}
