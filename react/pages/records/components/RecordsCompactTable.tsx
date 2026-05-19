import React from 'react';
import { Meeting } from '../../../types';

export interface RecordsCompactTableColumn {
  key: string;
  header: string;
  widthClassName: string;
  renderCell: (meeting: Meeting) => React.ReactNode;
  headerClassName?: string;
  cellClassName?: string;
}

interface RecordsCompactTableProps {
  meetings: Meeting[];
  columns: RecordsCompactTableColumn[];
  isLoading: boolean;
  onSelectMeeting: (id: string) => void;
}

export const RecordsCompactTable: React.FC<RecordsCompactTableProps> = ({
  meetings,
  columns,
  isLoading,
  onSelectMeeting,
}) => {
  const tableMinWidthClassName = columns.length > 2 ? 'min-w-[35rem]' : 'min-w-full';

  return (
    <div data-testid="records-compact-scroll" className="w-full overflow-x-auto border-y border-[#CDD5DF]">
      <div className={tableMinWidthClassName}>
        <div className="flex h-[1.9375rem] w-full bg-[#EEF2F6]">
          <div className="flex h-full w-[5.9375rem] shrink-0 items-center border-r border-[#E3E8EF] px-[0.5rem] py-[0.5rem]">
            <span className="text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-[#697586]">
              생성일시
            </span>
          </div>
          <div className="flex h-full min-w-0 flex-1 items-center border-r border-[#E3E8EF] px-[0.5rem] py-[0.5rem]">
            <span className="text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-[#697586]">
              회의록
            </span>
          </div>
          {columns.map((column: RecordsCompactTableColumn, index: number) => (
            <div
              key={column.key}
              data-testid={`records-header-${column.key}`}
              className={`flex h-full ${column.widthClassName} shrink-0 items-center px-[0.5rem] py-[0.5rem] ${index < columns.length - 1 ? 'border-r border-[#E3E8EF]' : ''} ${column.headerClassName ?? ''}`}
            >
              <span className="min-w-0 truncate text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-[#697586]">
                {column.header}
              </span>
            </div>
          ))}
        </div>

        {isLoading ? (
          <div className="divide-y divide-[#EEF2F6]">
            {Array.from({ length: 7 }).map((_, rowIndex: number) => (
              <div key={rowIndex} className="flex h-[2.5625rem] w-full animate-pulse bg-white">
                <div className="h-full w-[5.9375rem] shrink-0 border-r border-[#EEF2F6] px-[0.5rem] py-[0.75rem]">
                  <div className="h-[1.0625rem] rounded bg-[#EEF2F6]" />
                </div>
                <div className="h-full min-w-0 flex-1 border-r border-[#EEF2F6] px-[0.5rem] py-[0.75rem]">
                  <div className="h-[1.0625rem] rounded bg-[#EEF2F6]" />
                </div>
                {columns.map((column: RecordsCompactTableColumn, columnIndex: number) => (
                  <div
                    key={column.key}
                    className={`h-full ${column.widthClassName} shrink-0 px-[0.5rem] py-[0.75rem] ${columnIndex < columns.length - 1 ? 'border-r border-[#EEF2F6]' : ''}`}
                  >
                    <div className="h-[1.0625rem] rounded bg-[#EEF2F6]" />
                  </div>
                ))}
              </div>
            ))}
          </div>
        ) : meetings.length > 0 ? (
          <div className="divide-y divide-[#EEF2F6]">
            {meetings.map((meeting: Meeting) => (
              <div
                key={meeting.id}
                role="button"
                tabIndex={0}
                onClick={() => onSelectMeeting(meeting.id)}
                onKeyDown={(event: React.KeyboardEvent<HTMLDivElement>) => {
                  if (event.key !== 'Enter' && event.key !== ' ') {
                    return;
                  }
                  event.preventDefault();
                  onSelectMeeting(meeting.id);
                }}
                className="flex h-[2.5625rem] w-full cursor-pointer bg-white text-left transition active:bg-[#F8FAFC]"
              >
                <span className="flex h-full w-[5.9375rem] shrink-0 items-center border-r border-[#EEF2F6] px-[0.5rem] py-[0.75rem]">
                  <span className="min-w-0 truncate text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#121926]">
                    {meeting.date ? new Date(meeting.date).toISOString().slice(0, 10) : ''}
                  </span>
                </span>
                <span className="flex h-full min-w-0 flex-1 items-center border-r border-[#EEF2F6] px-[0.5rem] py-[0.75rem]">
                  <span className="min-w-0 truncate text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#121926]">
                    {meeting.title}
                  </span>
                </span>
                {columns.map((column: RecordsCompactTableColumn, index: number) => (
                  <span
                    key={column.key}
                    data-testid={`records-column-${column.key}`}
                    className={`flex h-full ${column.widthClassName} shrink-0 items-center px-[0.5rem] py-[0.75rem] ${index < columns.length - 1 ? 'border-r border-[#EEF2F6]' : ''} ${column.cellClassName ?? ''}`}
                  >
                    <span className="flex min-w-0 items-center truncate text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#121926]">
                      {column.renderCell(meeting)}
                    </span>
                  </span>
                ))}
              </div>
            ))}
          </div>
        ) : (
          <div className="flex h-[2.5625rem] w-full items-center justify-center bg-white px-[0.5rem]">
            <span className="text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#697586]">
              표시할 회의록이 없습니다
            </span>
          </div>
        )}
      </div>
    </div>
  );
};
