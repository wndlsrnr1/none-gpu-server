import { Link, useParams } from "react-router-dom";
import { ActiveBadge, StatusBadge } from "../../../components/StatusBadge";
import { formatDateTime, NOTICE_AUDIENCE_LABELS } from "../../../constants";
import { useAdminNotice } from "../../../hooks/useAdminNotices";

export function NoticeDetailPage(): JSX.Element {
  const { noticeId = "" } = useParams();
  const noticeQuery = useAdminNotice(noticeId);
  const notice = noticeQuery.data;

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">공지 상세 정보</p>
          <h1>공지 상세</h1>
        </div>
        <div className="button-row">
          <Link className="ghost-button" to="/notices">목록으로</Link>
          <Link className="primary-button" to={`/notices/${noticeId}/edit`}>수정</Link>
        </div>
      </header>
      {noticeQuery.isLoading ? <div className="content-card">공지를 불러오고 있습니다.</div> : null}
      {notice ? (
        <section className="detail-grid">
          <article className="content-card">
            <h2>{notice.title}</h2>
            <dl className="detail-list">
              <dt>공지 ID</dt><dd>{notice.id}</dd>
              <dt>요약</dt><dd>{notice.summary}</dd>
              <dt>대상</dt><dd><StatusBadge label={NOTICE_AUDIENCE_LABELS[notice.audience]} tone="blue" /></dd>
              <dt>카테고리</dt><dd>{notice.categoryLabel ?? notice.category ?? "-"}</dd>
              <dt>상단 고정</dt><dd><ActiveBadge active={notice.isPinned} /></dd>
              <dt>신규 표시</dt><dd><ActiveBadge active={notice.isNew} /></dd>
              <dt>게시일</dt><dd>{formatDateTime(notice.publishedAt)}</dd>
              <dt>생성일</dt><dd>{formatDateTime(notice.createdAt)}</dd>
              <dt>수정일</dt><dd>{formatDateTime(notice.updatedAt)}</dd>
            </dl>
          </article>
          <article className="content-card">
            <h2>본문</h2>
            <div className="article-body">
              {notice.content.map((line: string): JSX.Element => <p key={line}>{line}</p>)}
            </div>
          </article>
        </section>
      ) : null}
    </section>
  );
}
