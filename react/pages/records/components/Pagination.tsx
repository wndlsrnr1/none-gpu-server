import React from 'react';
import { Pagination as AppPagination } from '../../../components/Components';

interface PaginationProps {
  currentPage: number;
  totalItems: number;
  itemsPerPage: number;
  onPageChange: (page: number) => void;
}

export const Pagination: React.FC<PaginationProps> = ({
  currentPage,
  totalItems,
  itemsPerPage,
  onPageChange,
}) => (
  <AppPagination
    ariaLabel="회의 기록 페이지"
    currentPage={currentPage}
    totalItems={totalItems}
    itemsPerPage={itemsPerPage}
    onPageChange={onPageChange}
  />
);
