import React from 'react';
import { useQuery } from '@tanstack/react-query';
import { AppPageContent, AppPageHeader, AppPageShell, Modal } from '../../components/Components';
import templatesApi from '../../api/modules/templates';
import { useTemplates } from '../../hooks/useTemplates';
import { TemplateList } from './components/TemplateList';

const TEMPLATE_MANAGER_ITEMS_PER_PAGE = 5;

export const TemplateManagerPage: React.FC = () => {
  const { handleDeleteTemplate: deleteTemplate } = useTemplates({
    fetchTemplates: false,
    fetchCategories: false,
  });
  const [currentPage, setCurrentPage] = React.useState<number>(1);
  const [isDeleteErrorModalOpen, setIsDeleteErrorModalOpen] = React.useState<boolean>(false);
  const [deleteErrorTitle, setDeleteErrorTitle] = React.useState<string>('삭제 실패');
  const [deleteErrorMessage, setDeleteErrorMessage] = React.useState<string>('양식을 삭제하는 중 오류가 발생했습니다.');
  const { data, isLoading, isPlaceholderData } = useQuery({
    ...templatesApi.getTemplatesPage({
      page: currentPage - 1,
      size: TEMPLATE_MANAGER_ITEMS_PER_PAGE,
      sort: 'createdAt,desc',
    }),
    placeholderData: (previousData) => previousData,
  });
  const templates = data?.templates || [];
  const totalCount = data?.totalCount || 0;
  const totalPages = Math.max(1, Math.ceil(totalCount / TEMPLATE_MANAGER_ITEMS_PER_PAGE));

  React.useEffect(() => {
    if (!isPlaceholderData && currentPage > totalPages) {
      setCurrentPage(totalPages);
    }
  }, [currentPage, isPlaceholderData, totalPages]);

  const handleDeleteTemplate = async (id: string): Promise<void> => {
    try {
      await deleteTemplate(id);
      if (templates.length === 1 && currentPage > 1) {
        setCurrentPage(currentPage - 1);
      }
    } catch (error: unknown) {
      const responseData = typeof error === 'object' && error !== null && 'response' in error
        ? (error as { response?: { data?: { errorCode?: string; errorMessage?: string } } }).response?.data
        : undefined;
      const errorCode = responseData?.errorCode;
      const errorMessage = responseData?.errorMessage;

      if (errorCode === 'TEMPLATE_LAST_DELETION_FORBIDDEN') {
        setDeleteErrorTitle('삭제할 수 없습니다');
        setDeleteErrorMessage(errorMessage || '하나 이상의 템플릿은 반드시 남아 있어야 합니다.');
      } else {
        setDeleteErrorTitle('삭제 실패');
        setDeleteErrorMessage(errorMessage || '양식을 삭제하는 중 오류가 발생했습니다.');
      }

      setIsDeleteErrorModalOpen(true);
    }
  };

  return (
    <AppPageShell background="bg-white" className="flex flex-col font-sans text-[#121926]">
      <AppPageHeader
        title="회의 양식 관리"
        contentClassName="h-[3.5rem]"
      />

      <main className="flex-1 bg-[#F8FAFC]">
        <AppPageContent
          data-testid="templates-content"
          className="flex flex-col gap-[1.5rem] pb-[6rem] pt-[1.5rem]"
        >
          <TemplateList
            templates={templates}
            totalCount={totalCount}
            currentPage={currentPage}
            itemsPerPage={TEMPLATE_MANAGER_ITEMS_PER_PAGE}
            isLoading={isLoading}
            onPageChange={setCurrentPage}
            onDelete={handleDeleteTemplate}
          />
        </AppPageContent>
      </main>

      <Modal isOpen={isDeleteErrorModalOpen} title={deleteErrorTitle}>
        <div className="flex flex-col gap-[1.5rem] tracking-[-0.02em]">
          <p className="text-[0.9375rem] font-normal leading-[1.40625rem] text-[#4B5565]">{deleteErrorMessage}</p>
          <button
            type="button"
            onClick={() => setIsDeleteErrorModalOpen(false)}
            className="h-[3.4375rem] w-full rounded-[0.5rem] bg-[#2B7FFF] text-[1.125rem] font-semibold leading-[1.4375rem] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition-colors hover:bg-[#1F6FE5]"
          >
            확인
          </button>
        </div>
      </Modal>
    </AppPageShell>
  );
};
