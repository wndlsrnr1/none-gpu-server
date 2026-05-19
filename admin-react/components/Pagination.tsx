interface PaginationProps {
  count: number;
  page: number;
  pageSize: number;
  onPageChange: (page: number) => void;
}

export function Pagination({ count, page, pageSize, onPageChange }: PaginationProps): JSX.Element {
  const pageCount = Math.max(1, Math.ceil(count / pageSize));

  return (
    <nav aria-label="페이지 이동" className="pagination">
      <button disabled={page <= 0} type="button" onClick={(): void => onPageChange(page - 1)}>
        이전
      </button>
      <span>{page + 1} / {pageCount}</span>
      <button disabled={page + 1 >= pageCount} type="button" onClick={(): void => onPageChange(page + 1)}>
        다음
      </button>
    </nav>
  );
}

