import React, { useState } from 'react';
import { Plus } from 'lucide-react';
import { AppPageContent, AppPageHeader } from '../../../components/Components';
import { TemplateCategory } from '../../../types';
import { TemplateCategoryModal } from './TemplateCategoryModal';

interface TemplateCategoryManagementViewProps {
  categories: TemplateCategory[];
  isLoading?: boolean;
  onClose: () => void;
  onCreateCategory: (name: string) => Promise<TemplateCategory>;
  onUpdateCategory: (id: number, name: string) => Promise<TemplateCategory>;
  onDeleteCategory: (id: number) => Promise<void>;
}

const TEMPLATE_ASSET_BASE_PATH = '/assets/templates';

export const TemplateCategoryManagementView: React.FC<TemplateCategoryManagementViewProps> = ({
  categories,
  isLoading = false,
  onClose,
  onCreateCategory,
  onUpdateCategory,
  onDeleteCategory,
}) => {
  const [isCreateModalOpen, setIsCreateModalOpen] = useState(false);
  const [editingCategory, setEditingCategory] = useState<TemplateCategory | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<TemplateCategory | null>(null);
  const [isDeleting, setIsDeleting] = useState(false);
  const [deleteErrorMessage, setDeleteErrorMessage] = useState('');

  return (
    <div className="flex min-h-screen w-full flex-col bg-white font-sans text-[#121926] tracking-[-0.02em]">
      <AppPageHeader
        title="카테고리 수정/삭제"
        onBack={onClose}
        contentClassName="h-[3.5rem]"
      />

      <main className="flex-1 bg-[#F8FAFC]">
        <AppPageContent
          as="section"
          data-testid="template-category-management-content"
          className="flex flex-col gap-[1rem] py-[1.5rem] pb-[8.25rem]"
        >
          {isLoading ? (
            [1, 2, 3].map((item) => (
              <div
                key={item}
                className="h-[6.625rem] w-full animate-pulse rounded-[0.5rem] border border-[#EEF2F6] bg-white"
              />
            ))
          ) : categories.length > 0 ? (
            categories.map((category) => (
              <article
                key={category.id}
                className="flex w-full flex-col justify-center gap-[0.625rem] rounded-[0.5rem] border border-[#EEF2F6] bg-white p-[1rem]"
              >
                <h2 className="min-w-0 truncate text-[1rem] font-medium leading-[1.25rem] text-[#121926]">
                  {category.name}
                </h2>
                <div className="flex h-[2.75rem] items-center gap-[0.625rem]">
                  <label htmlFor={`template-category-display-${category.id}`} className="sr-only">
                    {category.name} 카테고리명
                  </label>
                  <input
                    id={`template-category-display-${category.id}`}
                    value={category.name}
                    readOnly
                    className="h-[2.75rem] min-w-0 flex-1 rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none"
                  />
                  <button
                    type="button"
                    onClick={() => setEditingCategory(category)}
                    className="flex h-[2.125rem] w-[3.25rem] shrink-0 items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.98]"
                  >
                    수정
                  </button>
                  <button
                    type="button"
                    onClick={() => setDeleteTarget(category)}
                    className="flex h-[2.125rem] w-[3.25rem] shrink-0 items-center justify-center rounded-[0.5rem] border border-[#FDA29B] bg-white px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] text-[#F04438] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.98]"
                  >
                    삭제
                  </button>
                </div>
              </article>
            ))
          ) : (
            <div className="flex min-h-[6.625rem] w-full items-center justify-center rounded-[0.5rem] border border-dashed border-[#E3E8EF] bg-white px-[1rem] py-[2rem] text-center text-[0.875rem] font-semibold leading-[1.125rem] text-[#697586]">
              등록된 카테고리가 없습니다.
            </div>
          )}

          <button
            type="button"
            onClick={() => setIsCreateModalOpen(true)}
            className="flex h-[3.5rem] w-full items-center justify-center gap-[0.625rem] rounded-[0.5rem] border border-[#9DC4FF] bg-white px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] text-[#2B7FFF] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
          >
            <Plus className="h-[1.5rem] w-[1.5rem]" strokeWidth={2.25} aria-hidden="true" />
            카테고리 추가
          </button>
        </AppPageContent>
      </main>

      <footer className="sticky bottom-0 z-20 w-full bg-white">
        <AppPageContent className="px-[1rem] pb-[0.75rem] pt-[0.5rem]">
          <button
            type="button"
            onClick={onClose}
            className="flex h-[3.4375rem] w-full items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
          >
            변경내용 저장
          </button>
        </AppPageContent>
      </footer>

      <TemplateCategoryModal
        isOpen={isCreateModalOpen}
        mode="create"
        onClose={() => setIsCreateModalOpen(false)}
        onCreate={onCreateCategory}
      />

      <TemplateCategoryModal
        isOpen={Boolean(editingCategory)}
        mode="edit"
        category={editingCategory}
        onClose={() => setEditingCategory(null)}
        onUpdate={onUpdateCategory}
      />

      {deleteTarget && (
        <div className="fixed inset-0 z-[120] flex items-center justify-center bg-black/70 px-[1rem]">
          <section
            role="dialog"
            aria-modal="true"
            aria-labelledby="template-category-delete-title"
            aria-describedby="template-category-delete-description"
            className="w-full max-w-[20.5rem] overflow-hidden rounded-[1rem] bg-white shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]"
          >
            <div className="flex w-full flex-col items-center gap-[1rem] bg-white px-[1.25rem] pb-[1.25rem] pt-[2rem] text-center">
              <img
                src={`${TEMPLATE_ASSET_BASE_PATH}/warning-triangle.svg`}
                alt=""
                aria-hidden="true"
                className="h-[2.5rem] w-[2.5rem] shrink-0"
              />
              <div className="flex w-full flex-col gap-[0.5rem]">
                <h2
                  id="template-category-delete-title"
                  className="text-center text-[1.125rem] font-semibold leading-[1.4375rem] text-[#121926]"
                >
                  카테고리 삭제
                </h2>
                <p
                  id="template-category-delete-description"
                  className="text-center text-[0.9375rem] font-normal leading-[1.40625rem] text-[#697586]"
                >
                  정말 삭제하시겠습니까?
                </p>
                {deleteErrorMessage && (
                  <p className="text-center text-[0.75rem] font-medium leading-[0.9375rem] text-[#F04438]">
                    {deleteErrorMessage}
                  </p>
                )}
              </div>
            </div>
            <footer className="flex h-[5.1875rem] w-full items-center gap-[0.75rem] bg-white px-[1rem] pb-[1rem] pt-[0.75rem]">
              <button
                type="button"
                onClick={() => {
                  if (isDeleting) {
                    return;
                  }
                  setDeleteTarget(null);
                  setDeleteErrorMessage('');
                }}
                disabled={isDeleting}
                className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] bg-[#EEF2F6] px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] text-[#4B5565] transition disabled:cursor-not-allowed disabled:opacity-60"
              >
                취소
              </button>
              <button
                type="button"
                onClick={async () => {
                  setIsDeleting(true);
                  setDeleteErrorMessage('');
                  try {
                    await onDeleteCategory(deleteTarget.id);
                    setDeleteTarget(null);
                  } catch (error: any) {
                    setDeleteErrorMessage(error?.response?.data?.errorMessage || '카테고리를 삭제하지 못했습니다.');
                  } finally {
                    setIsDeleting(false);
                  }
                }}
                disabled={isDeleting}
                className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] bg-[#F04438] px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition disabled:cursor-not-allowed disabled:opacity-60"
              >
                {isDeleting ? '삭제 중...' : '확인'}
              </button>
            </footer>
          </section>
        </div>
      )}
    </div>
  );
};
