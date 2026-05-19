import React, { useEffect, useState } from "react";
import { createPortal } from "react-dom";
import {
  DragDropContext,
  Droppable,
  Draggable,
  DropResult,
} from "@hello-pangea/dnd";
import { Meeting, Template, Schedule, LogoPosition } from "../../../types";
import { useResponsiveReorderMode } from "@/hooks/useResponsiveReorderMode";
import { ScheduleSection } from "./sections/ScheduleSection";
import {
  resolveSectionOrder,
  resolveVisibleBaseSectionKeys,
  getMinutesSectionLabel,
  isMinutesBaseSectionKey,
  MinutesBaseSectionKey,
} from "../utils/sectionOrder";
import { LogoAnalysis } from "@/utils/logoSpec";
import { A4PageFrame } from "./pagination/A4PageFrame";
import {
  A4_HEIGHT_MM,
  A4_PAGE_GAP_MM,
  A4_PADDING_BOTTOM_MM,
  A4_PADDING_TOP_MM,
  A4_PADDING_X_MM,
  A4_WIDTH_MM,
  FIRST_PAGE_SECTION_CAPACITY_MM,
  NEXT_PAGE_SECTION_CAPACITY_MM,
  getZoomStyle,
} from "./pagination/a4Layout";
import {
  paginateBlocks,
  estimateTextHeightMm,
} from "./pagination/paginateSections";
import { MeetingLogoSettingsPanel } from "./logo/MeetingLogoSettingsPanel";
import { readUserInfo } from "../../../auth/tokenStorage";
import {
  DOCUMENT_SEPARATOR_STYLE_OPTIONS,
  getDocumentSeparatorStyle,
  normalizeDocumentSeparatorStyle,
} from "../../../utils/documentSeparatorStyle";

const Icons = {
  Plus: () => (
    <svg
      className="w-3.5 h-3.5"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={2.5}
    >
      <title>추가</title>
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="M12 4.5v15m7.5-7.5h-15"
      />
    </svg>
  ),
  Trash: () => (
    <svg
      className="w-3.5 h-3.5"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={2}
    >
      <title>삭제</title>
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        d="m14.74 9-.346 9m-4.788 0L9.26 9m9.968-3.21c.342.052.682.107 1.022.166m-1.022-.165L18.16 19.673a2.25 2.25 0 0 1-2.244 2.077H8.084a2.25 2.25 0 0 1-2.244-2.077L4.772 5.79m14.456 0a48.108 48.108 0 0 0-3.478-.397m-12 .562c.34-.059.68-.114 1.022-.165m0 0a48.11 48.11 0 0 1 3.478-.397m7.5 0v-.916c0-1.18-.91-2.164-2.09-2.201a51.964 51.964 0 0 0-3.32 0c-1.18.037-2.09 1.022-2.09 2.201v.916m7.5 0a48.667 48.667 0 0 0-7.5 0"
      />
    </svg>
  ),
  ArrowUp: () => (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={2.5}
    >
      <title>Move up</title>
      <path strokeLinecap="round" strokeLinejoin="round" d="M5 15l7-7 7 7" />
    </svg>
  ),
  ArrowDown: () => (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
      strokeWidth={2.5}
    >
      <title>Move down</title>
      <path strokeLinecap="round" strokeLinejoin="round" d="M19 9l-7 7-7-7" />
    </svg>
  ),
};

interface MeetingEditorProps {
  meeting: Meeting;
  template?: Template;
  onChange: (updates: Partial<Meeting>) => void;
  pageMode?: "single" | "a4-paged";
  zoomLevel?: number;
  logoPreview?: string;
  logoPosition?: LogoPosition;
  logoAnalysis?: LogoAnalysis | null;
  onLogoChange?: (e: React.ChangeEvent<HTMLInputElement>) => void;
  onLogoPositionChange?: (position: LogoPosition) => void;
  onLogoUpload?: (file: File) => void;
}

const ALLOWED_LOGO_POSITIONS: readonly LogoPosition[] = [
  "top-left",
  "top-center",
  "top-right",
  "bottom-left",
  "bottom-center",
  "bottom-right",
];
const LOGO_WIDTH_MM = 35;
const LOGO_HEIGHT_MM = 12;

export const MeetingEditor: React.FC<MeetingEditorProps> = ({
  meeting,
  template,
  onChange,
  pageMode = "single",
  zoomLevel = 1,
  logoPreview,
  logoPosition,
  logoAnalysis,
  onLogoChange,
  onLogoPositionChange,
  onLogoUpload,
}) => {
  // Safe defaults
  const participants = meeting.participants || [];
  const schedules = meeting.schedules || [];
  const userInfo = readUserInfo<{ name?: string }>() ?? {};
  const fallbackAuthorName = userInfo.name ?? "";

  const [isDragging, setIsDragging] = useState(false);
  const [isTouchDrag, setIsTouchDrag] = useState(false);
  const isDesktopDndMode = useResponsiveReorderMode();

  useEffect(() => {
    if (!isTouchDrag || !isDragging) {
      return;
    }

    const preventTouchScroll = (event: TouchEvent): void => {
      event.preventDefault();
    };

    window.addEventListener("touchmove", preventTouchScroll, {
      passive: false,
      capture: true,
    });

    return () => {
      window.removeEventListener("touchmove", preventTouchScroll, {
        capture: true,
      });
    };
  }, [isDragging, isTouchDrag]);

  // Handlers
  const handleTitleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    onChange({ title: e.target.value });
  };

  const handleSummaryChange = (e: React.ChangeEvent<HTMLTextAreaElement>) => {
    onChange({ summary: e.target.value });
  };

  const formatDateTimeToInputValue = (dateString?: string): string => {
    if (!dateString) {
      return "";
    }

    const isoMatch = dateString.match(/^(\d{4}-\d{2}-\d{2}T\d{2}:\d{2})/);
    if (isoMatch) {
      return isoMatch[1];
    }

    const parsed = new Date(dateString);
    if (Number.isNaN(parsed.getTime())) {
      return "";
    }

    const year = parsed.getFullYear();
    const month = String(parsed.getMonth() + 1).padStart(2, "0");
    const day = String(parsed.getDate()).padStart(2, "0");
    const hour = String(parsed.getHours()).padStart(2, "0");
    const minute = String(parsed.getMinutes()).padStart(2, "0");
    return `${year}-${month}-${day}T${hour}:${minute}`;
  };

  // Participant Handlers
  const addParticipant = () => {
    onChange({ participants: [...participants, ""] });
  };
  const updateParticipant = (index: number, value: string) => {
    const newParts = [...participants];
    newParts[index] = value;
    onChange({ participants: newParts });
  };
  const removeParticipant = (index: number) => {
    onChange({ participants: participants.filter((_, i) => i !== index) });
  };

  // Schedule Handlers (Delegated to Component)
  const handleSchedulesChange = (newSchedules: Schedule[]) => {
    onChange({ schedules: newSchedules });
  };

  const buildRowMeta = (
    values: string[],
    prefix: string,
  ): Array<{ key: string; value: string; index: number }> => {
    return values.map((value, index) => ({
      key: `${prefix}-${index}`,
      value,
      index,
    }));
  };

  const participantRows = buildRowMeta(participants, "participant");
  const decisionRows = buildRowMeta(meeting.decisions || [], "decision");

  const customFieldMap = meeting.customFields ?? {};
  const visibleBaseSectionKeys = resolveVisibleBaseSectionKeys(template);
  const orderedSectionKeys = resolveSectionOrder({
    sectionOrders: meeting.sectionOrders,
    visibleSectionKeys: visibleBaseSectionKeys,
    customFieldKeys: Object.keys(customFieldMap),
  });

  const handleSectionDragEnd = (result: DropResult): void => {
    if (!result.destination) {
      return;
    }

    const nextOrder = Array.from(orderedSectionKeys);
    const [moved] = nextOrder.splice(result.source.index, 1);
    nextOrder.splice(result.destination.index, 0, moved);
    onChange({ sectionOrders: nextOrder });
  };

  const handleMoveSection = (index: number, direction: "up" | "down"): void => {
    const destinationIndex = direction === "up" ? index - 1 : index + 1;
    if (destinationIndex < 0 || destinationIndex >= orderedSectionKeys.length) {
      return;
    }

    const nextOrder = Array.from(orderedSectionKeys);
    const [moved] = nextOrder.splice(index, 1);
    nextOrder.splice(destinationIndex, 0, moved);
    onChange({ sectionOrders: nextOrder });
  };

  const renderSection = (sectionKey: string): React.ReactNode => {
    if (isMinutesBaseSectionKey(sectionKey)) {
      return renderBaseSection(sectionKey);
    }

    const value = customFieldMap[sectionKey];
    return (
      <section className="animate-enter">
        <h3 className="text-[16px] font-bold text-gray-900 mb-3 flex items-center gap-2">
          <span className="w-1.5 h-4 bg-brand-500 rounded-full"></span>
          {sectionKey}
        </h3>
        <textarea
          className="w-full min-h-[80px] p-4 bg-gray-50/30 hover:bg-gray-50/50 focus:bg-white border border-gray-100 rounded-2xl outline-none text-gray-700 leading-relaxed text-[15px] focus:ring-4 focus:ring-brand-500/5 focus:border-brand-500/30 transition-all placeholder:text-gray-300 block"
          value={typeof value === "string" ? value : ""}
          onChange={(e) => {
            const newFields = {
              ...customFieldMap,
              [sectionKey]: e.target.value,
            };
            onChange({ customFields: newFields });
          }}
          placeholder={`${sectionKey} 내용을 입력하세요...`}
        />
      </section>
    );
  };

  const renderBaseSection = (
    sectionKey: MinutesBaseSectionKey,
  ): React.ReactNode => {
    switch (sectionKey) {
      case "participants":
        return (
          <section className="animate-enter">
            <h3 className="text-[16px] font-bold text-gray-900 mb-3 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <span className="w-1.5 h-4 bg-brand-500 rounded-full"></span>
                {getMinutesSectionLabel(sectionKey)}
              </div>
              <button
                onClick={addParticipant}
                className="text-[11px] bg-brand-50 text-brand-600 px-2 py-1.5 rounded-lg hover:bg-brand-100 transition-all flex items-center gap-1 font-bold active:scale-95"
                type="button"
              >
                <Icons.Plus /> 추가
              </button>
            </h3>

            <div className="pl-3 border-l-2 border-brand-50 min-h-[40px] flex flex-wrap gap-2">
              {participantRows.map((row) => (
                <div
                  key={row.key}
                  className="flex items-center gap-1 bg-gray-50/50 rounded-xl pr-1 border border-transparent focus-within:border-brand-200 focus-within:bg-white transition-all shadow-sm hover:border-gray-200"
                >
                  <input
                    value={row.value}
                    onChange={(e) =>
                      updateParticipant(row.index, e.target.value)
                    }
                    className="bg-transparent border-none text-[14px] text-gray-700 font-bold px-3 py-1.5 focus:ring-0 w-28 placeholder:text-gray-300"
                    placeholder="참석자 이름"
                  />
                  <button
                    onClick={() => removeParticipant(row.index)}
                    className="text-gray-300 hover:text-red-400 p-1.5 transition-colors"
                    type="button"
                  >
                    <Icons.Trash />
                  </button>
                </div>
              ))}
            </div>
          </section>
        );
      case "meetingOverview":
        return (
          <section className="animate-enter">
            <h3 className="text-[16px] font-bold text-gray-900 mb-3 flex items-center gap-2">
              <span className="w-1.5 h-4 bg-brand-500 rounded-full"></span>
              {getMinutesSectionLabel(sectionKey)}
            </h3>
            <textarea
              className="w-full min-h-[60px] p-4 bg-gray-50/30 hover:bg-gray-50/50 focus:bg-white border border-gray-100 rounded-2xl outline-none text-gray-700 leading-relaxed text-[15px] focus:ring-4 focus:ring-brand-500/5 focus:border-brand-500/30 transition-all placeholder:text-gray-300 block"
              value={meeting.meetingOverview || ""}
              onChange={(e) => onChange({ meetingOverview: e.target.value })}
              placeholder="회의의 목적과 개요를 입력하세요..."
            />
          </section>
        );
      case "summary":
        return (
          <section className="animate-enter">
            <h3 className="text-[16px] font-bold text-gray-900 mb-3 flex items-center gap-2">
              <span className="w-1.5 h-4 bg-brand-500 rounded-full"></span>
              {getMinutesSectionLabel(sectionKey)}
            </h3>
            <textarea
              className="w-full min-h-[300px] p-6 bg-gray-50/30 hover:bg-gray-50/50 focus:bg-white border border-gray-100 rounded-2xl outline-none text-gray-800 leading-relaxed text-[15px] focus:ring-4 focus:ring-brand-500/5 focus:border-brand-500/30 transition-all placeholder:text-gray-300 block font-medium"
              value={meeting.summary || ""}
              onChange={handleSummaryChange}
              placeholder="# 주요 내용을 입력하세요 (마크다운 지원)"
              spellCheck={false}
            />
          </section>
        );
      case "meetingContent":
        return (
          <section className="animate-enter">
            <h3 className="text-[16px] font-bold text-gray-900 mb-3 flex items-center gap-2">
              <span className="w-1.5 h-4 bg-brand-500 rounded-full"></span>
              {getMinutesSectionLabel(sectionKey)}
            </h3>
            <textarea
              className="w-full min-h-[220px] p-6 bg-gray-50/30 hover:bg-gray-50/50 focus:bg-white border border-gray-100 rounded-2xl outline-none text-gray-800 leading-relaxed text-[15px] focus:ring-4 focus:ring-brand-500/5 focus:border-brand-500/30 transition-all placeholder:text-gray-300 block font-medium"
              value={meeting.meetingContent || ""}
              onChange={(e) => onChange({ meetingContent: e.target.value })}
              placeholder="회의 내용을 입력하세요..."
              spellCheck={false}
            />
          </section>
        );
      case "remarks":
        return (
          <section className="animate-enter">
            <h3 className="text-[16px] font-bold text-gray-900 mb-3 flex items-center gap-2">
              <span className="w-1.5 h-4 bg-brand-500 rounded-full"></span>
              {getMinutesSectionLabel(sectionKey)}
            </h3>
            <textarea
              className="w-full min-h-[120px] p-6 bg-gray-50/30 hover:bg-gray-50/50 focus:bg-white border border-gray-100 rounded-2xl outline-none text-gray-800 leading-relaxed text-[15px] focus:ring-4 focus:ring-brand-500/5 focus:border-brand-500/30 transition-all placeholder:text-gray-300 block font-medium"
              value={meeting.remarks || ""}
              onChange={(e) => onChange({ remarks: e.target.value })}
              placeholder="비고를 입력하세요..."
              spellCheck={false}
            />
          </section>
        );
      case "decisions":
        return (
          <section className="animate-enter">
            <h3 className="text-[16px] font-bold text-gray-900 mb-3 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <span className="w-1.5 h-4 bg-brand-500 rounded-full"></span>
                {getMinutesSectionLabel(sectionKey)}
              </div>
              <button
                onClick={() =>
                  onChange({ decisions: [...(meeting.decisions || []), ""] })
                }
                className="text-[11px] bg-brand-50 text-brand-600 px-2 py-1.5 rounded-lg hover:bg-brand-100 transition-all flex items-center gap-1 font-bold active:scale-95"
                type="button"
              >
                <Icons.Plus /> 추가
              </button>
            </h3>
            <div className="space-y-2 pl-3 border-l-2 border-brand-50">
              {decisionRows.map((row) => (
                <div key={row.key} className="flex gap-2 group">
                  <div className="flex-1 bg-gray-50/50 rounded-xl border border-transparent focus-within:border-brand-200 focus-within:bg-white transition-all shadow-sm flex items-center px-4 py-2 hover:border-gray-200">
                    <span className="text-brand-500 font-bold mr-3">•</span>
                    <input
                      value={row.value}
                      onChange={(e) => {
                        const nextDecisions = [...(meeting.decisions || [])];
                        nextDecisions[row.index] = e.target.value;
                        onChange({ decisions: nextDecisions });
                      }}
                      className="bg-transparent border-none text-[15px] text-gray-800 font-medium focus:ring-0 flex-1 placeholder:text-gray-300"
                      placeholder="결정된 사항을 입력하세요"
                    />
                    <button
                      onClick={() =>
                        onChange({
                          decisions: meeting.decisions?.filter(
                            (_, listIndex) => listIndex !== row.index,
                          ),
                        })
                      }
                      className="text-gray-300 hover:text-red-400 opacity-0 group-hover:opacity-100 transition-all"
                      type="button"
                    >
                      <Icons.Trash />
                    </button>
                  </div>
                </div>
              ))}
              {(meeting.decisions || []).length === 0 && (
                <p className="text-gray-400 text-[14px] italic">
                  기록된 결정 사항이 없습니다.
                </p>
              )}
            </div>
          </section>
        );
      case "schedules":
        return (
          <section className="animate-enter">
            <h3 className="text-[16px] font-bold text-gray-900 mb-6 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <span className="w-1.5 h-4 bg-brand-500 rounded-full"></span>
                {getMinutesSectionLabel(sectionKey)}
              </div>
            </h3>
            <ScheduleSection
              schedules={schedules}
              isEditing={true}
              onChange={handleSchedulesChange}
            />
          </section>
        );
      default:
        return null;
    }
  };

  const logoSettingsPanel = (
    <MeetingLogoSettingsPanel
      logoPreview={logoPreview}
      logoPosition={logoPosition}
      logoAnalysis={logoAnalysis}
      onLogoUpload={onLogoUpload}
      onLogoPositionChange={onLogoPositionChange}
    />
  );

  const estimateEditorSectionHeightMm = (sectionKey: string): number => {
    if (!isMinutesBaseSectionKey(sectionKey)) {
      return estimateTextHeightMm(String(customFieldMap[sectionKey] || ""), {
        baseMm: 34,
        charsPerLine: 44,
        lineHeightMm: 6,
        maxMm: 170,
      });
    }

    switch (sectionKey) {
      case "participants":
        return 30 + Math.ceil(Math.max(1, participants.length) / 3) * 12;
      case "meetingOverview":
        return estimateTextHeightMm(meeting.meetingOverview || "", {
          baseMm: 34,
          charsPerLine: 44,
          lineHeightMm: 6,
          maxMm: 150,
        });
      case "summary":
        return estimateTextHeightMm(meeting.summary || "", {
          baseMm: 46,
          charsPerLine: 44,
          lineHeightMm: 6,
          maxMm: 180,
        });
      case "meetingContent":
        return estimateTextHeightMm(meeting.meetingContent || "", {
          baseMm: 42,
          charsPerLine: 44,
          lineHeightMm: 6,
          maxMm: 180,
        });
      case "remarks":
        return estimateTextHeightMm(meeting.remarks || "", {
          baseMm: 38,
          charsPerLine: 44,
          lineHeightMm: 6,
          maxMm: 160,
        });
      case "decisions":
        return 34 + Math.max(1, (meeting.decisions || []).length) * 11;
      case "schedules":
        return 40 + Math.max(1, schedules.length) * 14;
      default:
        return 46;
    }
  };

  const sectionPages = React.useMemo(() => {
    if (pageMode === "single") {
      return [orderedSectionKeys];
    }

    const blocks = orderedSectionKeys.map((sectionKey) => ({
      id: sectionKey,
      sectionKey,
      estimatedHeightMm: estimateEditorSectionHeightMm(sectionKey),
      payload: sectionKey,
    }));

    return paginateBlocks(blocks, {
      firstPageCapacityMm: FIRST_PAGE_SECTION_CAPACITY_MM,
      nextPageCapacityMm: NEXT_PAGE_SECTION_CAPACITY_MM,
    }).map((page) => page.blocks.map((block) => block.payload));
  }, [
    orderedSectionKeys,
    pageMode,
    meeting.summary,
    meeting.meetingContent,
    meeting.remarks,
    meeting.meetingOverview,
    meeting.decisions,
    schedules.length,
    customFieldMap,
  ]);

  const sectionIndexMap = React.useMemo(
    () =>
      new Map(
        orderedSectionKeys.map((sectionKey, index) => [sectionKey, index]),
      ),
    [orderedSectionKeys],
  );

  const activeLogoPositionRaw =
    logoPosition || meeting.logoPosition || template?.logoPosition;
  const normalizedLogoPosition = activeLogoPositionRaw
    ? (activeLogoPositionRaw.toLowerCase().replace(/_/g, "-") as LogoPosition)
    : undefined;
  const activeLogoPosition = normalizedLogoPosition
    ? ALLOWED_LOGO_POSITIONS.includes(normalizedLogoPosition)
      ? normalizedLogoPosition
      : "top-left"
    : undefined;
  const activeLogoUrl = logoPreview || meeting.logoFileUrl || template?.logoUrl;
  const templateLabel = template?.name?.trim() || "";
  const activeCompanyHeaderCenterText =
    meeting.companyHeaderCenterText ?? template?.companyHeaderCenterText ?? "";
  const activeDocumentSeparatorStyle = normalizeDocumentSeparatorStyle(
    meeting.documentSeparatorStyle ?? template?.documentSeparatorStyle,
  );

  const shouldRenderLogo = (
    pageIndex: number,
    _totalPages: number,
  ): boolean => {
    if (!activeLogoUrl) {
      return false;
    }
    if (!activeLogoPosition) {
      return pageIndex === 0;
    }
    return true;
  };

  const safeStartMm = A4_PADDING_X_MM;
  const safeWidthMm = A4_WIDTH_MM - A4_PADDING_X_MM - A4_PADDING_X_MM;
  const effectiveLogoPosition = activeLogoPosition || "top-left";
  const isTopLogo = effectiveLogoPosition.startsWith("top-");
  const isCenterLogo = effectiveLogoPosition.endsWith("center");
  const isRightLogo = effectiveLogoPosition.endsWith("right");
  const logoLeftMm = isCenterLogo
    ? safeStartMm + safeWidthMm / 2 - LOGO_WIDTH_MM / 2
    : isRightLogo
      ? safeStartMm + safeWidthMm - LOGO_WIDTH_MM
      : safeStartMm;
  const logoTopMm = Math.max(0, (A4_PADDING_TOP_MM - LOGO_HEIGHT_MM) / 2);
  const logoBottomMm =
    A4_HEIGHT_MM -
    A4_PADDING_BOTTOM_MM +
    Math.max(0, (A4_PADDING_BOTTOM_MM - LOGO_HEIGHT_MM) / 2);

  const renderEditableDocumentSeparatorControls = (): React.ReactNode => (
    <div className="mt-4 flex flex-col gap-2">
      <label
        htmlFor="meeting-editor-separator-style-select"
        className="text-[10px] font-black text-gray-400 uppercase tracking-widest"
      >
        구분선
      </label>
      <select
        id="meeting-editor-separator-style-select"
        value={activeDocumentSeparatorStyle}
        onChange={(event) =>
          onChange({
            documentSeparatorStyle: normalizeDocumentSeparatorStyle(event.target.value),
          })
        }
        data-testid="meeting-editor-separator-style-select"
        className="h-9 w-full rounded-lg border border-gray-100 bg-gray-50 px-3 text-[13px] font-bold text-gray-700 outline-none transition-all focus:border-brand-200 focus:bg-white focus:ring-2 focus:ring-brand-500/10"
      >
        {DOCUMENT_SEPARATOR_STYLE_OPTIONS.map((style) => (
          <option key={style.id} value={style.id}>
            {style.label}
          </option>
        ))}
      </select>
      <div
        data-testid="meeting-editor-separator-style-preview"
        className="h-[2px] w-full"
        style={getDocumentSeparatorStyle(activeDocumentSeparatorStyle)}
        aria-hidden="true"
      />
    </div>
  );

  const renderEditableFirstPageMeta = (): React.ReactNode => (
    <>
      <div className="text-center mb-8 relative">
        <input
          type="text"
          value={activeCompanyHeaderCenterText}
          onChange={(event) => onChange({ companyHeaderCenterText: event.target.value })}
          placeholder="문서 중앙 문구를 입력하세요"
          className="mb-3 w-full text-center text-[17px] font-bold text-gray-900 leading-tight border-2 border-transparent hover:border-gray-100 focus:border-brand-500 focus:ring-4 focus:ring-brand-500/5 focus:outline-none bg-transparent placeholder:text-gray-300 transition-all py-2 px-4 rounded-2xl break-keep"
        />
        <input
          type="text"
          value={meeting.title}
          onChange={handleTitleChange}
          placeholder="회의 제목을 입력하세요"
          className="w-full text-center text-[21px] font-black text-gray-900 leading-tight tracking-tight border-2 border-transparent hover:border-gray-100 focus:border-brand-500 focus:ring-4 focus:ring-brand-500/5 focus:outline-none bg-transparent placeholder:text-gray-300 transition-all py-2 px-4 rounded-2xl break-keep"
        />
      </div>

      <div className="mb-10">
        <div className="flex justify-between items-end pb-4">
          <div className="flex flex-col gap-1">
            <span className="text-[10px] font-black text-gray-400 uppercase tracking-widest">
              회의 일시
            </span>
            <div className="bg-gray-50 rounded-lg border border-gray-100 focus-within:bg-white focus-within:border-brand-200 focus-within:ring-2 focus-within:ring-brand-500/10 transition-all px-2 py-1">
              <input
                type="datetime-local"
                value={formatDateTimeToInputValue(meeting.meetingAt || meeting.date)}
                onChange={(event) =>
                  onChange({
                    date: event.target.value,
                    meetingAt: event.target.value,
                  })
                }
                className="text-[15px] font-bold text-gray-900 bg-transparent border-none p-0 focus:ring-0 focus:outline-none placeholder:text-gray-300 w-full"
              />
            </div>
          </div>
          <div className="flex flex-col gap-1 text-right">
            <div className="bg-gray-50 rounded-lg border border-gray-100 focus-within:bg-white focus-within:border-brand-200 focus-within:ring-2 focus-within:ring-brand-500/10 transition-all px-2 py-1 mb-0.5">
              <input
                value={meeting.departmentName || ""}
                onChange={(event) => onChange({ departmentName: event.target.value })}
                placeholder="부서 입력"
                className="text-[11px] font-black text-brand-500 bg-transparent border-none p-0 text-right focus:ring-0 focus:outline-none placeholder:text-brand-200 w-full"
              />
            </div>
            <div className="flex flex-col gap-0.5">
              <span className="text-[10px] font-black text-gray-400 uppercase tracking-widest block">
                작성자
              </span>
              <div className="bg-gray-50 rounded-lg border border-gray-100 focus-within:bg-white focus-within:border-brand-200 focus-within:ring-2 focus-within:ring-brand-500/10 transition-all px-2 py-1">
                <input
                  value={meeting.author ?? ""}
                  onChange={(event) => onChange({ author: event.target.value })}
                  placeholder={fallbackAuthorName || "작성자 입력"}
                  className="text-[14px] font-black text-gray-900 bg-transparent border-none p-0 text-right focus:ring-0 focus:outline-none placeholder:text-gray-300 w-full"
                />
              </div>
            </div>
          </div>
        </div>
        {renderEditableDocumentSeparatorControls()}
      </div>
    </>
  );

  const renderDraggableSection = (
    sectionKey: string,
    index: number,
  ): React.ReactNode => (
    <Draggable
      key={sectionKey}
      draggableId={sectionKey}
      index={index}
      isDragDisabled={!isDesktopDndMode}
    >
      {(dragProvided, snapshot) => {
        const sectionItem = (
          <div
            ref={dragProvided.innerRef}
            {...dragProvided.draggableProps}
            style={dragProvided.draggableProps.style}
            className={`flex gap-3 p-3 rounded-[18px] group border transition-colors ${
              snapshot.isDragging
                ? "bg-white border-brand-200 shadow-xl z-[9999]"
                : "bg-gray-50/40 border-transparent hover:border-gray-200"
            }`}
            data-testid={`meeting-section-item-${sectionKey}`}
          >
            {isDesktopDndMode ? (
              <div
                {...dragProvided.dragHandleProps}
                onTouchStartCapture={() => setIsTouchDrag(true)}
                onMouseDownCapture={() => setIsTouchDrag(false)}
                className={`h-fit p-1 text-gray-300 hover:text-gray-500 transition-colors cursor-grab active:cursor-grabbing select-none ${
                  isTouchDrag
                    ? "touch-none"
                    : isDragging
                      ? "touch-none"
                      : "touch-manipulation"
                }`}
                style={{
                  WebkitUserSelect: "none",
                  WebkitTouchCallout: "none",
                }}
                data-testid={`meeting-drag-handle-${sectionKey}`}
              >
                <svg
                  className="w-5 h-5"
                  fill="none"
                  stroke="currentColor"
                  viewBox="0 0 24 24"
                  strokeWidth={2}
                >
                  <title>Drag Handle</title>
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    d="M4 8h16M4 16h16"
                  />
                </svg>
              </div>
            ) : (
              <div className="h-fit flex flex-col gap-1">
                <button
                  type="button"
                  onClick={() => handleMoveSection(index, "up")}
                  disabled={index === 0}
                  className="w-11 h-11 rounded-xl border border-gray-200 bg-white text-gray-500 transition-all active:scale-95 enabled:hover:bg-gray-50 enabled:hover:text-gray-700 disabled:opacity-35 disabled:cursor-not-allowed flex items-center justify-center"
                  aria-label="섹션 위로 이동"
                  data-testid={`meeting-section-move-up-${sectionKey}`}
                >
                  <Icons.ArrowUp />
                </button>
                <button
                  type="button"
                  onClick={() => handleMoveSection(index, "down")}
                  disabled={index === orderedSectionKeys.length - 1}
                  className="w-11 h-11 rounded-xl border border-gray-200 bg-white text-gray-500 transition-all active:scale-95 enabled:hover:bg-gray-50 enabled:hover:text-gray-700 disabled:opacity-35 disabled:cursor-not-allowed flex items-center justify-center"
                  aria-label="섹션 아래로 이동"
                  data-testid={`meeting-section-move-down-${sectionKey}`}
                >
                  <Icons.ArrowDown />
                </button>
              </div>
            )}
            <div className="flex-1">{renderSection(sectionKey)}</div>
          </div>
        );

        if (
          !snapshot.isDragging ||
          typeof document === "undefined" ||
          isTouchDrag
        ) {
          return sectionItem;
        }

        return createPortal(sectionItem, document.body);
      }}
    </Draggable>
  );

  const zoomedStyle = {
    ...getZoomStyle(zoomLevel),
    marginBottom: `${(zoomLevel - 1) * 100}px`,
  };

  return (
    <div
      data-testid="meeting-editor-root"
      className="max-w-full flex flex-col gap-4"
      style={{ width: `${A4_WIDTH_MM}mm` }}
    >
      {logoSettingsPanel}

      {pageMode === "a4-paged" ? (
        <div className="w-full flex justify-center overflow-visible">
          <div
            data-testid="meeting-editor-scale-container"
            className="origin-top shrink-0 inline-block"
            style={zoomedStyle}
          >
            <DragDropContext
              onDragStart={() => setIsDragging(true)}
              onDragEnd={(result) => {
                setIsDragging(false);
                setIsTouchDrag(false);
                handleSectionDragEnd(result);
              }}
            >
              <Droppable droppableId="meeting-sections">
                {(provided) => (
                  <div
                    {...provided.droppableProps}
                    ref={provided.innerRef}
                    className="flex flex-col"
                    data-testid="meeting-sections-list"
                    style={{ rowGap: `${A4_PAGE_GAP_MM}mm` }}
                  >
                    {sectionPages.map((pageSectionKeys, pageIndex) => {
                      const isFirstPage = pageIndex === 0;
                      const isLastPage = pageIndex === sectionPages.length - 1;
                      return (
                        <A4PageFrame
                          key={`editor-page-${pageIndex}`}
                          dataTestId={`meeting-editor-page-${pageIndex + 1}`}
                        >
                          {shouldRenderLogo(pageIndex, sectionPages.length) && (
                            <img
                              src={activeLogoUrl}
                              alt="Logo"
                              className="absolute object-contain opacity-90 select-none pointer-events-none"
                              style={{
                                width: `${LOGO_WIDTH_MM}mm`,
                                height: `${LOGO_HEIGHT_MM}mm`,
                                left: `${logoLeftMm}mm`,
                                top: isTopLogo
                                  ? `${logoTopMm}mm`
                                  : `${logoBottomMm}mm`,
                              }}
                            />
                          )}

                          {isFirstPage && renderEditableFirstPageMeta()}

                          <div className="flex-1 space-y-10">
                            {pageSectionKeys.map((sectionKey) =>
                              renderDraggableSection(
                                sectionKey,
                                sectionIndexMap.get(sectionKey) ?? 0,
                              ),
                            )}
                          </div>

                          {isLastPage && templateLabel ? (
                            <div className="mt-[20mm] pt-8 border-t border-gray-100 flex justify-end items-center text-[10px] text-gray-400 font-bold font-mono uppercase tracking-[0.2em] select-none">
                              <span>{templateLabel}</span>
                            </div>
                          ) : null}
                        </A4PageFrame>
                      );
                    })}
                    {provided.placeholder}
                  </div>
                )}
              </Droppable>
            </DragDropContext>
          </div>
        </div>
      ) : (
        <div
          data-testid="meeting-editor-scale-container"
          className="origin-top shrink-0"
          style={zoomedStyle}
        >
          <div
            className="bg-white shadow-2xl transition-transform duration-300 origin-top mx-auto relative"
            style={{
              width: `${A4_WIDTH_MM}mm`,
              minHeight: `${A4_HEIGHT_MM}mm`,
            }}
          >
            {shouldRenderLogo(0, 1) && (
              <img
                src={activeLogoUrl}
                alt="Logo"
                className="absolute object-contain opacity-90 select-none pointer-events-none"
                style={{
                  width: `${LOGO_WIDTH_MM}mm`,
                  height: `${LOGO_HEIGHT_MM}mm`,
                  left: `${logoLeftMm}mm`,
                  top: isTopLogo ? `${logoTopMm}mm` : `${logoBottomMm}mm`,
                }}
              />
            )}

            <div
              className="relative h-full flex flex-col"
              style={{
                paddingLeft: `${A4_PADDING_X_MM}mm`,
                paddingRight: `${A4_PADDING_X_MM}mm`,
                paddingTop: `${A4_PADDING_TOP_MM}mm`,
                paddingBottom: `${A4_PADDING_BOTTOM_MM}mm`,
              }}
            >
              {renderEditableFirstPageMeta()}

              <div className="flex-1">
                <DragDropContext
                  onDragStart={() => setIsDragging(true)}
                  onDragEnd={(result) => {
                    setIsDragging(false);
                    setIsTouchDrag(false);
                    handleSectionDragEnd(result);
                  }}
                >
                  <Droppable droppableId="meeting-sections">
                    {(provided) => (
                      <div
                        {...provided.droppableProps}
                        ref={provided.innerRef}
                        className="space-y-10"
                        data-testid="meeting-sections-list"
                      >
                        {orderedSectionKeys.map((sectionKey, index) =>
                          renderDraggableSection(sectionKey, index),
                        )}
                        {provided.placeholder}
                      </div>
                    )}
                  </Droppable>
                </DragDropContext>
              </div>

              {templateLabel ? (
                <div className="mt-[20mm] pt-8 border-t border-gray-100 flex justify-end items-center text-[10px] text-gray-400 font-bold font-mono uppercase tracking-[0.2em] select-none">
                  <span>{templateLabel}</span>
                </div>
              ) : null}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
