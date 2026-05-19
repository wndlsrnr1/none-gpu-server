import React from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useTemplates } from '../../hooks/useTemplates';
import { TemplatePreview } from './components/TemplatePreview';
import { AppPageContent, AppPageHeader } from '../../components/Components';
import { ZoomControls } from '../../components/ui/ZoomControls';
import { useDocumentZoom, MIN_ZOOM, MAX_ZOOM } from '../../hooks/useDocumentZoom';

const DEFAULT_ZOOM_CONTROLS_BOTTOM_PX = 32;
const MOBILE_ZOOM_CONTROLS_GAP_PX = 24;

export const TemplatePreviewPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { useTemplate } = useTemplates();
  const { zoomLevel, handleZoomIn, handleZoomOut, fitToWidth } = useDocumentZoom();
  const documentWrapperRef = React.useRef<HTMLDivElement | null>(null);
  const paperViewportRef = React.useRef<HTMLDivElement | null>(null);
  const zoomControlsRef = React.useRef<HTMLDivElement | null>(null);
  const hasManualZoomRef = React.useRef(false);
  const lastFitWidthRef = React.useRef<number | null>(null);
  const [zoomControlsBottomPx, setZoomControlsBottomPx] =
    React.useState<number>(DEFAULT_ZOOM_CONTROLS_BOTTOM_PX);

  const { data: template, isLoading, isError } = useTemplate(id || '');

  React.useLayoutEffect(() => {
    if (typeof window === 'undefined') {
      return;
    }

    const wrapperNode = documentWrapperRef.current;
    const zoomNode = zoomControlsRef.current;
    const mainNode = document.querySelector<HTMLElement>('main.overflow-auto');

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
    mainNode.addEventListener('scroll', scheduleUpdate, { passive: true });
    window.addEventListener('resize', scheduleUpdate);
    scheduleUpdate();

    return () => {
      cancelAnimationFrame(frameId);
      boundaryResizeObserver?.disconnect();
      wrapperObserver.disconnect();
      zoomObserver.disconnect();
      mainNode.removeEventListener('scroll', scheduleUpdate);
      window.removeEventListener('resize', scheduleUpdate);
    };
  }, [template?.id, zoomLevel]);

  React.useLayoutEffect(() => {
    if (typeof window === 'undefined') {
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
    window.addEventListener('resize', scheduleFit);
    scheduleFit();

    return () => {
      cancelAnimationFrame(frameId);
      resizeObserver.disconnect();
      window.removeEventListener('resize', scheduleFit);
    };
  }, [fitToWidth, template?.id]);

  const handleBack = (): void => {
    navigate('/templates');
  };

  const handleEdit = (): void => {
    navigate(`/templates/${id}/edit`);
  };

  const handleTemplateZoomIn = (): void => {
    hasManualZoomRef.current = true;
    handleZoomIn();
  };

  const handleTemplateZoomOut = (): void => {
    hasManualZoomRef.current = true;
    handleZoomOut();
  };

  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-white">
        <div className="h-10 w-10 animate-spin rounded-full border-4 border-[#EAF2FF] border-t-[#2B7FFF]" />
      </div>
    );
  }

  if (isError || !template) {
    return (
      <div className="flex h-screen min-h-screen w-full flex-col overflow-hidden bg-white">
        <AppPageHeader
          title="양식 상세 보기"
        />

        <main className="flex flex-1 items-center justify-center bg-[#F8FAFC] px-[var(--app-page-padding)]">
          <AppPageContent className="flex flex-col items-center gap-[1rem] text-center">
            <div className="flex h-[4rem] w-[4rem] items-center justify-center rounded-full bg-[#EEF2F6] text-[1.5rem] font-semibold text-[#9AA4B2]">
              !
            </div>
            <div className="flex flex-col gap-[0.5rem]">
              <h2 className="text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-[#121926]">
                양식 정보를 불러오는데 실패했습니다.
              </h2>
              <p className="text-[0.875rem] font-medium leading-[1.3125rem] tracking-[-0.02em] text-[#697586]">
                삭제되었거나 존재하지 않는 양식입니다.
              </p>
            </div>
            <button
              type="button"
              onClick={handleBack}
              className="mt-[0.5rem] h-[2.75rem] rounded-[0.5rem] bg-[#2B7FFF] px-[1.25rem] text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.98]"
            >
              목록으로 돌아가기
            </button>
          </AppPageContent>
        </main>
      </div>
    );
  }

  const categoryLabel = template.categoryName || '미분류';
  const typeLabel = template.isDefault ? '기본 양식' : '커스텀 양식';

  return (
    <div className="flex h-screen min-h-screen w-full flex-col overflow-hidden bg-white">
      <AppPageHeader
        title="양식 상세 보기"
      />

      <section className="h-[8.4375rem] w-full shrink-0 border-b border-[#E3E8EF] bg-white">
        <AppPageContent
          data-testid="template-detail-summary-inner"
          className="flex h-full flex-col gap-[1rem] py-[1.25rem]"
        >
          <div className="flex h-[2.8125rem] w-full flex-col justify-center gap-[0.5rem]">
            <h2 className="h-[1.25rem] w-full truncate text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
              {template.name}
            </h2>

            <div className="flex h-[1.0625rem] w-full items-center gap-[0.5rem] text-[0.8125rem] font-normal leading-[1.0625rem] tracking-[-0.02em] text-[#9AA4B2]">
              <span className="min-w-0 truncate">{categoryLabel}</span>
              <span className="shrink-0 text-[#CDD5DF]">|</span>
              <span className="shrink-0">{typeLabel}</span>
            </div>
          </div>

          <div className="flex h-[2.125rem] w-full items-center gap-[0.5rem]">
            <button
              type="button"
              aria-label="양식 수정"
              onClick={handleEdit}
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
          </div>
        </AppPageContent>
      </section>

      <main className="relative flex-1 overflow-auto scroll-smooth bg-[#F8FAFC] px-[var(--app-page-padding)] py-[1.5rem] shadow-[0px_1.25rem_1.5rem_-0.25rem_rgba(16,24,40,0.08),0px_0.5rem_0.5rem_-0.25rem_rgba(16,24,40,0.03)]">
        <AppPageContent
          data-testid="template-detail-content"
          className="min-h-full px-0"
        >
          <div
            ref={paperViewportRef}
            data-testid="template-detail-paper-viewport"
            className="flex min-h-full w-full justify-center"
          >
            <div
              ref={documentWrapperRef}
              className="w-full animate-slide-up pb-[4rem]"
            >
              <TemplatePreview
                template={template}
                zoomLevel={zoomLevel}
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
          onZoomIn={handleTemplateZoomIn}
          onZoomOut={handleTemplateZoomOut}
          onReset={() => {}}
          min={MIN_ZOOM}
          max={MAX_ZOOM}
          className="!relative !bottom-auto !right-auto"
        />
      </div>
    </div>
  );
};
