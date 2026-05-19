import React from 'react';
import { useNavigate, useSearchParams } from 'react-router';
import { Meeting, MeetingStatus, TemplateCategory } from '../../types';
import {
  AppPageContent,
  AppPageHeader,
  DownloadModal,
  MinutesDeleteModal,
  MinutesEmailModal,
  MinutesEmailSuccessModal,
} from '../../components/Components';
import { MeetingCard } from './components/MeetingCard';
import { Pagination } from './components/Pagination';
import { useRecordsLogic } from '../../hooks/useRecordsLogic';
import axiosInstance from '../../api/axiosInstance';
import { useMinutesDocumentActions } from '../../hooks/useMinutesDocumentActions';
import { useTemplateCategories } from '../../hooks/useTemplateCategories';

export const MeetingRecordsPage: React.FC = () => {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const [openMenuId, setOpenMenuId] = React.useState<string | null>(null);
  const requestedPage = Number(searchParams.get('page'));
  const currentPage = Number.isInteger(requestedPage) && requestedPage > 0 ? requestedPage : 1;
  const currentKeyword = searchParams.get('keyword')?.trim() ?? '';
  const [keywordInputValue, setKeywordInputValue] = React.useState<string>(currentKeyword);
  const isKeywordComposingRef = React.useRef<boolean>(false);
  const requestedCategoryId = Number(searchParams.get('categoryId'));
  const currentCategoryId =
    Number.isInteger(requestedCategoryId) && requestedCategoryId > 0
      ? requestedCategoryId
      : null;
  const {
    categories,
    isLoading: isCategoriesLoading,
    error: categoriesError,
  } = useTemplateCategories();
  const {
    meetings,
    totalCount,
    isLoading,
    isPlaceholderData,
    itemsPerPage,
    handleDelete,
    isDeleting,
  } = useRecordsLogic({
    page: currentPage,
    keyword: currentKeyword,
    categoryId: currentCategoryId,
  });
  const totalPages = Math.max(1, Math.ceil(totalCount / itemsPerPage));

  const setPage = React.useCallback((pageNumber: number): void => {
    const nextPage = Math.max(1, Math.min(pageNumber, totalPages));
    const nextParams = new URLSearchParams(searchParams);

    if (nextPage <= 1) {
      nextParams.delete('page');
    } else {
      nextParams.set('page', String(nextPage));
    }

    setSearchParams(nextParams);
  }, [searchParams, setSearchParams, totalPages]);

  const commitKeywordToUrl = React.useCallback((keyword: string): void => {
    const nextKeyword = keyword.trim();
    const nextParams = new URLSearchParams(searchParams);

    nextParams.delete('page');

    if (nextKeyword.length === 0) {
      nextParams.delete('keyword');
    } else {
      nextParams.set('keyword', nextKeyword);
    }

    setSearchParams(nextParams);
  }, [searchParams, setSearchParams]);

  const setCategory = (categoryId: number | null): void => {
    const nextParams = new URLSearchParams(searchParams);

    nextParams.delete('page');

    if (categoryId === null) {
      nextParams.delete('categoryId');
    } else {
      nextParams.set('categoryId', String(categoryId));
    }

    setSearchParams(nextParams);
  };

  React.useEffect((): void => {
    if (isKeywordComposingRef.current) {
      return;
    }

    if (keywordInputValue.trim() === currentKeyword) {
      return;
    }

    setKeywordInputValue(currentKeyword);
  }, [currentKeyword]);

  React.useEffect((): void => {
    if (!isLoading && !isPlaceholderData && currentPage > totalPages) {
      setPage(totalPages);
    }
  }, [currentPage, isLoading, isPlaceholderData, setPage, totalPages]);

  const handleKeywordChange = (event: React.ChangeEvent<HTMLInputElement>): void => {
    const nextKeyword = event.target.value;

    setKeywordInputValue(nextKeyword);

    if (isKeywordComposingRef.current || event.nativeEvent.isComposing) {
      return;
    }

    commitKeywordToUrl(nextKeyword);
  };

  const handleKeywordCompositionStart = (): void => {
    isKeywordComposingRef.current = true;
  };

  const handleKeywordCompositionEnd = (
    event: React.CompositionEvent<HTMLInputElement>,
  ): void => {
    const nextKeyword = event.currentTarget.value;

    isKeywordComposingRef.current = false;
    setKeywordInputValue(nextKeyword);
    commitKeywordToUrl(nextKeyword);
  };

  const handleDetail = (id: string): void => {
    navigate(`/meetings/detail/${id}`);
  };

  const handleToggleMenu = (id: string): void => {
    setOpenMenuId((currentId: string | null): string | null =>
      currentId === id ? null : id,
    );
  };

  const handleCloseMenu = (): void => {
    setOpenMenuId(null);
  };
  
  const fetchMeetingDetails = async (id: string): Promise<Meeting | null> => {
    const meeting = meetings.find(m => m.id === id);
    if (!meeting) return null;

    try {
      const response = await axiosInstance.get(`/minutes/${id}`);
      const b = response.data.body;
      if (b) {
        const fullMeeting: Meeting = {
          id: String(b.id),
          sessionId: String(b.sessionId),
          title: b.title,
          date: b.meetingAt,
          status: MeetingStatus.COMPLETED,
          transcript: [],
          summary: b.summary,
          fullContent: b.fullContent,
          schedules: b.schedules || [],
          participants: b.participants || [],
          templateName: b.templateName,
          departmentName: b.departmentName,
          author: b.author,
          meetingOverview: b.meetingOverview,
          decisions: b.decisions || [],
          customFields: b.customFields,
          logoFileUrl: b.logoFileUrl,
          logoPosition: b.logoPosition || b.logPosition,
          emailRecipients: b.emailRecipients || [],
          createdById: b.createdById,
          createdAt: b.createdAt,
          durationSec: 0,
        };
        return fullMeeting;
      }
      return meeting;
    } catch (error) {
      console.error('Failed to fetch meeting details for download:', error);
      return meeting;
    }
  };

  const minutesActions = useMinutesDocumentActions({
    resolveMeetingById: fetchMeetingDetails,
    deleteMeetingById: handleDelete,
  });

  return (
    <div className="min-h-screen bg-white">
      <AppPageHeader title="회의 기록" />

      {/* Download Modal */}
      <DownloadModal 
        isOpen={!!minutesActions.downloadTarget} 
        meetingTitle={minutesActions.downloadTarget?.title || ''}
        onClose={minutesActions.closeDownload}
        onDownload={minutesActions.executeDownload}
      />

      <MinutesEmailModal
        isOpen={!!minutesActions.emailTarget}
        meetingTitle={minutesActions.emailTarget?.title || ''}
        initialRecipients={minutesActions.emailTarget?.emailRecipients || []}
        isSubmitting={minutesActions.isSendingEmail}
        onClose={minutesActions.closeEmail}
        onConfirm={minutesActions.executeSendEmail}
      />

      <MinutesEmailSuccessModal
        isOpen={!!minutesActions.emailSendResult}
        result={minutesActions.emailSendResult}
        onClose={minutesActions.closeEmailSuccess}
      />

      <MinutesDeleteModal
        isOpen={!!minutesActions.deleteTarget}
        meetingTitle={minutesActions.deleteTarget?.title || ''}
        isDeleting={minutesActions.isDeleting || isDeleting}
        onClose={minutesActions.closeDelete}
        onConfirm={minutesActions.executeDelete}
      />

      <main className="min-h-[calc(100vh-3.5rem)] bg-[#F8FAFC]">
        <AppPageContent
          data-testid="records-list-content"
          className="flex min-h-[calc(100vh-3.5rem)] flex-col pb-[6rem] pt-6"
        >
        
        <div
          data-testid="records-category-chip-row"
          className="no-scrollbar mb-3 flex min-h-[1.875rem] w-full flex-nowrap items-center gap-1.5 overflow-x-auto animate-enter"
        >
          {isCategoriesLoading ? (
            <p className="text-sm font-medium leading-[1.28] tracking-[-0.02em] text-[#9AA4B2]">
              카테고리를 불러오는 중입니다.
            </p>
          ) : categoriesError ? (
            <p className="text-sm font-medium leading-[1.28] tracking-[-0.02em] text-[#9AA4B2]">
              카테고리를 불러오지 못했습니다.
            </p>
          ) : (
            <>
              <button
                type="button"
                onClick={(): void => setCategory(null)}
                className={`flex h-[1.875rem] w-12 shrink-0 items-center justify-center rounded-full px-3 text-sm font-medium leading-[1.28] tracking-[-0.02em] transition active:scale-95 ${
                  currentCategoryId === null
                    ? 'bg-[#2B7FFF] text-white'
                    : 'border border-[#E3E8EF] bg-white text-[#364152]'
                }`}
              >
                전체
              </button>
              {categories.map((category: TemplateCategory): React.ReactElement => {
                const isSelected = currentCategoryId === category.id;

                return (
                  <button
                    key={category.id}
                    type="button"
                    onClick={(): void => setCategory(category.id)}
                    className={`flex h-[1.875rem] shrink-0 items-center justify-center whitespace-nowrap rounded-full px-3 text-sm font-medium leading-[1.28] tracking-[-0.02em] transition active:scale-95 ${
                      isSelected
                        ? 'bg-[#2B7FFF] text-white'
                        : 'border border-[#E3E8EF] bg-white text-[#364152]'
                    }`}
                  >
                    {category.name}
                  </button>
                );
              })}
            </>
          )}
        </div>

        <div className="relative mb-6 h-11 shrink-0 animate-enter">
          <img
            src="/assets/records/search-md.svg"
            alt=""
            aria-hidden="true"
            className="pointer-events-none absolute left-[0.875rem] top-1/2 h-5 w-5 -translate-y-1/2"
          />
          <input 
            type="text"
            value={keywordInputValue}
            onChange={handleKeywordChange}
            onCompositionStart={handleKeywordCompositionStart}
            onCompositionEnd={handleKeywordCompositionEnd}
            placeholder="회의 검색"
            className="h-11 w-full rounded-lg border border-[#E3E8EF] bg-white py-3 pl-[2.625rem] pr-[0.875rem] text-[1rem] font-normal leading-5 tracking-[-0.02em] text-[#121926] shadow-[0_1px_2px_rgba(16,24,40,0.05)] outline-none transition placeholder:text-[#9AA4B2] focus:border-[#9DC4FF] focus:ring-2 focus:ring-[#EAF2FF]"
          />
        </div>

        {isLoading ? (
          <div className="space-y-2.5">
             {[1, 2, 3].map(i => (
                <div
                  key={i}
                  className="h-[8.1875rem] w-full animate-pulse rounded-xl bg-white shadow-[0_1px_2px_rgba(16,24,40,0.05)]"
                />
             ))}
          </div>
        ) : meetings.length > 0 ? (
          <div className="animate-enter">
            <div className="space-y-2.5">
              {meetings.map((meeting) => (
                <MeetingCard 
                  key={meeting.id}
                  meeting={meeting}
                  onDetail={handleDetail}
                  onDownload={minutesActions.openDownload}
                  onEmail={minutesActions.openEmail}
                  onDelete={minutesActions.openDelete}
                  isMenuOpen={openMenuId === meeting.id}
                  onToggleMenu={handleToggleMenu}
                  onCloseMenu={handleCloseMenu}
                />
              ))}
            </div>
            
            <Pagination 
              currentPage={currentPage} 
              totalItems={totalCount} 
              itemsPerPage={itemsPerPage} 
              onPageChange={setPage} 
            />
          </div>
        ) : (
          <div className="flex flex-1 flex-col animate-enter">
            <div className="flex flex-1 items-center justify-center pb-20 text-center">
               <p className="text-[1rem] font-normal leading-5 tracking-[-0.02em] text-[#9AA4B2]">
                 검색 결과가 없습니다
               </p>
            </div>
            <Pagination
              currentPage={currentPage}
              totalItems={totalCount}
              itemsPerPage={itemsPerPage}
              onPageChange={setPage}
            />
          </div>
        )}
        </AppPageContent>
      </main>
    </div>
  );
};
