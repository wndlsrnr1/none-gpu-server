import React, { useState, useEffect, useRef } from 'react';
/* Fix: Import routing hooks from react-router */
import { useParams, useNavigate } from 'react-router';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import $axios from '../../api/controller';
import { Meeting, LogoPosition } from '../../types';
import { AppPageContent, AppPageHeader } from '../../components/Components';
import { MeetingEditor } from '../meeting/components/MeetingEditor';
import { useDashboard } from '../../hooks/useDashboard';
import { useDocumentZoom, MIN_ZOOM, MAX_ZOOM } from '@/hooks/useDocumentZoom';
import { ZoomControls } from '../../components/ui/ZoomControls';
import { getMediaUrl } from '@/utils/mediaUrl';
import {
  LogoAnalysis,
  analyzeLogoFile,
  resizeLogoFileToSpec,
} from '@/utils/logoSpec';

const MAX_LOGO_SIZE = 10 * 1024 * 1024; // 10MB
const DEFAULT_ZOOM_CONTROLS_BOTTOM_PX = 32;
const MOBILE_ZOOM_CONTROLS_GAP_PX = 24;

export const MeetingEditPage: React.FC = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { templates = [] } = useDashboard();
  
  const { zoomLevel, handleZoomIn, handleZoomOut, fitToWidth } = useDocumentZoom();
  
  const [editState, setEditState] = useState<Meeting | null>(null);
  const [logoFile, setLogoFile] = useState<File | null>(null);
  const [logoPreview, setLogoPreview] = useState<string>('');
  const [logoPosition, setLogoPosition] = useState<LogoPosition>('top-left');
  const [logoAnalysis, setLogoAnalysis] = useState<LogoAnalysis | null>(null);
  const documentWrapperRef = useRef<HTMLDivElement | null>(null);
  const paperViewportRef = useRef<HTMLDivElement | null>(null);
  const zoomControlsRef = useRef<HTMLDivElement | null>(null);
  const hasManualZoomRef = useRef(false);
  const lastFitWidthRef = useRef<number | null>(null);
  const [zoomControlsBottomPx, setZoomControlsBottomPx] = useState<number>(
    DEFAULT_ZOOM_CONTROLS_BOTTOM_PX,
  );

  const { data: originalMeeting, isLoading } = useQuery($axios.meetings.getMeeting(id || ''));

  useEffect(() => {
    if (originalMeeting && !editState) {
      setEditState(JSON.parse(JSON.stringify(originalMeeting)));
    }
  }, [originalMeeting]);

  const mutation = useMutation({
    mutationFn: async (updates: Partial<Meeting>) => {
      if (logoFile) {
        return $axios.meetings.updateMeetingWithLogo(id!, updates, logoFile);
      }
      return $axios.meetings.updateMeeting(id!, updates);
    },
    onSuccess: async (savedMeeting: Meeting) => {
      queryClient.setQueryData(['meeting', id], savedMeeting);
      await queryClient.invalidateQueries({ queryKey: ['meetings'] });
      await queryClient.invalidateQueries({ queryKey: ['meeting', id] });
      alert('회의록이 저장되었습니다.');
      navigate(`/meetings/detail/${id}`);
    },
    onError: (err) => {
      const data = (err as any).response?.data;
      const message = data?.errorMessage || data?.message || '저장 중 오류가 발생했습니다.';
      alert(message);
      console.error(err);
    }
  });

  // Handlers
  const handleUpdate = (updates: Partial<Meeting>) => {
    setEditState(prev => prev ? ({ ...prev, ...updates }) : null);
  };

  const handleSave = async () => {
    if (!editState) return;
    if (!editState.title.trim()) return alert('제목을 입력해주세요.');
    const meetingDateTime = editState.meetingAt ?? editState.date;
    if (meetingDateTime && Number.isNaN(new Date(meetingDateTime).getTime())) {
      return alert('유효한 회의 일시를 입력해주세요.');
    }
    
    // Save previous state for rollback
    const previousState = JSON.parse(JSON.stringify(editState));
    const previousLogoFileUrl = editState.logoFileUrl;
    
    try {
      const updates = {
        ...editState,
        logoPosition: logoPosition,
      };
      
      await mutation.mutateAsync(updates);
      
      // Success: clear temporary file state
      setLogoFile(null);
      
    } catch (error) {
      // Error: rollback to previous state
      setEditState(previousState);
      setLogoPreview(getMediaUrl(previousLogoFileUrl) || '');
      setLogoFile(null);
      
      console.error('Save error:', error);
      const data = (error as any).response?.data;
      const message = data?.errorMessage || data?.message || '저장 중 오류가 발생했습니다.';
      alert(message);
    }
  };

  const handleLogoChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      try {
        const analysis = await analyzeLogoFile(file);
        const resized = await resizeLogoFileToSpec(file, analysis);

        setLogoAnalysis(analysis);
        setLogoFile(resized.file);

        const reader = new FileReader();
        reader.onloadend = () => setLogoPreview(reader.result as string);
        reader.readAsDataURL(file);
      } catch (error) {
        console.error('Logo processing error:', error);
        alert('로고 이미지 처리 중 오류가 발생했습니다.');
      }
    }
  };

  const handleLogoPositionChange = (position: LogoPosition) => {
    setLogoPosition(position);
  };

  const handleLogoUpload = async (file: File) => {
    if (file.size > MAX_LOGO_SIZE) {
      alert('로고 파일 크기는 10MB 이하여야 합니다.');
      return;
    }

    try {
      const analysis = await analyzeLogoFile(file);
      const resized = await resizeLogoFileToSpec(file, analysis);

      setLogoAnalysis(analysis);
      setLogoFile(resized.file);

      const reader = new FileReader();
      reader.onloadend = () => setLogoPreview(reader.result as string);
      reader.readAsDataURL(file);
    } catch (error) {
      console.error('Logo processing error:', error);
      alert('로고 이미지 처리 중 오류가 발생했습니다.');
    }
  };

  const template = React.useMemo(() => {
    if (!editState) return undefined;
    return templates.find(t => String(t.id) === String(editState.templateId));
  }, [editState, templates]);

  useEffect(() => {
    if (editState) {
      if (!logoFile) {
        setLogoPreview(getMediaUrl(editState.logoFileUrl) || '');
        setLogoAnalysis(null);
      }
      setLogoPosition(editState.logoPosition || template?.logoPosition || 'top-left');
    }
  }, [editState, template, logoFile]);

  React.useLayoutEffect(() => {
    if (typeof window === 'undefined') {
      return;
    }

    const wrapperNode = documentWrapperRef.current;
    const zoomNode = zoomControlsRef.current;
    const mainNode = document.querySelector<HTMLElement>('[data-testid="meeting-edit-scroll"]');

    if (!wrapperNode || !zoomNode || !mainNode) {
      return;
    }

    let frameId = 0;
    let boundaryResizeObserver: ResizeObserver | null = null;

    const updateDockPosition = (): void => {
      const boundaryNode =
        wrapperNode.querySelector<HTMLElement>('[data-testid="meeting-editor-scale-container"]') ??
        wrapperNode.querySelector<HTMLElement>('[data-testid="meeting-editor-root"]');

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
  }, [editState?.id, zoomLevel]);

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
  }, [fitToWidth, editState?.id]);

  const handleEditZoomIn = (): void => {
    hasManualZoomRef.current = true;
    handleZoomIn();
  };

  const handleEditZoomOut = (): void => {
    hasManualZoomRef.current = true;
    handleZoomOut();
  };

  const meetingDate = (() => {
    const value = editState?.meetingAt ?? editState?.date ?? editState?.createdAt;
    if (!value) {
      return '';
    }

    const parsedDate = new Date(value);
    if (Number.isNaN(parsedDate.getTime())) {
      return '';
    }

    return parsedDate.toISOString().split('T')[0];
  })();

  const authorName = editState?.author || '이름';

  if (isLoading || !editState) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-white">
        <div className="h-[2.5rem] w-[2.5rem] animate-spin rounded-full border-4 border-[#EAF2FF] border-t-[#2B7FFF]"></div>
      </div>
    );
  }

  return (
    <div className="flex h-screen min-h-screen w-full flex-col overflow-hidden bg-white">
      <AppPageHeader
        title="회의록 수정"
      />

      <section className="h-[8.4375rem] w-full shrink-0 border-b border-[#E3E8EF] bg-white">
        <AppPageContent
          data-testid="meeting-edit-summary-inner"
          className="flex h-full flex-col gap-[1rem] py-[1.25rem]"
        >
          <div className="flex h-[2.8125rem] w-full flex-col justify-center gap-[0.5rem]">
            <h2 className="h-[1.25rem] w-full truncate text-[1rem] font-semibold leading-[1.25rem] tracking-[-0.02em] text-[#121926]">
              {editState.title}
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
              aria-label="회의록 수정 취소"
              onClick={() => navigate(`/meetings/detail/${id}`)}
              className="flex h-[2.125rem] min-w-0 flex-1 items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.98]"
            >
              취소
            </button>

            <button
              type="button"
              aria-label="회의록 저장"
              onClick={handleSave}
              disabled={mutation.isPending}
              className="flex h-[2.125rem] min-w-0 flex-1 items-center justify-center gap-[0.25rem] rounded-[0.5rem] bg-[#2B7FFF] px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] tracking-[-0.02em] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition active:scale-[0.98] disabled:opacity-50"
            >
              {mutation.isPending ? '저장 중...' : '저장'}
            </button>
          </div>
        </AppPageContent>
      </section>

      <main
        data-testid="meeting-edit-scroll"
        className="relative flex-1 overflow-auto scroll-smooth bg-[#F8FAFC] px-[var(--app-page-padding)] py-[1.5rem] shadow-[0px_1.25rem_1.5rem_-0.25rem_rgba(16,24,40,0.08),0px_0.5rem_0.5rem_-0.25rem_rgba(16,24,40,0.03)]"
      >
        <AppPageContent
          data-testid="meeting-edit-content"
          className="min-h-full px-0"
        >
          <div
            ref={paperViewportRef}
            data-testid="meeting-edit-paper-viewport"
            className="flex min-h-full w-full justify-center"
          >
            <div
              ref={documentWrapperRef}
              className="w-full animate-slide-up pb-[4rem]"
            >
              <MeetingEditor
                meeting={editState}
                template={template}
                onChange={handleUpdate}
                pageMode="a4-paged"
                zoomLevel={zoomLevel}
                logoPreview={logoPreview}
                logoPosition={logoPosition}
                logoAnalysis={logoAnalysis}
                onLogoChange={handleLogoChange}
                onLogoPositionChange={handleLogoPositionChange}
                onLogoUpload={handleLogoUpload}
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
          onZoomIn={handleEditZoomIn}
          onZoomOut={handleEditZoomOut}
          onReset={() => {}}
          min={MIN_ZOOM}
          max={MAX_ZOOM}
          className="!relative !bottom-auto !right-auto"
        />
      </div>
    </div>
  );
};
