import React from "react";
import { useNavigate, useParams } from "react-router-dom";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { meetingService } from "../../../services/meetingService";
import { Meeting } from "../../../types";
import { useDashboard } from "../../../hooks/useDashboard";
import { MeetingPaper } from "../components/MeetingPaper";
import { ZoomControls } from "../../../components/ui/ZoomControls";
import {
  AppPageContent,
  AppPageHeader,
  DownloadModal,
  MinutesDeleteModal,
  MinutesEmailModal,
  MinutesEmailSuccessModal,
} from "../../../components/Components";
import { useMinutesDocumentActions } from "../../../hooks/useMinutesDocumentActions";
import {
  useDocumentZoom,
  MIN_ZOOM,
  MAX_ZOOM,
} from "../../../hooks/useDocumentZoom";

const formatDetailDate = (value?: string): string => {
  if (!value) {
    return "";
  }

  const parsedDate = new Date(value);
  if (Number.isNaN(parsedDate.getTime())) {
    return "";
  }

  return parsedDate.toISOString().split("T")[0];
};

const DEFAULT_ZOOM_CONTROLS_BOTTOM_PX = 32;
const MOBILE_ZOOM_CONTROLS_GAP_PX = 24;

export const MeetingDetailPage: React.FC = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { zoomLevel, handleZoomIn, handleZoomOut, fitToWidth } =
    useDocumentZoom();
  const { templates: apiTemplates } = useDashboard();
  const documentWrapperRef = React.useRef<HTMLDivElement | null>(null);
  const paperViewportRef = React.useRef<HTMLDivElement | null>(null);
  const zoomControlsRef = React.useRef<HTMLDivElement | null>(null);
  const hasManualZoomRef = React.useRef(false);
  const lastFitWidthRef = React.useRef<number | null>(null);
  const [zoomControlsBottomPx, setZoomControlsBottomPx] =
    React.useState<number>(DEFAULT_ZOOM_CONTROLS_BOTTOM_PX);
  const [isOptionsOpen, setIsOptionsOpen] = React.useState(false);

  // Fetch Meeting Detail by ID
  const {
    data: meeting,
    isLoading,
    error,
  } = useQuery({
    queryKey: ["meeting", id],
    queryFn: () => meetingService.getMeeting(id || ""),
    enabled: !!id,
  });

  // Find Template Info
  const template = React.useMemo(() => {
    if (!meeting) return undefined;
    return apiTemplates?.find((t) => String(t.id) === String(meeting.templateId));
  }, [meeting, apiTemplates]);

  const resolveMeetingById = async (
    targetId: string,
  ): Promise<Meeting | null> => {
    if (meeting && String(meeting.id) === String(targetId)) {
      return meeting;
    }

    try {
      return await meetingService.getMeeting(targetId);
    } catch (fetchError) {
      console.error("Failed to fetch meeting details for action:", fetchError);
      return null;
    }
  };

  const deleteMeetingById = async (targetId: string): Promise<void> => {
    await meetingService.deleteMeeting(targetId);
  };

  React.useLayoutEffect(() => {
    if (typeof window === "undefined") {
      return;
    }

    const wrapperNode = documentWrapperRef.current;
    const zoomNode = zoomControlsRef.current;
    const mainNode = document.querySelector<HTMLElement>("main.overflow-auto");

    if (!wrapperNode || !zoomNode || !mainNode) {
      return;
    }

    let frameId = 0;
    let boundaryResizeObserver: ResizeObserver | null = null;

    const updateDockPosition = (): void => {
      const boundaryNode = wrapperNode.querySelector<HTMLElement>(
        '[data-testid="meeting-paper-scale-boundary"]',
      );

      if (!boundaryNode || window.innerWidth >= 768) {
        setZoomControlsBottomPx((prev) => {
          if (prev === DEFAULT_ZOOM_CONTROLS_BOTTOM_PX) {
            return prev;
          }
          return DEFAULT_ZOOM_CONTROLS_BOTTOM_PX;
        });
        return;
      }

      const boundaryRect = boundaryNode.getBoundingClientRect();
      const zoomRect = zoomNode.getBoundingClientRect();
      const nextBottomPx = Math.max(
        DEFAULT_ZOOM_CONTROLS_BOTTOM_PX,
        window.innerHeight -
          boundaryRect.bottom -
          MOBILE_ZOOM_CONTROLS_GAP_PX -
          zoomRect.height,
      );

      setZoomControlsBottomPx((prev) => {
        if (Math.abs(prev - nextBottomPx) < 1) {
          return prev;
        }
        return nextBottomPx;
      });

      if (!boundaryResizeObserver) {
        boundaryResizeObserver = new ResizeObserver(() => {
          cancelAnimationFrame(frameId);
          frameId = requestAnimationFrame(updateDockPosition);
        });
        boundaryResizeObserver.observe(boundaryNode);
      }
    };

    const scheduleUpdate = (): void => {
      cancelAnimationFrame(frameId);
      frameId = requestAnimationFrame(updateDockPosition);
    };

    const wrapperObserver = new MutationObserver(() => {
      scheduleUpdate();
    });

    const zoomObserver = new ResizeObserver(() => {
      scheduleUpdate();
    });

    wrapperObserver.observe(wrapperNode, {
      childList: true,
      subtree: true,
      attributes: true,
    });
    zoomObserver.observe(zoomNode);
    mainNode.addEventListener("scroll", scheduleUpdate, { passive: true });
    window.addEventListener("resize", scheduleUpdate);
    updateDockPosition();

    return () => {
      cancelAnimationFrame(frameId);
      boundaryResizeObserver?.disconnect();
      wrapperObserver.disconnect();
      zoomObserver.disconnect();
      mainNode.removeEventListener("scroll", scheduleUpdate);
      window.removeEventListener("resize", scheduleUpdate);
    };
  }, [meeting?.id, zoomLevel]);

  React.useLayoutEffect(() => {
    if (typeof window === "undefined") {
      return;
    }

    const viewportNode = paperViewportRef.current;
    if (!viewportNode) {
      return;
    }

    let frameId = 0;

    const scheduleFit = (): void => {
      cancelAnimationFrame(frameId);
      frameId = requestAnimationFrame(() => {
        const nextWidth = viewportNode.clientWidth;
        const lastFitWidth = lastFitWidthRef.current;
        const isSameViewportWidth =
          lastFitWidth !== null && Math.abs(nextWidth - lastFitWidth) < 1;

        if (hasManualZoomRef.current && isSameViewportWidth) {
          return;
        }

        lastFitWidthRef.current = nextWidth;
        hasManualZoomRef.current = false;
        fitToWidth(nextWidth);
      });
    };

    const resizeObserver = new ResizeObserver(() => {
      scheduleFit();
    });

    resizeObserver.observe(viewportNode);
    window.addEventListener("resize", scheduleFit);
    scheduleFit();

    return () => {
      cancelAnimationFrame(frameId);
      resizeObserver.disconnect();
      window.removeEventListener("resize", scheduleFit);
    };
  }, [fitToWidth, meeting?.id]);

  const minutesActions = useMinutesDocumentActions({
    resolveMeetingById,
    deleteMeetingById,
    onDeleteSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["meetings"] });
      await queryClient.invalidateQueries({ queryKey: ["meeting", id] });
      navigate("/records");
    },
  });

  const meetingDate = formatDetailDate(
    meeting?.meetingAt ?? meeting?.date ?? meeting?.createdAt,
  );
  const authorName = meeting?.author || "이름";

  const handleDeleteClick = (): void => {
    if (!meeting) {
      return;
    }

    setIsOptionsOpen(false);
    void minutesActions.openDelete(meeting.id);
  };

  const handleDetailZoomIn = (): void => {
    hasManualZoomRef.current = true;
    handleZoomIn();
  };

  const handleDetailZoomOut = (): void => {
    hasManualZoomRef.current = true;
    handleZoomOut();
  };

  if (isLoading) {
    return (
      <div className="min-h-screen bg-[#F2F2F7] flex items-center justify-center">
        <div className="w-10 h-10 border-4 border-brand-200 border-t-brand-500 rounded-full animate-spin"></div>
      </div>
    );
  }

  if (error || !meeting) {
    return (
      <div className="min-h-screen bg-[#F2F2F7] flex flex-col items-center justify-center p-6 text-center">
        <div className="w-16 h-16 bg-gray-200 rounded-full flex items-center justify-center text-3xl mb-4 grayscale opacity-50">
          📄
        </div>
        <h2 className="text-xl font-bold text-gray-900 mb-2">
          회의록을 찾을 수 없습니다.
        </h2>
        <p className="text-gray-500 mb-6">
          삭제되었거나 존재하지 않는 문서입니다.
        </p>
        <button
          onClick={() => navigate("/records")}
          className="text-brand-500 font-bold hover:underline bg-brand-50 px-6 py-3 rounded-full transition-colors"
        >
          목록으로 돌아가기
        </button>
      </div>
    );
  }

  return (
    <>
      <DownloadModal
        isOpen={!!minutesActions.downloadTarget}
        meetingTitle={minutesActions.downloadTarget?.title || ""}
        onClose={minutesActions.closeDownload}
        onDownload={minutesActions.executeDownload}
      />

      <MinutesEmailModal
        isOpen={!!minutesActions.emailTarget}
        meetingTitle={minutesActions.emailTarget?.title || ""}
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
        meetingTitle={minutesActions.deleteTarget?.title || ""}
        isDeleting={minutesActions.isDeleting}
        onClose={minutesActions.closeDelete}
        onConfirm={minutesActions.executeDelete}
      />

      <div className="flex h-screen min-h-screen w-full flex-col overflow-hidden bg-white">
        <AppPageHeader
          title="회의록"
          rightActions={(
            <>
            <button
              type="button"
              aria-label="회의록 더보기"
              aria-expanded={isOptionsOpen}
              onClick={() => setIsOptionsOpen((current) => !current)}
              className="ml-auto flex h-[1.75rem] w-[1.75rem] items-center justify-center transition active:scale-95"
            >
              <img
                src="/assets/detail/dots-vertical.svg"
                alt=""
                aria-hidden="true"
                className="h-[1.75rem] w-[1.75rem]"
              />
            </button>

          {isOptionsOpen && (
            <div className="absolute right-[1.375rem] top-[3rem] z-30 flex h-[2.375rem] w-[6.25rem] flex-col items-start gap-[0.625rem] rounded-[0.5rem] border border-[#EEF2F6] bg-white p-[0.125rem] shadow-[0px_0.25rem_0.5rem_-0.125rem_rgba(16,24,40,0.1),0px_0.125rem_0.25rem_-0.125rem_rgba(16,24,40,0.06)]">
              <button
                type="button"
                onClick={handleDeleteClick}
                className="flex h-[2.125rem] w-[6rem] items-center justify-center gap-[0.25rem] rounded-[0.5rem] px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#F04438] transition hover:bg-[#FEF3F2] active:scale-[0.98]"
              >
                <img
                  src="/assets/detail/trash-01.svg"
                  alt=""
                  aria-hidden="true"
                  className="h-[1rem] w-[1rem]"
                />
                <span>삭제하기</span>
              </button>
            </div>
          )}
            </>
          )}
        />

        <section className="h-[8.4375rem] w-full shrink-0 border-b border-[#E3E8EF] bg-white">
          <AppPageContent
            data-testid="meeting-detail-summary-inner"
            className="flex h-full flex-col gap-[1rem] py-[1.25rem]"
          >
            <div className="flex h-[2.8125rem] w-full flex-col justify-center gap-[0.5rem]">
            <h2 className="h-[1.25rem] w-full truncate text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
              {meeting.title}
            </h2>

            <div className="flex h-[1.0625rem] w-full items-center gap-[0.5rem] text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#9AA4B2]">
              <div className="flex shrink-0 items-center gap-[0.25rem]">
                <img
                  src="/assets/detail/calendar-dots.svg"
                  alt=""
                  aria-hidden="true"
                  className="h-[1rem] w-[1rem]"
                />
                <span>{meetingDate}</span>
              </div>
              <span className="shrink-0 text-[#CDD5DF]">|</span>
              <div className="flex min-w-0 items-center gap-[0.25rem]">
                <img
                  src="/assets/detail/user.svg"
                  alt=""
                  aria-hidden="true"
                  className="h-[1rem] w-[1rem]"
                />
                <span className="min-w-0 truncate">{authorName}</span>
              </div>
            </div>
          </div>

            <div className="flex h-[2.125rem] w-full items-center gap-[0.5rem]">
            <button
              type="button"
              aria-label="회의록 수정"
              onClick={() => navigate(`/meetings/edit/${id}`)}
              className="flex h-[2.125rem] min-w-0 flex-1 items-center justify-center gap-[0.25rem] rounded-[0.5rem] bg-[#2B7FFF] px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.98]"
            >
              <img
                src="/assets/detail/pencil-line.svg"
                alt=""
                aria-hidden="true"
                className="h-[1rem] w-[1rem]"
              />
              <span>수정</span>
            </button>

            <button
              type="button"
              aria-label="회의록 저장"
              onClick={() => {
                setIsOptionsOpen(false);
                void minutesActions.openDownload(meeting.id);
              }}
              className="flex h-[2.125rem] min-w-0 flex-1 items-center justify-center gap-[0.25rem] rounded-[0.5rem] border border-[#9DC4FF] bg-white px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#2B7FFF] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.98]"
            >
              <img
                src="/assets/detail/download-01.svg"
                alt=""
                aria-hidden="true"
                className="h-[1rem] w-[1rem]"
              />
              <span>다운로드</span>
            </button>

            <button
              type="button"
              aria-label="회의록 이메일 보내기"
              onClick={() => {
                setIsOptionsOpen(false);
                void minutesActions.openEmail(meeting.id);
              }}
              className="flex h-[2.125rem] min-w-0 flex-1 items-center justify-center gap-[0.25rem] rounded-[0.5rem] border border-[#9DC4FF] bg-white px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#2B7FFF] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.98]"
            >
              <img
                src="/assets/detail/mail-02.svg"
                alt=""
                aria-hidden="true"
                className="h-[1rem] w-[1rem]"
              />
              <span>이메일</span>
            </button>
            </div>
          </AppPageContent>
        </section>

        <main className="overflow-auto flex-1 bg-[#F8FAFC] px-[var(--app-page-padding)] py-[1.5rem] shadow-[0px_1.25rem_1.5rem_-0.25rem_rgba(16,24,40,0.08),0px_0.5rem_0.5rem_-0.25rem_rgba(16,24,40,0.03)] scroll-smooth relative">
          <AppPageContent
            data-testid="meeting-detail-content"
            className="min-h-full px-0"
          >
            <div
              ref={paperViewportRef}
              data-testid="detail-paper-viewport"
              className="flex min-h-full w-full justify-center"
            >
              <div
                ref={documentWrapperRef}
                className="w-full animate-slide-up pb-[4rem]"
              >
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

        <div
          ref={zoomControlsRef}
          className="fixed left-1/2 z-50 -translate-x-1/2"
          style={{ bottom: `${zoomControlsBottomPx}px` }}
        >
          <ZoomControls
            zoomLevel={zoomLevel}
            onZoomIn={handleDetailZoomIn}
            onZoomOut={handleDetailZoomOut}
            onReset={() => {}}
            min={MIN_ZOOM}
            max={MAX_ZOOM}
            className="!relative !bottom-auto !right-auto"
          />
        </div>
      </div>
    </>
  );
};
