import React from 'react';
import { useNavigate } from 'react-router';
import {
  AppPageContent,
  AppPageHeader,
  AppPageShell,
} from '../../components/Components';
import { useRecordsLogic } from '../../hooks/useRecordsLogic';
import { Meeting } from '../../types';
import {
  RecordsCompactTable,
  type RecordsCompactTableColumn,
} from './components/RecordsCompactTable';

export const AudioRecordsPage: React.FC = () => {
  const navigate = useNavigate();
  const { meetings, isLoading, handleDownloadAudio } = useRecordsLogic({
    itemsPerPage: 7,
  });

  const handleSelectMeeting = (id: string): void => {
    navigate(`/meetings/detail/${id}`);
  };

  const columns: RecordsCompactTableColumn[] = [
    {
      key: 'duration',
      header: '길이',
      widthClassName: 'w-[4.75rem]',
      renderCell: (meeting: Meeting): string =>
        meeting.durationSec > 0
          ? new Date(meeting.durationSec * 1000).toISOString().slice(11, 19)
          : '00:00:00',
    },
    {
      key: 'audio-download',
      header: '',
      widthClassName: 'w-[3.25rem]',
      headerClassName: 'justify-center',
      cellClassName: 'justify-center',
      renderCell: (meeting: Meeting): React.ReactNode => (
        <button
          type="button"
          aria-label={`${meeting.title} 녹음 다운로드`}
          className="flex h-7 w-7 items-center justify-center rounded-[0.375rem] transition hover:bg-[#EEF2F6] active:bg-[#E3E8EF]"
          onClick={(event: React.MouseEvent<HTMLButtonElement>) => {
            event.stopPropagation();
            void handleDownloadAudio(meeting.sessionId);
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
  ];

  return (
    <AppPageShell background="bg-[#F8FAFC]" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader title="음성 회의록 목록" />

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
