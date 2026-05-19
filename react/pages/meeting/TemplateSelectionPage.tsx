
import React, { useEffect, useMemo, useState } from 'react';
import { Navigate } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { Template, DraftMeeting } from '../../types';
import templatesApi, { compareTemplatesByDefaultThenDate } from '../../api/modules/templates';
import {
  AppBottomActionBar,
  AppPageContent,
  AppPageHeader,
  AppPageShell,
  Pagination,
} from '../../components/Components';

const TEMPLATE_SELECTION_ITEMS_PER_PAGE = 5;

interface TemplateSelectionPageProps {
  draft: DraftMeeting | null;
  updateDraft: (updates: Partial<DraftMeeting>) => void;
  onStartAsyncProcessing?: (templateId: string) => Promise<void>;
}

interface TemplateSelectionCardProps {
  template: Template;
  isSelected: boolean;
  onSelect: (id: string) => void;
}

const cx = (...classes: Array<string | false | null | undefined>): string =>
  classes.filter(Boolean).join(' ');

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

const TemplateSelectionCard: React.FC<TemplateSelectionCardProps> = ({
  template,
  isSelected,
  onSelect,
}) => {
  const tags = getTemplateTags(template);

  return (
    <button
      type="button"
      aria-label={template.name}
      aria-pressed={isSelected}
      data-testid="template-selection-card"
      onClick={() => onSelect(template.id)}
      className={cx(
        'w-full min-h-[10.9375rem] rounded-[0.75rem] bg-white p-[1rem] text-left transition active:scale-[0.99]',
        'border',
        isSelected ? 'border-[#2B7FFF]' : 'border-[#EEF2F6]',
      )}
    >
      <div className="flex h-[1.3125rem] w-full items-center justify-between gap-[0.375rem]">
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

        <span
          className={cx(
            'flex h-[1.25rem] w-[1.25rem] shrink-0 items-center justify-center rounded-[0.375rem]',
            isSelected ? 'bg-[#2B7FFF]' : 'border border-[#E3E8EF] bg-white',
          )}
          aria-hidden="true"
        >
          {isSelected && (
            <svg className="h-[0.875rem] w-[0.875rem]" viewBox="0 0 14 14" fill="none" aria-hidden="true">
              <path
                d="M3.5 7.25L5.83 9.58L10.5 4.92"
                stroke="white"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          )}
        </span>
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
    </button>
  );
};

export const TemplateSelectionPage: React.FC<TemplateSelectionPageProps> = ({
  draft,
  updateDraft,
  onStartAsyncProcessing,
}) => {
  const [currentPage, setCurrentPage] = useState(1);
  const { data, isLoading, isPlaceholderData } = useQuery({
    ...templatesApi.getTemplatesPage({
      page: currentPage - 1,
      size: TEMPLATE_SELECTION_ITEMS_PER_PAGE,
      sort: 'createdAt,desc',
    }),
    enabled: !!draft,
    placeholderData: (previousData) => previousData,
  });
  const templates = data?.templates || [];
  const totalCount = data?.totalCount || 0;
  const totalPages = Math.max(1, Math.ceil(totalCount / TEMPLATE_SELECTION_ITEMS_PER_PAGE));
  const sortedTemplates = useMemo(
    () => [...templates].sort(compareTemplatesByDefaultThenDate),
    [templates],
  );
  const [selectedId, setSelectedId] = useState<string>('');
  const [isUploading, setIsUploading] = useState(false);

  useEffect(() => {
    if (!isPlaceholderData && currentPage > totalPages) {
      setCurrentPage(totalPages);
    }
  }, [currentPage, isPlaceholderData, totalPages]);

  useEffect(() => {
    if (sortedTemplates.length === 0) {
      setSelectedId('');
      return;
    }

    if (sortedTemplates.some((template) => template.id === selectedId)) {
      return;
    }

    const defaultTemplate = sortedTemplates.find((template) => template.isDefault);
    const firstSelectableTemplate = sortedTemplates[0];

    setSelectedId(defaultTemplate?.id || firstSelectableTemplate?.id || '');
  }, [selectedId, sortedTemplates]);

  const hasSelectableTemplate = sortedTemplates.length > 0;

  if (!draft) return <Navigate to="/main" />;

  const handleNext = async (): Promise<void> => {
    if (!onStartAsyncProcessing) return;
    setIsUploading(true);
    updateDraft({ templateId: selectedId });
    try {
      await onStartAsyncProcessing(selectedId);
    } catch (error) {
      console.error('Failed to start:', error);
      setIsUploading(false);
    }
  };

  return (
    <AppPageShell background="bg-white" className="flex flex-col">
      <AppPageHeader
        title="양식 선택"
        contentClassName="h-[3.5rem]"
      />

      <main className="flex-1 overflow-y-auto bg-[#F8FAFC]">
        <AppPageContent className="flex flex-col gap-[1.5rem] py-[1.5rem] pb-[7.5rem]">
          <section className="flex flex-col gap-[0.5rem]">
            <h2 className="text-[1.375rem] font-semibold leading-[1.75rem] tracking-[-0.02em] text-[#121926]">
              어떤 형식으로 요약할까요?
            </h2>
            <p className="text-[0.9375rem] font-medium leading-[1.4375rem] tracking-[-0.02em] text-[#697586]">
              회의 성격에 맞는 양식을 선택해주세요.
            </p>
          </section>

          {isLoading ? (
            <section className="flex flex-col gap-[0.75rem]">
              {[1, 2, 3].map((item) => (
                <div
                  key={item}
                  className="min-h-[10.9375rem] w-full animate-pulse rounded-[0.75rem] border border-[#EEF2F6] bg-white"
                />
              ))}
            </section>
          ) : !hasSelectableTemplate ? (
            <section className="flex flex-col gap-[0.75rem]">
              <div className="rounded-[0.75rem] border border-[#EEF2F6] bg-white p-[1rem] text-center">
                <p className="text-[0.9375rem] font-medium leading-[1.4375rem] tracking-[-0.02em] text-[#697586]">
                  사용 가능한 양식이 없습니다.
                </p>
                <p className="mt-[0.25rem] text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#9AA4B2]">
                  양식 관리에서 새 양식을 만들어주세요.
                </p>
              </div>
              <Pagination
                ariaLabel="템플릿 선택 페이지"
                currentPage={currentPage}
                totalItems={totalCount}
                itemsPerPage={TEMPLATE_SELECTION_ITEMS_PER_PAGE}
                onPageChange={setCurrentPage}
              />
            </section>
          ) : (
            <section className="flex flex-col gap-[0.75rem]">
              {sortedTemplates.map((template) => (
                <TemplateSelectionCard
                  key={template.id}
                  template={template}
                  isSelected={selectedId === template.id}
                  onSelect={setSelectedId}
                />
              ))}
              <Pagination
                ariaLabel="템플릿 선택 페이지"
                currentPage={currentPage}
                totalItems={totalCount}
                itemsPerPage={TEMPLATE_SELECTION_ITEMS_PER_PAGE}
                onPageChange={setCurrentPage}
              />
            </section>
          )}
        </AppPageContent>
      </main>

      <AppBottomActionBar>
        <button
          type="button"
          onClick={handleNext}
          disabled={!selectedId || isUploading || isLoading || !hasSelectableTemplate}
          className={cx(
            'flex h-[3.4375rem] w-full items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] py-[1rem]',
            'text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-white',
            'shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition active:scale-[0.99]',
            (!selectedId || isUploading || isLoading || !hasSelectableTemplate) && 'cursor-not-allowed opacity-50',
          )}
        >
          {isUploading ? '생성 중...' : '선택한 양식으로 회의기록 생성'}
        </button>
      </AppBottomActionBar>
    </AppPageShell>
  );
};
