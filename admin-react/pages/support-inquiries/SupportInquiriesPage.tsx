import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { ClickableTableRow } from "../../components/ClickableTableRow";
import { DragScrollArea } from "../../components/DragScrollArea";
import { EmptyState } from "../../components/EmptyState";
import { Pagination } from "../../components/Pagination";
import { SupportStatusBadge } from "../../components/StatusBadge";
import { formatDateTime, PAGE_SIZE } from "../../constants";
import { useSupportInquiries } from "../../hooks/useAdminSupportInquiries";
import { SupportInquiry } from "../../types";

export function SupportInquiriesPage(): JSX.Element {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const inquiriesQuery = useSupportInquiries({ page, size: PAGE_SIZE });
  const inquiries = inquiriesQuery.data?.results ?? [];

  const openInquiryDetail = (inquiry: SupportInquiry): void => {
    navigate(`/support-inquiries/${inquiry.id}`);
  };

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">프론트 1:1 문의 답변 운영</p>
          <h1>1:1 문의 목록</h1>
        </div>
      </header>
      <section className="content-card">
        {inquiriesQuery.isLoading ? <div className="loading-row">1:1 문의를 불러오고 있습니다.</div> : null}
        {!inquiriesQuery.isLoading && inquiries.length === 0 ? <EmptyState message="등록된 1:1 문의가 없습니다." /> : null}
        {inquiries.length > 0 ? (
          <DragScrollArea className="table-scroll">
            <table>
              <thead>
                <tr>
                  <th>문의 ID</th>
                  <th>사용자</th>
                  <th>제목</th>
                  <th>상태</th>
                  <th>문의일</th>
                  <th>답변자</th>
                  <th>답변일</th>
                </tr>
              </thead>
              <tbody>
                {inquiries.map((inquiry: SupportInquiry): JSX.Element => (
                  <ClickableTableRow key={inquiry.id} onActivate={(): void => openInquiryDetail(inquiry)}>
                    <td>{inquiry.id}</td>
                    <td>
                      <strong>{inquiry.userEmail}</strong>
                      <span>사용자 ID {inquiry.userId}</span>
                    </td>
                    <td>{inquiry.title}</td>
                    <td><SupportStatusBadge status={inquiry.status} /></td>
                    <td>{formatDateTime(inquiry.createdAt)}</td>
                    <td>{inquiry.answeredByUserId ?? "-"}</td>
                    <td>{formatDateTime(inquiry.answeredAt)}</td>
                  </ClickableTableRow>
                ))}
              </tbody>
            </table>
          </DragScrollArea>
        ) : null}
        <Pagination count={inquiriesQuery.data?.count ?? 0} page={page} pageSize={PAGE_SIZE} onPageChange={setPage} />
      </section>
    </section>
  );
}
