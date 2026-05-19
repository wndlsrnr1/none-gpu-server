import React from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { AppBottomActionBar, AppPageContent, AppPageHeader, AppPageShell } from "../../components/Components";
import { useDashboard } from "../../hooks/useDashboard";
import { useDocumentZoom } from "../../hooks/useDocumentZoom";
import { meetingService } from "../../services/meetingService";
import { Meeting } from "../../types";
import { MeetingPaper } from "./components/MeetingPaper";

interface PreviewLocationState {
  minutesId?: string;
}

const PREVIEW_MINUTES_ID_STORAGE_KEY = 'meeting.preview.minutesId';

const cx = (...classes: Array<string | false | null | undefined>): string =>
  classes.filter(Boolean).join(" ");

const resolveMinutesId = (state: PreviewLocationState | null): string | undefined => {
  if (typeof state?.minutesId === "string" && state.minutesId.trim().length > 0) {
    return state.minutesId;
  }
  return window.sessionStorage.getItem(PREVIEW_MINUTES_ID_STORAGE_KEY) ?? undefined;
};

const resolveTemplateBadge = (isDefault?: boolean): string => {
  return isDefault ? "Default" : "Custom";
};

export const PreviewPage: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const locationState = location.state as PreviewLocationState | null;
  const minutesId = resolveMinutesId(locationState);
  const { templates: apiTemplates } = useDashboard();
  const { zoomLevel, fitToWidth } = useDocumentZoom();
  const paperViewportRef = React.useRef<HTMLDivElement | null>(null);

  React.useEffect(() => {
    if (!minutesId) {
      navigate("/records", { replace: true });
    }
  }, [minutesId, navigate]);

  const {
    data: meeting,
    isLoading,
    error,
  } = useQuery<Meeting>({
    queryKey: ["meeting", minutesId],
    queryFn: () => meetingService.getMeeting(minutesId || ""),
    enabled: !!minutesId,
  });

  const template = React.useMemo(() => {
    if (!meeting) {
      return undefined;
    }

    return apiTemplates?.find((item) => String(item.id) === String(meeting.templateId));
  }, [apiTemplates, meeting]);

  React.useLayoutEffect(() => {
    if (typeof window === "undefined") {
      return;
    }

    const viewportNode = paperViewportRef.current;
    if (!viewportNode || !meeting) {
      return;
    }

    let frameId = 0;

    const scheduleFit = (): void => {
      cancelAnimationFrame(frameId);
      frameId = requestAnimationFrame(() => {
        fitToWidth(viewportNode.clientWidth);
      });
    };

    const resizeObserver = new ResizeObserver(scheduleFit);
    resizeObserver.observe(viewportNode);
    window.addEventListener("resize", scheduleFit);
    scheduleFit();

    return () => {
      cancelAnimationFrame(frameId);
      resizeObserver.disconnect();
      window.removeEventListener("resize", scheduleFit);
    };
  }, [fitToWidth, meeting]);

  const handleEdit = (): void => {
    if (!minutesId) {
      return;
    }

    navigate(`/meetings/edit/${minutesId}`);
  };

  const handleConfirm = (): void => {
    navigate("/records", { replace: true });
  };

  if (!minutesId) {
    return null;
  }

  if (isLoading) {
    return (
      <AppPageShell background="bg-white" className="flex h-screen min-h-screen flex-col overflow-hidden">
        <AppPageHeader title="AI Summary" />
        <main className="flex flex-1 items-center justify-center bg-[#F8FAFC]">
          <div className="h-[2.5rem] w-[2.5rem] animate-spin rounded-full border-4 border-[#BDD7FF] border-t-[#2B7FFF]" />
        </main>
      </AppPageShell>
    );
  }

  if (error || !meeting) {
    return (
      <AppPageShell background="bg-white" className="flex h-screen min-h-screen flex-col overflow-hidden">
        <AppPageHeader title="AI Summary" />
        <main className="flex flex-1 items-center justify-center bg-[#F8FAFC] px-[var(--app-page-padding)] text-center">
          <section className="flex w-full max-w-[20.5rem] flex-col items-center gap-[0.75rem] rounded-[0.75rem] border border-[#EEF2F6] bg-white p-[1.25rem]">
            <h2 className="text-[1.0625rem] font-semibold leading-[1.375rem] tracking-[-0.02em] text-[#121926]">
              회의록을 찾을 수 없습니다.
            </h2>
            <p className="text-[0.9375rem] font-medium leading-[1.40625rem] tracking-[-0.02em] text-[#697586]">
              삭제되었거나 존재하지 않는 문서입니다.
            </p>
            <button
              type="button"
              onClick={handleConfirm}
              className="mt-[0.25rem] flex h-[3.4375rem] w-full items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-white shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
            >
              확인
            </button>
          </section>
        </main>
      </AppPageShell>
    );
  }

  const templateName = meeting.templateName || template?.name || "양식 이름";
  const templateBadge = resolveTemplateBadge(template?.isDefault);

  return (
    <AppPageShell background="bg-white" className="flex h-screen min-h-screen flex-col overflow-hidden font-sans text-[#121926]">
      <AppPageHeader title="AI Summary" />

      <section className="shrink-0 border-b border-[#E3E8EF] bg-white">
        <AppPageContent
          data-testid="generated-detail-summary-inner"
          className="flex flex-col gap-[1rem] py-[1.25rem]"
        >
          <img
            src="/assets/generated-detail/ai-edit.svg"
            alt=""
            aria-hidden="true"
            className="h-[1.25rem] w-[1.25rem] shrink-0"
          />

          <div className="flex w-full flex-col gap-[0.5rem]">
            <h2 className="text-[1.375rem] font-semibold leading-[1.75rem] tracking-[-0.02em] text-[#121926]">
              회의록이 생성되었습니다.
            </h2>
            <p className="text-[0.9375rem] font-medium leading-[1.40625rem] tracking-[-0.02em] text-[#697586]">
              AI가 선택된 회의록 양식에 맞춰 내용을 정리했습니다. 내용을 확인하고 필요에 따라 수정 할 수 있습니다.
            </p>
          </div>

          <div className="flex h-[4.375rem] w-full items-center gap-[0.5rem] rounded-[0.75rem] border border-[#EEF2F6] bg-[#F8FAFC] px-[1rem] py-[0.8125rem]">
            <div className="flex min-w-0 flex-1 flex-col gap-[0.5rem]">
              <span className="text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em] text-[#9AA4B2]">
                사용된 회의록 양식
              </span>
              <div className="flex min-w-0 items-center gap-[0.5rem]">
                <span className="min-w-0 truncate text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#121926]">
                  {templateName}
                </span>
                <span
                  className={cx(
                    "inline-flex h-[1.3125rem] shrink-0 items-center justify-center rounded-[0.25rem] px-[0.3125rem] py-[0.1875rem] text-[0.75rem] font-medium leading-[0.9375rem] tracking-[-0.02em]",
                    templateBadge === "Default" ? "bg-[#2B7FFF] text-white" : "bg-[#EAF2FF] text-[#2B7FFF]",
                  )}
                >
                  {templateBadge}
                </span>
              </div>
            </div>

            <button
              type="button"
              aria-label="회의록 수정"
              onClick={handleEdit}
              className="flex h-[2.125rem] w-[4.5rem] shrink-0 items-center justify-center gap-[0.25rem] rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#121926] shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition active:scale-[0.98]"
            >
              <img
                src="/assets/generated-detail/pencil-line.svg"
                alt=""
                aria-hidden="true"
                className="h-[1rem] w-[1rem]"
              />
              <span>수정</span>
            </button>
          </div>
        </AppPageContent>
      </section>

      <main className="relative flex-1 overflow-auto bg-[#F8FAFC] px-[var(--app-page-padding)] py-[1.5rem] shadow-[0px_1.25rem_1.5rem_-0.25rem_rgba(16,24,40,0.08),0px_0.5rem_0.5rem_-0.25rem_rgba(16,24,40,0.03)]">
        <AppPageContent
          data-testid="generated-detail-content"
          className="min-h-full px-0"
        >
          <div
            ref={paperViewportRef}
            data-testid="generated-detail-paper-viewport"
            className="flex min-h-full w-full justify-center"
          >
            <div className="w-full animate-slide-up">
              <MeetingPaper
                meeting={meeting}
                template={template}
                pageMode="a4-paged"
                zoomLevel={zoomLevel}
                readOnly={true}
              />
            </div>
          </div>
        </AppPageContent>
      </main>

      <AppBottomActionBar>
        <button
          type="button"
          onClick={handleConfirm}
          className="flex h-[3.4375rem] w-full items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] py-[1rem] text-center text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-white shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition active:scale-[0.99]"
        >
          확인
        </button>
      </AppBottomActionBar>
    </AppPageShell>
  );
};
