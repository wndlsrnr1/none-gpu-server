import React from "react";
import {
  Card,
  ProgressBar,
  Button,
  RollingNumber,
} from "../../../components/Components";
import { Meeting } from "../../../types";

const MAIN_COMPACT_BREAKPOINT_PX = 640;

interface CreditWidgetProps {
  credit: number;
  isLoading?: boolean;
  onClick: () => void;
}

export const CreditWidget: React.FC<CreditWidgetProps> = ({
  credit,
  isLoading,
  onClick,
}) => {
  const hours = Math.floor(credit / 60);
  const minutes = credit % 60;

  return (
    <div className="mb-4 sm:mb-6 opacity-0 animate-enter">
      <Card
        onClick={onClick}
        className="relative overflow-hidden border-0 !bg-white !p-4 sm:!p-6 shadow-ios hover:shadow-ios-lg transition-shadow"
      >
        <div className="flex justify-between items-start mb-5 sm:mb-10">
          <h3 className="text-[17px] font-bold text-gray-900 tracking-tight">
            남은 이용시간
          </h3>
          <span className="text-[11px] text-gray-400 font-normal tracking-tight mt-1">
            최초 회원가입 시 5시간 무료 제공
          </span>
        </div>

        <div className="mb-4 sm:mb-6">
          <h2 className="text-[34px] font-extrabold text-gray-900 tracking-tight leading-none flex items-baseline">
            {/* Rolling Number API Usage: Time (Hours) */}
            <RollingNumber value={hours} isLoading={isLoading} minDigits={1} />
            <span className="text-xl font-semibold ml-1 mr-2 text-gray-900 translate-y-[-2px]">
              시간
            </span>

            {/* Rolling Number API Usage: Time (Minutes) */}
            <RollingNumber
              value={minutes}
              minDigits={2}
              isLoading={isLoading}
            />
            <span className="text-xl font-semibold ml-1 text-gray-900 translate-y-[-2px]">
              분
            </span>
          </h2>
        </div>

        <ProgressBar
          percentage={isLoading ? 0 : Math.min((credit / 180) * 100, 100)}
        />
      </Card>
    </div>
  );
};

interface RecentMeetingListProps {
  meetings: Meeting[];
  onMeetingClick: (id: string) => void;
  onViewAll: () => void;
  isLoading?: boolean; // Added isLoading prop
}

export const RecentMeetingList: React.FC<RecentMeetingListProps> = ({
  meetings,
  onMeetingClick,
  onViewAll,
  isLoading = false,
}) => {
  const [isCompactMobile, setIsCompactMobile] = React.useState<boolean>(() => {
    if (typeof window === "undefined") {
      return false;
    }

    return window.innerWidth < MAIN_COMPACT_BREAKPOINT_PX;
  });

  React.useEffect(() => {
    const updateViewportMode = (): void => {
      setIsCompactMobile(window.innerWidth < MAIN_COMPACT_BREAKPOINT_PX);
    };

    updateViewportMode();
    window.addEventListener("resize", updateViewportMode);

    return () => {
      window.removeEventListener("resize", updateViewportMode);
    };
  }, []);

  const previewMeetings = meetings.slice(0, isCompactMobile ? 2 : 3);

  return (
    <div
      className="mb-6 sm:mb-10 opacity-0 animate-enter"
      style={{ animationDelay: "0.1s" }}
    >
      <div className="bg-white rounded-[16px] shadow-ios overflow-hidden hover-3d">
        <button
          onClick={onViewAll}
          className="w-full px-4 py-3.5 sm:p-5 flex justify-between items-center active:bg-gray-50 transition-colors"
        >
          <span className="text-[17px] font-bold text-gray-900 tracking-tight">
            최근 회의
          </span>
          <div className="flex items-center text-gray-400 gap-1">
            {/* Rolling Number API Usage: Count */}
            <RollingNumber
              value={meetings.length}
              isLoading={isLoading}
              minDigits={1}
              className="text-sm font-semibold"
              height="1.2em" // Adjust height for inline text
            />
            <span className="text-sm mr-1">개</span>
            <svg
              className="w-4 h-4"
              fill="none"
              stroke="currentColor"
              viewBox="0 0 24 24"
              strokeWidth={2}
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                d="M8.25 4.5l7.5 7.5-7.5 7.5"
              />
            </svg>
          </div>
        </button>

        {previewMeetings.length > 0 && (
          <div className="border-t border-gray-100">
            {previewMeetings.map((meeting) => (
              <div
                key={meeting.id}
                data-testid="main-recent-meeting-item"
                onClick={() => onMeetingClick(meeting.id)}
                className="flex items-center justify-between px-4 py-3 sm:p-4 sm:pl-5 cursor-pointer hover:bg-gray-50 border-b border-gray-50 last:border-0"
              >
                <div className="flex items-center gap-3 sm:gap-4">
                  <div className="w-9 h-9 sm:w-10 sm:h-10 rounded-2xl bg-gray-50 flex items-center justify-center text-[17px] grayscale opacity-70 border border-gray-100/50">
                    {meeting.templateName?.includes("아이디어") ? "💡" : "📄"}
                  </div>
                  <div className="flex flex-col">
                    <span className="block max-w-[10.75rem] min-[430px]:max-w-[12.5rem] truncate sm:max-w-none sm:overflow-visible sm:text-clip sm:whitespace-normal text-[15px] font-bold text-gray-900 tracking-tight">
                      {meeting.title}
                    </span>
                    <span className="text-[12px] text-gray-400 font-medium">
                      {(() => {
                        const parsed = new Date(meeting.date);
                        if (Number.isNaN(parsed.getTime())) {
                          return String(meeting.date);
                        }
                        return new Intl.DateTimeFormat("sv-SE", {
                          timeZone: "Asia/Seoul",
                        }).format(parsed);
                      })()}
                    </span>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

interface ShortcutsProps {
  onRecord: () => void;
  onTemplates: () => void;
}

export const Shortcuts: React.FC<ShortcutsProps> = ({
  onRecord,
  onTemplates,
}) => {
  return (
    <div
      className="mt-4 sm:mt-8 px-3 sm:px-4 opacity-0 animate-enter"
      style={{ animationDelay: "0.2s" }}
    >
      <div
        data-testid="main-shortcuts-mobile-actions"
        className="mx-auto flex w-full max-w-[13.5rem] min-[430px]:max-w-[15rem] md:max-w-[280px] flex-col items-center gap-4 sm:gap-4"
      >
        <Button
          className="w-full py-3 sm:py-4 text-[17px] font-bold shadow-lg shadow-brand-500/20 bg-brand-500 hover:bg-brand-600 rounded-full"
          onClick={onRecord}
        >
          새 회의 시작하기
        </Button>

        <Button
          variant="secondary"
          className="w-full py-3 sm:py-4 text-[17px] font-semibold text-gray-900 bg-white rounded-full border border-gray-200/80 shadow-sm"
          onClick={onTemplates}
        >
          회의양식 만들기
        </Button>
      </div>
    </div>
  );
};
