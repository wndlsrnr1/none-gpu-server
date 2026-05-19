import { FormEvent, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { SupportStatusBadge } from "../../../components/StatusBadge";
import { formatDateTime } from "../../../constants";
import { useAnswerSupportInquiry, useSupportInquiry } from "../../../hooks/useAdminSupportInquiries";

export function SupportInquiryDetailPage(): JSX.Element {
  const { inquiryId } = useParams();
  const numericInquiryId = Number(inquiryId);
  const inquiryQuery = useSupportInquiry(numericInquiryId);
  const answerInquiry = useAnswerSupportInquiry(numericInquiryId);
  const inquiry = inquiryQuery.data;
  const [answer, setAnswer] = useState("");

  const submitAnswer = async (event: FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();
    await answerInquiry.mutateAsync({ answer });
  };

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">문의 내용 확인과 관리자 답변</p>
          <h1>1:1 문의 상세</h1>
        </div>
        <Link className="ghost-button" to="/support-inquiries">목록으로</Link>
      </header>
      {inquiryQuery.isLoading ? <div className="content-card">1:1 문의를 불러오고 있습니다.</div> : null}
      {inquiry ? (
        <section className="detail-grid">
          <article className="content-card">
            <h2>{inquiry.title}</h2>
            <dl className="detail-list">
              <dt>문의 ID</dt><dd>{inquiry.id}</dd>
              <dt>사용자 ID</dt><dd>{inquiry.userId}</dd>
              <dt>사용자 이메일</dt><dd>{inquiry.userEmail}</dd>
              <dt>상태</dt><dd><SupportStatusBadge status={inquiry.status} /></dd>
              <dt>문의일</dt><dd>{formatDateTime(inquiry.createdAt)}</dd>
              <dt>답변자</dt><dd>{inquiry.answeredByUserId ?? "-"}</dd>
              <dt>답변일</dt><dd>{formatDateTime(inquiry.answeredAt)}</dd>
            </dl>
            <div className="article-body">
              <p>{inquiry.content}</p>
            </div>
          </article>
          <article className="content-card">
            <h2>답변</h2>
            {inquiry.answer ? <div className="summary-box"><strong>{inquiry.answer}</strong></div> : null}
            <form className="form-stack" onSubmit={submitAnswer}>
              <label>
                답변 내용
                <textarea
                  required
                  rows={8}
                  value={answer}
                  onChange={(event): void => setAnswer(event.target.value)}
                />
              </label>
              <div className="form-actions">
                <button className="primary-button" type="submit">답변 저장</button>
              </div>
            </form>
          </article>
        </section>
      ) : null}
    </section>
  );
}
