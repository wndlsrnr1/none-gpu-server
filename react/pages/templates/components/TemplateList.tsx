import React, { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Template } from '../../../types';
import { compareTemplatesByDefaultThenDate } from '../../../api/modules/templates';
import { Pagination } from '../../../components/Components';

interface TemplateListProps {
  templates: Template[];
  totalCount: number;
  currentPage: number;
  itemsPerPage: number;
  isLoading?: boolean;
  onPageChange: (page: number) => void;
  onDelete: (id: string) => void;
}

interface TemplateManagementCardProps {
  template: Template;
  isMenuOpen: boolean;
  onToggleMenu: (id: string) => void;
  onCloseMenu: () => void;
  onDelete: (id: string) => void;
}

const TEMPLATE_ASSET_BASE_PATH = '/assets/templates';

const getTemplateTags = (template: Template): string[] => {
  const sectionSource =
    template.allSections && template.allSections.length > 0
      ? template.allSections
      : template.sections || [];

  const enabledSectionTags = sectionSource
    .filter((section) => section.isEnabled)
    .map((section) => section.name.trim())
    .filter((name) => name.length > 0);

  const tags = enabledSectionTags.length > 0 ? enabledSectionTags : template.tags || [];

  return Array.from(new Set(tags.map((tag) => tag.trim()).filter((tag) => tag.length > 0))).slice(0, 7);
};

const DotsThreeVerticalIcon: React.FC = () => (
  <svg
    className="h-[1.25rem] w-[1.25rem]"
    viewBox="0 0 20 20"
    fill="none"
    aria-hidden="true"
  >
    <path
      d="M10 5.42C10.69 5.42 11.25 4.86 11.25 4.17C11.25 3.48 10.69 2.92 10 2.92C9.31 2.92 8.75 3.48 8.75 4.17C8.75 4.86 9.31 5.42 10 5.42Z"
      fill="currentColor"
    />
    <path
      d="M10 11.25C10.69 11.25 11.25 10.69 11.25 10C11.25 9.31 10.69 8.75 10 8.75C9.31 8.75 8.75 9.31 8.75 10C8.75 10.69 9.31 11.25 10 11.25Z"
      fill="currentColor"
    />
    <path
      d="M10 17.08C10.69 17.08 11.25 16.52 11.25 15.83C11.25 15.14 10.69 14.58 10 14.58C9.31 14.58 8.75 15.14 8.75 15.83C8.75 16.52 9.31 17.08 10 17.08Z"
      fill="currentColor"
    />
  </svg>
);

const TemplateManagementCard: React.FC<TemplateManagementCardProps> = ({
  template,
  isMenuOpen,
  onToggleMenu,
  onCloseMenu,
  onDelete,
}) => {
  const navigate = useNavigate();
  const tags = getTemplateTags(template);

  const handleOpenDetail = (event: React.MouseEvent<HTMLAnchorElement>): void => {
    event.preventDefault();
    onCloseMenu();
    navigate(`/templates/${template.id}`);
  };

  const handleDelete = (): void => {
    onCloseMenu();
    if (window.confirm('회의록 형식을 삭제할까요?')) {
      onDelete(template.id);
    }
  };

  return (
    <article
      data-testid="template-management-card"
      className="relative w-full"
    >
      <a
        href={`/templates/${template.id}`}
        onClick={handleOpenDetail}
        className="flex min-h-[10.9375rem] w-full flex-col rounded-[0.75rem] border border-[#EEF2F6] bg-white p-[1rem] text-left shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
      >
        <div className="flex h-[1.3125rem] w-full items-center justify-between gap-[0.375rem] pr-[2rem]">
          <div className="flex min-w-0 items-center gap-[0.375rem]">
            {template.isDefault && (
              <span className="inline-flex h-[1.3125rem] items-center justify-center rounded-[0.25rem] bg-[#2B7FFF] px-[0.3125rem] py-[0.1875rem] text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-white">
                Default
              </span>
            )}
            <span className="inline-flex h-[1.3125rem] items-center justify-center rounded-[0.25rem] bg-[#EAF2FF] px-[0.3125rem] py-[0.1875rem] text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-[#2B7FFF]">
              Custom
            </span>
          </div>
        </div>

        <div className="mt-[0.8125rem] flex w-full flex-col gap-[0.375rem]">
          <h3 className="min-w-0 truncate text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
            {template.name}
          </h3>
          <p className="line-clamp-2 min-h-[1.0625rem] text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#697586]">
            {template.description || '양식 설명입니다. 두 줄까지 노출됩니다.'}
          </p>
        </div>

        {tags.length > 0 && (
          <div className="mt-[0.625rem] flex max-h-[3.5rem] flex-wrap content-start gap-[0.375rem] overflow-hidden">
            {tags.map((tag) => (
              <span
                key={tag}
                className="inline-flex h-[1.5625rem] items-center justify-center rounded-[0.375rem] border border-[#EEF2F6] bg-[#F8FAFC] px-[0.5rem] py-[0.25rem] text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#697586]"
              >
                #{tag}
              </span>
            ))}
          </div>
        )}
      </a>

      <div className="absolute right-[0.875rem] top-[0.875rem] z-10">
        <button
          type="button"
          aria-label={`${template.name} 더보기`}
          aria-expanded={isMenuOpen}
          onClick={() => onToggleMenu(template.id)}
          className="flex h-[1.75rem] w-[1.75rem] items-center justify-center rounded-[0.5rem] text-[#697586] transition hover:bg-[#F8FAFC] active:scale-95"
        >
          <DotsThreeVerticalIcon />
        </button>

        {isMenuOpen && (
          <div className="absolute right-0 top-[2rem] flex w-[6.25rem] flex-col rounded-[0.5rem] border border-[#EEF2F6] bg-white p-[0.125rem] shadow-[0px_0.25rem_0.5rem_-0.125rem_rgba(16,24,40,0.1),0px_0.125rem_0.25rem_-0.125rem_rgba(16,24,40,0.06)]">
            <button
              type="button"
              onClick={() => {
                onCloseMenu();
                navigate(`/templates/${template.id}/edit`);
              }}
              className="flex h-[2.125rem] w-full items-center justify-center rounded-[0.375rem] px-[0.75rem] text-center text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#364152] transition hover:bg-[#F8FAFC]"
            >
              수정
            </button>
            <button
              type="button"
              onClick={handleDelete}
              className="flex h-[2.125rem] w-full items-center justify-center rounded-[0.375rem] px-[0.75rem] text-center text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#F04438] transition hover:bg-[#FEF3F2]"
            >
              삭제
            </button>
          </div>
        )}
      </div>
    </article>
  );
};

export const TemplateList: React.FC<TemplateListProps> = ({
  templates,
  totalCount,
  currentPage,
  itemsPerPage,
  isLoading = false,
  onPageChange,
  onDelete,
}) => {
  const navigate = useNavigate();
  const [openMenuTemplateId, setOpenMenuTemplateId] = useState<string | null>(null);
  const sortedTemplates = useMemo(
    () => [...templates].sort(compareTemplatesByDefaultThenDate),
    [templates],
  );

  const handleToggleMenu = (id: string): void => {
    setOpenMenuTemplateId((currentId) => (currentId === id ? null : id));
  };

  return (
    <div className="flex w-full flex-col gap-[1.5rem]">
      <section className="flex w-full flex-col gap-[0.5rem]">
        <h2 className="text-[1.375rem] font-semibold leading-[1.75rem] tracking-[-0.02em] text-[#121926]">
          회의(보고) 양식
        </h2>
        <p className="text-[0.9375rem] font-medium leading-[1.4375rem] tracking-[-0.02em] text-[#697586]">
          우리만의 문서스타일로 만들 수 있는 기능입니다
        </p>
      </section>

      <button
        type="button"
        onClick={() => navigate('/templates/new')}
        className="inline-flex min-h-[2.75rem] w-fit max-w-full items-center justify-center gap-[0.375rem] rounded-[0.5rem] bg-[#2B7FFF] px-[1.125rem] py-[0.75rem] text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-white shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition active:scale-[0.98]"
      >
        <img
          src={`${TEMPLATE_ASSET_BASE_PATH}/plus.svg`}
          alt=""
          aria-hidden="true"
          className="h-[1.25rem] w-[1.25rem] shrink-0"
        />
        <span className="min-w-0 text-center">
          우리회사 회의 ( 보고 ) 양식 추가
        </span>
      </button>

      {isLoading ? (
        <section className="flex w-full flex-col gap-[0.75rem]">
          {[1, 2, 3].map((item) => (
            <div
              key={item}
              className="min-h-[10.9375rem] w-full animate-pulse rounded-[0.75rem] border border-[#EEF2F6] bg-white"
            />
          ))}
        </section>
      ) : sortedTemplates.length > 0 ? (
        <section className="flex w-full flex-col gap-[0.75rem]">
          {sortedTemplates.map((template) => (
            <TemplateManagementCard
              key={template.id}
              template={template}
              isMenuOpen={openMenuTemplateId === template.id}
              onToggleMenu={handleToggleMenu}
              onCloseMenu={() => setOpenMenuTemplateId(null)}
              onDelete={onDelete}
            />
          ))}
          <Pagination
            ariaLabel="템플릿 목록 페이지"
            currentPage={currentPage}
            totalItems={totalCount}
            itemsPerPage={itemsPerPage}
            onPageChange={onPageChange}
          />
        </section>
      ) : (
        <section className="flex w-full flex-col gap-[0.75rem]">
          <div className="rounded-[0.75rem] border border-dashed border-[#E3E8EF] bg-white px-[1.25rem] py-[2.5rem] text-center">
            <p className="text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#697586]">
              등록된 회의(보고) 양식이 없습니다.
            </p>
          </div>
          <Pagination
            ariaLabel="템플릿 목록 페이지"
            currentPage={currentPage}
            totalItems={totalCount}
            itemsPerPage={itemsPerPage}
            onPageChange={onPageChange}
          />
        </section>
      )}
    </div>
  );
};
