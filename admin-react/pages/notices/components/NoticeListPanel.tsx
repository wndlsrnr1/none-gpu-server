import { ChangeEvent, useState } from "react";
import { Plus } from "lucide-react";
import { Link, useNavigate } from "react-router-dom";
import { ClickableTableRow } from "../../../components/ClickableTableRow";
import { DragScrollArea } from "../../../components/DragScrollArea";
import { EmptyState } from "../../../components/EmptyState";
import { Modal } from "../../../components/Modal";
import { Pagination } from "../../../components/Pagination";
import { ActiveBadge, StatusBadge } from "../../../components/StatusBadge";
import { formatDateTime, NOTICE_AUDIENCE_LABELS, PAGE_SIZE } from "../../../constants";
import { useAdminNotices, useDeleteNotice } from "../../../hooks/useAdminNotices";
import { Notice, NoticeAudience } from "../../../types";

export function NoticeListPanel(): JSX.Element {
  const navigate = useNavigate();
  const [keyword, setKeyword] = useState("");
  const [audience, setAudience] = useState<NoticeAudience | "">("");
  const [isPinned, setIsPinned] = useState("");
  const [page, setPage] = useState(0);
  const [deleteTarget, setDeleteTarget] = useState<Notice | null>(null);
  const noticesQuery = useAdminNotices({ keyword, audience, isPinned, page, size: PAGE_SIZE });
  const deleteNotice = useDeleteNotice();
  const notices = noticesQuery.data?.results ?? [];

  const confirmDelete = async (): Promise<void> => {
    if (!deleteTarget) {
      return;
    }

    await deleteNotice.mutateAsync(deleteTarget.id);
    setDeleteTarget(null);
  };

  const openNoticeDetail = (notice: Notice): void => {
    navigate(`/notices/${notice.id}`);
  };

  return (
    <section className="management-panel">
      <header className="panel-header">
        <div>
          <p className="eyebrow">프론트 공지 콘텐츠를 동적으로 관리</p>
          <h2>공지 목록</h2>
        </div>
        <Link className="primary-button" to="/notices/new">
          <Plus size={18} />
          공지 생성
        </Link>
      </header>
      <section className="content-card">
        <div className="toolbar toolbar-wrap">
          <label className="search-field">
            공지 검색
            <input
              placeholder="제목 또는 요약"
              type="search"
              value={keyword}
              onChange={(event): void => {
                setKeyword(event.target.value);
                setPage(0);
              }}
            />
          </label>
          <label className="select-field">
            대상
            <select
              value={audience}
              onChange={(event: ChangeEvent<HTMLSelectElement>): void => {
                setAudience(event.target.value as NoticeAudience | "");
                setPage(0);
              }}
            >
              <option value="">전체</option>
              <option value="ALL">{NOTICE_AUDIENCE_LABELS.ALL}</option>
              <option value="USER">{NOTICE_AUDIENCE_LABELS.USER}</option>
              <option value="ADMIN">{NOTICE_AUDIENCE_LABELS.ADMIN}</option>
            </select>
          </label>
          <label className="select-field">
            상단 고정
            <select
              value={isPinned}
              onChange={(event): void => {
                setIsPinned(event.target.value);
                setPage(0);
              }}
            >
              <option value="">전체</option>
              <option value="true">고정</option>
              <option value="false">일반</option>
            </select>
          </label>
        </div>
        {noticesQuery.isLoading ? <div className="loading-row">공지를 불러오고 있습니다.</div> : null}
        {!noticesQuery.isLoading && notices.length === 0 ? <EmptyState message="등록된 공지가 없습니다." /> : null}
        {notices.length > 0 ? (
          <DragScrollArea className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>공지 ID</th>
                  <th>제목</th>
                  <th>카테고리</th>
                  <th>대상</th>
                  <th>상단 고정</th>
                  <th>신규 표시</th>
                  <th>게시일</th>
                  <th>수정일</th>
                  <th>작업</th>
                </tr>
              </thead>
              <tbody>
                {notices.map((notice: Notice): JSX.Element => (
                  <ClickableTableRow key={notice.id} onActivate={(): void => openNoticeDetail(notice)}>
                    <td>{notice.id}</td>
                    <td>
                      <strong>{notice.title}</strong>
                      <span>{notice.summary}</span>
                    </td>
                    <td>{notice.categoryLabel ?? notice.category ?? "-"}</td>
                    <td><StatusBadge label={NOTICE_AUDIENCE_LABELS[notice.audience]} tone="blue" /></td>
                    <td><ActiveBadge active={notice.isPinned} /></td>
                    <td><ActiveBadge active={notice.isNew} /></td>
                    <td>{formatDateTime(notice.publishedAt)}</td>
                    <td>{formatDateTime(notice.updatedAt)}</td>
                    <td className="action-cell">
                      <div className="table-actions">
                        <Link className="secondary-button compact" to={`/notices/${notice.id}/edit`}>수정</Link>
                        <button className="danger-button compact" type="button" onClick={(): void => setDeleteTarget(notice)}>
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
        <Pagination count={noticesQuery.data?.count ?? 0} page={page} pageSize={PAGE_SIZE} onPageChange={setPage} />
      </section>
      {deleteTarget ? (
        <Modal
          title="공지 삭제 확인"
          onClose={(): void => setDeleteTarget(null)}
          footer={(
            <>
              <button className="ghost-button" type="button" onClick={(): void => setDeleteTarget(null)}>취소</button>
              <button className="danger-button" type="button" onClick={confirmDelete}>삭제 확정</button>
            </>
          )}
        >
          <div className="summary-box">
            <span>{deleteTarget.id}</span>
            <strong>{deleteTarget.title}</strong>
          </div>
          <p>이 공지를 삭제하시겠습니까?</p>
        </Modal>
      ) : null}
    </section>
  );
}
