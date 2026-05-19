import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { AppPageContent, AppPageHeader, AppPageShell } from "../../../components/Components";
import { meetingsMutations } from "../../../api/modules/meetings";
import { DraftMeeting, RecoverySessionItem } from "../../../types";

interface RecoveryPageProps {
  onSetDraftMeeting: (draft: DraftMeeting | null) => void;
}

export const RecoveryPage: React.FC<RecoveryPageProps> = ({
  onSetDraftMeeting,
}) => {
  const navigate = useNavigate();
  const [sessions, setSessions] = useState<RecoverySessionItem[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [workingSessionId, setWorkingSessionId] = useState<number | null>(null);

  useEffect(() => {
    const load = async () => {
      try {
        const items = await meetingsMutations.getRecoverySessions();
        setSessions(items);
      } catch (error) {
        console.error(error);
        alert("복구 목록을 불러오지 못했습니다.");
      } finally {
        setIsLoading(false);
      }
    };

    void load();
  }, []);

  const handleResume = async (sessionId: number) => {
    setWorkingSessionId(sessionId);
    try {
      await meetingsMutations.prepareRecoverySession(sessionId);
      navigate("/recording", { state: { sessionId, recoveryMode: true } });
    } catch (error) {
      console.error(error);
      alert("이어 녹음을 준비하지 못했습니다.");
    } finally {
      setWorkingSessionId(null);
    }
  };

  const handleConvert = (sessionId: number) => {
    onSetDraftMeeting({
      startTime: Date.now(),
      sessionId: String(sessionId),
      recoveryMode: true,
      recoverySessionId: sessionId,
      isRecording: false,
    });
    navigate("/meeting/template-selection");
  };

  return (
    <AppPageShell background="bg-[#F8FAFC]" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader title="회의 에러 복구" />

      <AppPageContent as="main" className="flex flex-1 flex-col gap-[1.25rem] py-[1.5rem]">
        <section className="flex flex-col gap-[0.5rem]">
          <h2 className="text-[1.375rem] font-semibold leading-[1.75rem] tracking-[-0.02em] text-[#121926]">
            회의 에러 복구
          </h2>
          <p className="whitespace-pre-line text-[0.9375rem] font-medium leading-[1.5] tracking-[-0.02em] text-[#697586]">
            이전에 녹음된 파일이 남아 있습니다.{"\n"}
            이어서 녹음하거나 복구할 수 있습니다.
          </p>
        </section>

        {isLoading ? (
          <div className="flex flex-1 items-center justify-center px-[0.5rem] text-center text-[0.875rem] font-normal leading-[1.125rem] tracking-[-0.02em] text-[#9AA4B2]">
            불러오는 중...
          </div>
        ) : sessions.length === 0 ? (
          <div className="flex flex-1 items-center justify-center px-[0.5rem] text-center text-[0.875rem] font-normal leading-[1.125rem] tracking-[-0.02em] text-[#9AA4B2]">
            내역이 없습니다
          </div>
        ) : (
          <div className="flex flex-col gap-[0.625rem]">
            {sessions.map((item) => {
              const isBusy = workingSessionId === item.sessionId;
              const recordedAtLabel = item.recordingStartedAt
                ? `${item.recordingStartedAt.replace("T", " ").slice(0, 16)} 녹음됨`
                : `세션#${item.sessionId} 녹음됨`;

              return (
                <section
                  key={item.sessionId}
                  className="flex min-h-[8.25rem] w-full flex-col gap-[1rem] rounded-[0.75rem] bg-white p-[1rem] shadow-[0px_1px_2px_rgba(16,24,40,0.05)]"
                >
                  <div className="flex min-h-[3.125rem] flex-col justify-center gap-[0.625rem]">
                    <div className="flex h-[1.25rem] items-center justify-between gap-[0.5rem]">
                      <span
                        className={`inline-flex h-[1.25rem] shrink-0 items-center justify-center rounded-[0.25rem] px-[0.3125rem] py-[0.1875rem] text-[0.6875rem] font-medium leading-[0.875rem] tracking-[-0.02em] ${
                          item.recoveryState === "IN_PROGRESS"
                            ? "bg-[#FEF0C7] text-[#DC6803]"
                            : "bg-[#DCFAE6] text-[#17B26A]"
                        }`}
                      >
                        {item.recoveryState === "IN_PROGRESS" ? "진행 중" : "복구 가능"}
                      </span>
                      <span className="shrink-0 text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#9AA4B2]">
                        세션#{item.sessionId}
                      </span>
                    </div>
                    <p className="text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
                      {recordedAtLabel}
                    </p>
                  </div>

                  <div className="flex h-[2.125rem] items-center gap-[0.5rem]">
                    <button
                      type="button"
                      disabled={!item.canResume || isBusy}
                      onClick={() => void handleResume(item.sessionId)}
                      className="flex h-[2.125rem] min-w-0 flex-1 items-center justify-center rounded-[0.5rem] bg-[#EAF2FF] px-[0.75rem] py-[0.5rem] text-center text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#2B7FFF] transition active:scale-[0.98] disabled:cursor-not-allowed disabled:bg-[#EEF2F6] disabled:text-[#CDD5DF]"
                    >
                      {isBusy ? "준비 중..." : "이어 녹음"}
                    </button>
                    <button
                      type="button"
                      disabled={!item.canConvert || isBusy}
                      onClick={() => handleConvert(item.sessionId)}
                      className="flex h-[2.125rem] min-w-0 flex-1 items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[0.75rem] py-[0.5rem] text-center text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.98] disabled:cursor-not-allowed disabled:bg-[#EEF2F6] disabled:text-[#CDD5DF]"
                    >
                      변환 복구
                    </button>
                  </div>
                </section>
              );
            })}
          </div>
        )}
      </AppPageContent>
    </AppPageShell>
  );
};
