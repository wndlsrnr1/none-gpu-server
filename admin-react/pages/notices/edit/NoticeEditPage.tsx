import { Link, useParams } from "react-router-dom";
import { NoticeForm } from "../components/NoticeForm";

export function NoticeEditPage(): JSX.Element {
  const { noticeId = "" } = useParams();

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">공지 ID, 제목, 본문, 대상, 표시 상태</p>
          <h1>공지 수정</h1>
        </div>
        <Link className="ghost-button" to="/notices">목록으로</Link>
      </header>
      <section className="content-card narrow-card">
        <NoticeForm mode="edit" noticeId={noticeId} />
      </section>
    </section>
  );
}
