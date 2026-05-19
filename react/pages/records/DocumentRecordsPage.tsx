import React from 'react';
import { useNavigate } from 'react-router';
import {
  AppPageContent,
  AppPageHeader,
  AppPageShell,
  DownloadModal,
} from '../../components/Components';
import { useRecordsLogic } from '../../hooks/useRecordsLogic';
import { useMinutesDocumentActions } from '../../hooks/useMinutesDocumentActions';
import { Meeting } from '../../types';
import {
  RecordsCompactTable,
  type RecordsCompactTableColumn,
} from './components/RecordsCompactTable';

export const DocumentRecordsPage: React.FC = () => {
  const navigate = useNavigate();
  const { meetings, isLoading } = useRecordsLogic({
    itemsPerPage: 7,
  });

  const handleSelectMeeting = (id: string): void => {
    navigate(`/meetings/detail/${id}`);
  };

  const minutesActions = useMinutesDocumentActions({
    resolveMeetingById: async (id: string): Promise<Meeting | null> =>
      meetings.find((meeting: Meeting): boolean => meeting.id === id) ?? null,
  });

  const columns: RecordsCompactTableColumn[] = [
    {
      key: 'download',
      header: '다운로드',
      widthClassName: 'w-[4.75rem]',
      headerClassName: 'justify-center',
      cellClassName: 'justify-center',
      renderCell: (meeting: Meeting): React.ReactNode => (
        <button
          type="button"
          aria-label={`${meeting.title} 문서 다운로드`}
          className="flex h-7 w-7 items-center justify-center rounded-[0.375rem] transition hover:bg-[#EEF2F6] active:bg-[#E3E8EF]"
          onClick={(event: React.MouseEvent<HTMLButtonElement>) => {
            event.stopPropagation();
            void minutesActions.openDownload(meeting.id);
          }}
        >
          <img
            src="/assets/records/download-01.svg"
            alt=""
            aria-hidden="true"
            className="h-4 w-4"
          />
        </button>
      ),
    },
    {
      key: 'transcript-source',
      header: '회의전사 원본',
      widthClassName: 'w-[6.75rem]',
      headerClassName: 'justify-center',
      cellClassName: 'justify-center',
      renderCell: (meeting: Meeting): React.ReactNode => (
        <button
          type="button"
          aria-label={`${meeting.title} 회의 전사 원본 다운로드`}
          className="flex h-7 w-7 items-center justify-center rounded-[0.375rem] transition hover:bg-[#EEF2F6] active:bg-[#E3E8EF]"
          onClick={(event: React.MouseEvent<HTMLButtonElement>) => {
            event.stopPropagation();
            void minutesActions.downloadTranscriptSource(meeting);
          }}
        >
          <img
            src="/assets/records/download-01.svg"
            alt=""
            aria-hidden="true"
            className="h-4 w-4"
          />
        </button>
      ),
    },
    {
      key: 'size',
      header: '용량',
      widthClassName: 'w-[4.75rem]',
      renderCell: (meeting: Meeting): string => {
        const bytes = Math.max(0, Math.floor(meeting.documentSizeBytes ?? 0));
        if (bytes === 0) {
          return '0 B';
        }
        if (bytes < 1024) {
          return `${bytes} B`;
        }

        const units = ['KB', 'MB', 'GB'];
        let value = bytes / 1024;
        let unitIndex = 0;
        while (value >= 1024 && unitIndex < units.length - 1) {
          value /= 1024;
          unitIndex += 1;
        }
        return `${value.toFixed(1)} ${units[unitIndex]}`;
      },
    },
  ];

  return (
    <AppPageShell background="bg-[#F8FAFC]" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader title="회의록 문서 목록" />

      <DownloadModal
        isOpen={!!minutesActions.downloadTarget}
        meetingTitle={minutesActions.downloadTarget?.title || ''}
        onClose={minutesActions.closeDownload}
        onDownload={(format: 'word' | 'pdf' | 'hwp') => {
          void minutesActions.executeDownload(format);
        }}
      />

      <AppPageContent as="main" className="flex flex-1 flex-col pb-[6rem] pt-[1.5rem]">
        <RecordsCompactTable
          meetings={meetings}
          columns={columns}
          isLoading={isLoading}
          onSelectMeeting={handleSelectMeeting}
        />
      </AppPageContent>
    </AppPageShell>
  );
};
