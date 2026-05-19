import React from "react";
import {
  Meeting,
  Template,
  LogoPosition,
  Schedule,
  TranscriptSegment,
  DocumentSeparatorStyle,
} from "../../../types";
import { getMediaUrl } from "@/utils/mediaUrl";
import { MEETING_LAYOUT_CONTRACT } from "./pagination/layoutContract";
import {
  resolveSectionOrder,
  resolveVisibleBaseSectionKeys,
  getMinutesSectionLabel,
  isMinutesBaseSectionKey,
} from "../utils/sectionOrder";
import { readUserInfo } from "../../../auth/tokenStorage";
import { getDocumentSeparatorStyle } from "../../../utils/documentSeparatorStyle";

interface MeetingPaperModel {
  title: string;
  date: string | number;
  summary?: string;
  schedules?: Schedule[];
  transcript?: TranscriptSegment[];
  participants?: string[];
  meetingOverview?: string;
  meetingContent?: string;
  remarks?: string;
  sectionOrders?: string[];
  decisions?: string[];
  logoFileUrl?: string;
  departmentName?: string;
  logoPosition?: LogoPosition;
  companyHeaderCenterText?: string;
  documentSeparatorStyle?: DocumentSeparatorStyle;
  customFields?: Record<string, unknown>;
  author?: string;
}

type PageMode = "single" | "a4-paged";
type PaginationMode = "legacy" | "flow";

type FlowItemKind = "participant" | "paragraph" | "decision" | "schedule";

interface FlowItem {
  id: string;
  kind: FlowItemKind;
  text?: string;
  schedule?: Schedule;
  estimatedHeightMm: number;
}

interface FlowSection {
  sectionKey: string;
  headingLabel: string;
  items: FlowItem[];
}

interface FlowPageEntry {
  id: string;
  measureKey: string;
  sectionKey: string;
  headingLabel: string;
  showHeading: boolean;
  item: FlowItem;
}

interface FlowPage {
  index: number;
  capacityMm: number;
  usedMm: number;
  entries: FlowPageEntry[];
}

interface LayoutState {
  itemHeightsMm: Record<string, number>;
  headingHeightsMm: Record<string, number>;
  entryHeightsMm: Record<string, number>;
  firstPageMetaHeightMm: number | null;
  passCount: number;
  isStable: boolean;
}

interface MeetingPaperProps {
  meeting: Meeting | MeetingPaperModel;
  template?: Template;
  zoomLevel?: number;
  className?: string;
  isEditing?: boolean;
  onSummaryChange?: (text: string) => void;
  readOnly?: boolean;
  pageMode?: PageMode;
  headerText?: string;
  footerText?: string;
  showGeneratedBadge?: boolean;
  paginationMode?: PaginationMode;
  titleAtomic?: boolean;
}

const PAGE_WIDTH_MM = MEETING_LAYOUT_CONTRACT.page.widthMm;
const PAGE_HEIGHT_MM = MEETING_LAYOUT_CONTRACT.page.heightMm;
const PAGE_GAP_MM = MEETING_LAYOUT_CONTRACT.page.gapMm;
const MARGIN_LEFT_MM = MEETING_LAYOUT_CONTRACT.page.margin.leftMm;
const MARGIN_RIGHT_MM = MEETING_LAYOUT_CONTRACT.page.margin.rightMm;
const MARGIN_TOP_MM = MEETING_LAYOUT_CONTRACT.page.margin.topMm;
const MARGIN_BOTTOM_MM = MEETING_LAYOUT_CONTRACT.page.margin.bottomMm;
const CONTENT_WIDTH_MM = PAGE_WIDTH_MM - MARGIN_LEFT_MM - MARGIN_RIGHT_MM;
const CONTENT_HEIGHT_MM = PAGE_HEIGHT_MM - MARGIN_TOP_MM - MARGIN_BOTTOM_MM;
const FIRST_PAGE_META_RESERVED_MM =
  MEETING_LAYOUT_CONTRACT.pagination.firstPageHeaderReservedMm;
const SECTION_HEADING_HEIGHT_MM = 12;
const SECTION_ITEM_GAP_MM = 4;
const FIRST_PAGE_META_VERTICAL_SPACING_MM = 33;
const LOGO_WIDTH_MM = MEETING_LAYOUT_CONTRACT.logo.widthMm;
const LOGO_HEIGHT_MM = MEETING_LAYOUT_CONTRACT.logo.heightMm;
const MAX_SINGLE_PARAGRAPH_CHARS = 360;
const PARAGRAPH_CHARS_PER_LINE = 68;
const SUMMARY_CHARS_PER_LINE = 64;
const DECISION_CHARS_PER_LINE = 62;
const MAX_LAYOUT_PASSES = 2;
const MM_EPSILON = 1.0;
const MIN_FILL_THRESHOLD = 0.85;
const DOCUMENT_SEPARATOR_COLOR = "#155E75";

const ALLOWED_LOGO_POSITIONS: readonly LogoPosition[] = [
  "top-left",
  "top-center",
  "top-right",
  "bottom-left",
  "bottom-center",
  "bottom-right",
];

const getZoomStyle = (zoomLevel: number): React.CSSProperties => ({
  transform: `scale(${zoomLevel})`,
  transformOrigin: "top center",
});

const roundMm = (value: number): number => {
  return Math.round(value * 10) / 10;
};

const buildEntryMeasureKey = (
  sectionKey: string,
  itemId: string,
  showHeading: boolean,
): string => `${sectionKey}:${itemId}:${showHeading ? "heading" : "body"}`;

const splitLongText = (value: string, maxChars: number): string[] => {
  const chunks: string[] = [];
  let cursor = 0;

  while (cursor < value.length) {
    chunks.push(value.slice(cursor, cursor + maxChars).trim());
    cursor += maxChars;
  }

  return chunks.filter(Boolean);
};

const splitTextToParagraphs = (text: string, maxChars: number): string[] => {
  const normalized = text.trim();
  if (!normalized) {
    return [];
  }

  const paragraphs = normalized
    .split(/\n{2,}/)
    .map((item) => item.trim())
    .filter(Boolean);

  const sourceParagraphs = paragraphs.length > 0 ? paragraphs : [normalized];

  return sourceParagraphs.flatMap((paragraph) => {
    if (paragraph.length <= maxChars) {
      return [paragraph];
    }
    return splitLongText(paragraph, maxChars);
  });
};

const estimateTextHeightMm = (
  text: string,
  charsPerLine: number,
  lineHeightMm: number,
  minMm: number,
  maxMm: number,
): number => {
  const normalized = text.trim();
  if (!normalized) {
    return minMm;
  }

  const lines = Math.max(1, Math.ceil(normalized.length / charsPerLine));
  return Math.min(maxMm, Math.max(minMm, lines * lineHeightMm + minMm * 0.35));
};

const normalizeLogoPosition = (position: string): LogoPosition => {
  const normalized = position.toLowerCase().replace(/_/g, "-") as LogoPosition;
  if (ALLOWED_LOGO_POSITIONS.includes(normalized)) {
    return normalized;
  }
  return "top-left";
};

const resolveDocumentSeparatorStyle = (
  meetingStyle?: DocumentSeparatorStyle,
  templateStyle?: DocumentSeparatorStyle,
): DocumentSeparatorStyle => {
  return meetingStyle || templateStyle || "solid";
};

const renderDocumentSeparator = (style: DocumentSeparatorStyle): React.ReactNode => {
  return (
    <div
      className="h-[2px] w-full"
      style={getDocumentSeparatorStyle(style, DOCUMENT_SEPARATOR_COLOR)}
    />
  );
};

export const MeetingPaper: React.FC<MeetingPaperProps> = ({
  meeting,
  template,
  zoomLevel = 1,
  className = "",
  pageMode = "single",
  headerText,
  footerText,
  showGeneratedBadge = false,
  paginationMode = "flow",
  titleAtomic = true,
}) => {
  const typedMeeting = meeting as MeetingPaperModel;

  const measurementRulerRef = React.useRef<HTMLDivElement | null>(null);
  const measurementMetaRef = React.useRef<HTMLDivElement | null>(null);
  const scaleContainerRef = React.useRef<HTMLDivElement | null>(null);
  const measurementItemRefs = React.useRef<
    Record<string, HTMLDivElement | null>
  >({});
  const measurementHeadingRefs = React.useRef<
    Record<string, HTMLHeadingElement | null>
  >({});

  const [layoutState, setLayoutState] = React.useState<LayoutState>({
    itemHeightsMm: {},
    headingHeightsMm: {},
    entryHeightsMm: {},
    firstPageMetaHeightMm: null,
    passCount: 0,
    isStable: false,
  });
  const [fontReadyTick, setFontReadyTick] = React.useState(0);
  const [scaledBoundaryHeightPx, setScaledBoundaryHeightPx] = React.useState<
    number | null
  >(null);

  const storedUserName = React.useMemo((): string => {
    const userInfo = readUserInfo<{ name?: string }>();
    if (typeof userInfo?.name === "string") {
      return userInfo.name;
    }
    return "";
  }, []);

  const authorName = typedMeeting.author || storedUserName || "주인국";

  const participantsList = React.useMemo((): string[] => {
    if (typedMeeting.participants) {
      return typedMeeting.participants;
    }

    if (typedMeeting.transcript && typedMeeting.transcript.length > 0) {
      const speakers = new Set(
        typedMeeting.transcript.map((segment) =>
          segment.speaker === "user" ? authorName : segment.speaker,
        ),
      );
      if (speakers.size < 2) {
        return [authorName, "SPEAKER_01(미상)", "SPEAKER_02(미상)"];
      }
      return Array.from(speakers);
    }

    return [authorName, "김철수", "이영희", "박지민"];
  }, [typedMeeting.participants, typedMeeting.transcript, authorName]);

  const meetingDate = React.useMemo((): string => {
    const parsed = new Date(meeting.date);
    if (Number.isNaN(parsed.getTime())) {
      return String(meeting.date);
    }

    return parsed.toLocaleDateString("ko-KR", {
      year: "numeric",
      month: "long",
      day: "numeric",
    });
  }, [meeting.date]);

  const customFieldMap = React.useMemo((): Record<string, string> => {
    const source = typedMeeting.customFields ?? {};
    const result: Record<string, string> = {};

    for (const [key, value] of Object.entries(source)) {
      result[key] = typeof value === "string" ? value : "";
    }

    return result;
  }, [typedMeeting.customFields]);

  const orderedSectionKeys = React.useMemo(() => {
    return resolveSectionOrder({
      sectionOrders: typedMeeting.sectionOrders,
      visibleSectionKeys: resolveVisibleBaseSectionKeys(template),
      customFieldKeys: Object.keys(customFieldMap),
    });
  }, [typedMeeting.sectionOrders, template, customFieldMap]);

  const decisionItems = React.useMemo(() => {
    const decisions = typedMeeting.decisions ?? [];
    const seen = new Map<string, number>();

    return decisions.map((decision) => {
      const normalized = decision.trim() || "__empty__";
      const nextCount = (seen.get(normalized) ?? 0) + 1;
      seen.set(normalized, nextCount);

      return {
        key: `decision-${normalized}-${nextCount}`,
        value: decision,
      };
    });
  }, [typedMeeting.decisions]);

  const logoUrl =
    getMediaUrl(typedMeeting.logoFileUrl) || getMediaUrl(template?.logoUrl);

  const logoPositionRaw = typedMeeting.logoPosition || template?.logoPosition;
  const logoPosition = logoPositionRaw
    ? normalizeLogoPosition(logoPositionRaw)
    : "top-left";
  const companyHeaderCenterText =
    typedMeeting.companyHeaderCenterText || template?.companyHeaderCenterText || "";
  const documentSeparatorStyle = resolveDocumentSeparatorStyle(
    typedMeeting.documentSeparatorStyle,
    template?.documentSeparatorStyle,
  );

  const shouldRenderLogoOnPage = React.useCallback(
    (pageIndex: number): boolean => {
      if (!logoUrl) {
        return false;
      }
      if (!logoPositionRaw) {
        return pageIndex === 0;
      }
      return true;
    },
    [logoUrl, logoPositionRaw],
  );

  const shouldUseMeasuredLayout =
    pageMode === "a4-paged" && paginationMode === "flow";

  const maxCharsPerParagraph = shouldUseMeasuredLayout
    ? MAX_SINGLE_PARAGRAPH_CHARS
    : 10_000;

  const flowSections = React.useMemo<FlowSection[]>(() => {
    const sections: FlowSection[] = [];

    orderedSectionKeys.forEach((sectionKey) => {
      if (isMinutesBaseSectionKey(sectionKey)) {
        if (sectionKey === "participants") {
          const participantText = participantsList
            .map((name) => name.trim())
            .filter(Boolean)
            .join(", ");

          if (participantText) {
            sections.push({
              sectionKey,
              headingLabel: getMinutesSectionLabel(sectionKey),
              items: [
                {
                  id: "participants-inline",
                  kind: "participant" as const,
                  text: participantText,
                  estimatedHeightMm: estimateTextHeightMm(
                    participantText,
                    62,
                    5.2,
                    8,
                    36,
                  ),
                },
              ],
            });
          }
          return;
        }

        if (sectionKey === "meetingOverview") {
          const paragraphs = splitTextToParagraphs(
            typedMeeting.meetingOverview || "",
            maxCharsPerParagraph,
          );
          const items = paragraphs.map((paragraph, index) => ({
            id: `meeting-overview-${index}`,
            kind: "paragraph" as const,
            text: paragraph,
            estimatedHeightMm: estimateTextHeightMm(
              paragraph,
              PARAGRAPH_CHARS_PER_LINE,
              5.4,
              10,
              42,
            ),
          }));

          if (items.length > 0) {
            sections.push({
              sectionKey,
              headingLabel: getMinutesSectionLabel(sectionKey),
              items,
            });
          }
          return;
        }

        if (sectionKey === "summary") {
          const paragraphs = splitTextToParagraphs(
            typedMeeting.summary || "",
            maxCharsPerParagraph,
          );
          const items = paragraphs.map((paragraph, index) => ({
            id: `summary-${index}`,
            kind: "paragraph" as const,
            text: paragraph,
            estimatedHeightMm: estimateTextHeightMm(
              paragraph,
              SUMMARY_CHARS_PER_LINE,
              5.8,
              12,
              64,
            ),
          }));

          if (items.length > 0) {
            sections.push({
              sectionKey,
              headingLabel: getMinutesSectionLabel(sectionKey),
              items,
            });
          }
          return;
        }

        if (sectionKey === "meetingContent") {
          const paragraphs = splitTextToParagraphs(
            typedMeeting.meetingContent || "",
            maxCharsPerParagraph,
          );
          const items = paragraphs.map((paragraph, index) => ({
            id: `meeting-content-${index}`,
            kind: "paragraph" as const,
            text: paragraph,
            estimatedHeightMm: estimateTextHeightMm(
              paragraph,
              PARAGRAPH_CHARS_PER_LINE,
              5.5,
              10,
              44,
            ),
          }));

          if (items.length > 0) {
            sections.push({
              sectionKey,
              headingLabel: getMinutesSectionLabel(sectionKey),
              items,
            });
          }
          return;
        }

        if (sectionKey === "remarks") {
          const paragraphs = splitTextToParagraphs(
            typedMeeting.remarks || "",
            maxCharsPerParagraph,
          );
          const items = paragraphs.map((paragraph, index) => ({
            id: `remarks-${index}`,
            kind: "paragraph" as const,
            text: paragraph,
            estimatedHeightMm: estimateTextHeightMm(
              paragraph,
              PARAGRAPH_CHARS_PER_LINE,
              5.5,
              10,
              44,
            ),
          }));

          if (items.length > 0) {
            sections.push({
              sectionKey,
              headingLabel: getMinutesSectionLabel(sectionKey),
              items,
            });
          }
          return;
        }

        if (sectionKey === "decisions") {
          const items = decisionItems
            .map((decision, index) => ({
              id: `decision-item-${index}`,
              kind: "decision" as const,
              text: decision.value,
              estimatedHeightMm: estimateTextHeightMm(
                decision.value,
                DECISION_CHARS_PER_LINE,
                5.5,
                9,
                32,
              ),
            }))
            .filter((item) => item.text?.trim());

          if (items.length > 0) {
            sections.push({
              sectionKey,
              headingLabel: getMinutesSectionLabel(sectionKey),
              items,
            });
          }
          return;
        }

        if (sectionKey === "schedules") {
          const schedules = typedMeeting.schedules || [];
          const items = schedules
            .map((schedule, index) => ({
              id: `schedule-item-${index}`,
              kind: "schedule" as const,
              schedule,
              estimatedHeightMm: 23,
            }))
            .filter((item) => Boolean(item.schedule?.name?.trim()));

          if (items.length > 0) {
            sections.push({
              sectionKey,
              headingLabel: getMinutesSectionLabel(sectionKey),
              items,
            });
          }
        }
        return;
      }

      const customValue = customFieldMap[sectionKey] || "";
      const paragraphs = splitTextToParagraphs(
        customValue,
        maxCharsPerParagraph,
      );
      const items = paragraphs.map((paragraph, index) => ({
        id: `custom-${sectionKey}-${index}`,
        kind: "paragraph" as const,
        text: paragraph,
        estimatedHeightMm: estimateTextHeightMm(
          paragraph,
          PARAGRAPH_CHARS_PER_LINE,
          5.5,
          10,
          48,
        ),
      }));

      if (items.length > 0) {
        sections.push({
          sectionKey,
          headingLabel: sectionKey,
          items,
        });
      }
    });

    return sections;
  }, [
    orderedSectionKeys,
    participantsList,
    typedMeeting.meetingOverview,
    typedMeeting.summary,
    typedMeeting.meetingContent,
    typedMeeting.remarks,
    typedMeeting.schedules,
    decisionItems,
    customFieldMap,
    maxCharsPerParagraph,
  ]);

  const layoutResetKey = React.useMemo((): string => {
    const sectionSignature = flowSections
      .map((section) => {
        const itemSignature = section.items
          .map((item) => {
            if (item.kind === "schedule" && item.schedule) {
              return `${item.id}:${item.kind}:${item.schedule.name}:${item.schedule.dueAt || ""}:${item.schedule.assignee || ""}`;
            }
            return `${item.id}:${item.kind}:${item.text || ""}:${item.estimatedHeightMm}`;
          })
          .join("~");

        return `${section.sectionKey}:${section.headingLabel}:${itemSignature}`;
      })
      .join("||");

    return [
      shouldUseMeasuredLayout ? "flow" : "legacy",
      titleAtomic ? "atomic" : "non-atomic",
      meeting.title || "",
      meetingDate,
      typedMeeting.departmentName || "",
      companyHeaderCenterText,
      documentSeparatorStyle,
      authorName,
      sectionSignature,
    ].join("::");
  }, [
    flowSections,
    shouldUseMeasuredLayout,
    titleAtomic,
    meeting.title,
    meetingDate,
    typedMeeting.departmentName,
    companyHeaderCenterText,
    documentSeparatorStyle,
    authorName,
  ]);

  const lastLayoutResetKeyRef = React.useRef("");

  React.useEffect(() => {
    if (lastLayoutResetKeyRef.current === layoutResetKey) {
      return;
    }

    lastLayoutResetKeyRef.current = layoutResetKey;
    measurementItemRefs.current = {};
    measurementHeadingRefs.current = {};
    setLayoutState({
      itemHeightsMm: {},
      headingHeightsMm: {},
      entryHeightsMm: {},
      firstPageMetaHeightMm: null,
      passCount: 0,
      isStable: !shouldUseMeasuredLayout,
    });
  }, [layoutResetKey, shouldUseMeasuredLayout]);

  React.useEffect(() => {
    if (!shouldUseMeasuredLayout || typeof document === "undefined") {
      return;
    }

    let cancelled = false;

    const run = async (): Promise<void> => {
      const fonts = document.fonts;
      if (fonts && "ready" in fonts) {
        await fonts.ready;
      }

      if (!cancelled) {
        setFontReadyTick((prev) => prev + 1);
      }
    };

    run().catch(() => {
      if (!cancelled) {
        setFontReadyTick((prev) => prev + 1);
      }
    });

    return () => {
      cancelled = true;
    };
  }, [shouldUseMeasuredLayout, layoutResetKey]);

  React.useLayoutEffect(() => {
    if (!shouldUseMeasuredLayout) {
      return;
    }

    if (layoutState.isStable || layoutState.passCount >= MAX_LAYOUT_PASSES) {
      return;
    }

    const rulerNode = measurementRulerRef.current;
    if (!rulerNode) {
      return;
    }

    const rulerWidthPx = rulerNode.getBoundingClientRect().width;
    if (rulerWidthPx <= 0) {
      return;
    }

    const pxPerMm = rulerWidthPx / 100;
    const nextItemHeightsMm: Record<string, number> = {};
    const nextHeadingHeightsMm: Record<string, number> = {};
    const nextEntryHeightsMm: Record<string, number> = {};

    flowSections.forEach((section) => {
      const headingNode = measurementHeadingRefs.current[section.sectionKey];
      if (headingNode) {
        nextHeadingHeightsMm[section.sectionKey] = roundMm(
          headingNode.getBoundingClientRect().height / pxPerMm,
        );
      }

      section.items.forEach((item) => {
        const node = measurementItemRefs.current[item.id];
        if (!node) {
          return;
        }

        nextItemHeightsMm[item.id] = roundMm(
          node.getBoundingClientRect().height / pxPerMm,
        );
      });
    });

    const measuredMetaHeightMm = roundMm(
      (measurementMetaRef.current?.getBoundingClientRect().height || 0) /
        pxPerMm,
    );
    const measuredMetaReserveMm =
      measuredMetaHeightMm + FIRST_PAGE_META_VERTICAL_SPACING_MM;
    const renderedFirstPageNode = scaleContainerRef.current?.querySelector<HTMLElement>(
      '[data-testid="meeting-paper-page-1"]',
    );
    const renderedFirstSectionNode =
      renderedFirstPageNode?.querySelector<HTMLElement>(
        '[data-testid^="meeting-paper-section-"]',
      );
    const renderedMetaHeightMm =
      renderedFirstPageNode && renderedFirstSectionNode
        ? (() => {
            const pageRect = renderedFirstPageNode.getBoundingClientRect();
            const sectionRect = renderedFirstSectionNode.getBoundingClientRect();
            const pagePxPerMm = pageRect.height / PAGE_HEIGHT_MM;
            if (pagePxPerMm <= 0) {
              return 0;
            }
            return roundMm((sectionRect.top - pageRect.top) / pagePxPerMm - MARGIN_TOP_MM);
          })()
        : 0;
    const nextFirstPageMetaHeightMm = titleAtomic
      ? Math.max(measuredMetaReserveMm, renderedMetaHeightMm)
      : 0;

    scaleContainerRef.current
      ?.querySelectorAll<HTMLElement>("[data-flow-entry-key]")
      .forEach((entryNode) => {
        const measureKey = entryNode.dataset.flowEntryKey;
        const pageNode = entryNode.closest<HTMLElement>(
          '[data-testid^="meeting-paper-page-"]',
        );
        if (!measureKey || !pageNode) {
          return;
        }

        const pageRect = pageNode.getBoundingClientRect();
        const pagePxPerMm = pageRect.height / PAGE_HEIGHT_MM;
        if (pagePxPerMm <= 0) {
          return;
        }

        nextEntryHeightsMm[measureKey] = roundMm(
          entryNode.getBoundingClientRect().height / pagePxPerMm,
        );
      });

    if (Object.keys(nextItemHeightsMm).length === 0) {
      return;
    }

    let hasDiff = false;

    flowSections.some((section) => {
      return section.items.some((item) => {
        const prevHeight =
          layoutState.itemHeightsMm[item.id] ?? item.estimatedHeightMm;
        const nextHeight = nextItemHeightsMm[item.id] ?? item.estimatedHeightMm;
        if (Math.abs(prevHeight - nextHeight) > MM_EPSILON) {
          hasDiff = true;
          return true;
        }
        return false;
      });
    });

    if (!hasDiff) {
      hasDiff = flowSections.some((section) => {
        const prevHeading =
          layoutState.headingHeightsMm[section.sectionKey] ??
          SECTION_HEADING_HEIGHT_MM;
        const nextHeading =
          nextHeadingHeightsMm[section.sectionKey] ?? SECTION_HEADING_HEIGHT_MM;
        return Math.abs(prevHeading - nextHeading) > MM_EPSILON;
      });
    }

    if (!hasDiff) {
      hasDiff = Object.entries(nextEntryHeightsMm).some(([key, nextHeight]) => {
        const prevHeight = layoutState.entryHeightsMm[key];
        return (
          prevHeight === undefined ||
          Math.abs(prevHeight - nextHeight) > MM_EPSILON
        );
      });
    }

    if (!hasDiff) {
      const prevMeta =
        layoutState.firstPageMetaHeightMm ?? FIRST_PAGE_META_RESERVED_MM;
      hasDiff = Math.abs(prevMeta - nextFirstPageMetaHeightMm) > MM_EPSILON;
    }

    if (!hasDiff) {
      setLayoutState((prev) => {
        if (prev.isStable) {
          return prev;
        }
        return {
          ...prev,
          isStable: true,
        };
      });
      return;
    }

    setLayoutState((prev) => {
      const nextPassCount = prev.passCount + 1;
      return {
        itemHeightsMm: nextItemHeightsMm,
        headingHeightsMm: nextHeadingHeightsMm,
        entryHeightsMm: nextEntryHeightsMm,
        firstPageMetaHeightMm: nextFirstPageMetaHeightMm,
        passCount: nextPassCount,
        isStable: nextPassCount >= MAX_LAYOUT_PASSES,
      };
    });
  }, [
    shouldUseMeasuredLayout,
    flowSections,
    titleAtomic,
    layoutState.isStable,
    layoutState.passCount,
    layoutState.itemHeightsMm,
    layoutState.headingHeightsMm,
    layoutState.entryHeightsMm,
    layoutState.firstPageMetaHeightMm,
    fontReadyTick,
  ]);

  const pages = React.useMemo<FlowPage[]>(() => {
    const isPaged = pageMode === "a4-paged";
    const resolvedMetaReserveMm = titleAtomic
      ? Math.max(
          30,
          layoutState.firstPageMetaHeightMm ?? FIRST_PAGE_META_RESERVED_MM,
        )
      : 0;

    const firstPageCapacity =
      isPaged && paginationMode === "flow"
        ? Math.max(48, CONTENT_HEIGHT_MM - resolvedMetaReserveMm)
        : 10_000;
    const nextPageCapacity =
      isPaged && paginationMode === "flow" ? CONTENT_HEIGHT_MM : 10_000;

    const createPage = (index: number, capacityMm: number): FlowPage => ({
      index,
      capacityMm,
      usedMm: 0,
      entries: [],
    });

    const result: FlowPage[] = [createPage(0, firstPageCapacity)];
    let currentPage = result[0];

    flowSections.forEach((section) => {
      let renderedAnyItemInSection = false;

      section.items.forEach((item) => {
        let placed = false;

        while (!placed) {
          const showHeading = !renderedAnyItemInSection;
          const measureKey = buildEntryMeasureKey(
            section.sectionKey,
            item.id,
            showHeading,
          );
          const measuredEntryHeight = layoutState.entryHeightsMm[measureKey];
          const headingHeight = showHeading
            ? (layoutState.headingHeightsMm[section.sectionKey] ??
              SECTION_HEADING_HEIGHT_MM)
            : 0;
          const itemHeight =
            layoutState.itemHeightsMm[item.id] ?? item.estimatedHeightMm;
          const entryContentHeight =
            measuredEntryHeight ?? headingHeight + itemHeight;
          let leadingGap =
            currentPage.entries.length > 0 ? SECTION_ITEM_GAP_MM : 0;
          let neededHeight = leadingGap + entryContentHeight;

          if (
            currentPage.entries.length > 0 &&
            currentPage.usedMm + neededHeight > currentPage.capacityMm
          ) {
            const fillRatio = currentPage.usedMm / currentPage.capacityMm;
            if (fillRatio < MIN_FILL_THRESHOLD && leadingGap > 0) {
              const neededWithoutGap = entryContentHeight;
              if (
                currentPage.usedMm + neededWithoutGap <=
                currentPage.capacityMm
              ) {
                leadingGap = 0;
                neededHeight = neededWithoutGap;
              }
            }
          }

          // Never exceed page capacity for normal placement.
          if (
            pageMode === "a4-paged" &&
            currentPage.entries.length > 0 &&
            currentPage.usedMm + neededHeight > currentPage.capacityMm
          ) {
            currentPage = createPage(result.length, nextPageCapacity);
            result.push(currentPage);
            continue;
          }

          currentPage.entries.push({
            id: `${section.sectionKey}-${item.id}-${currentPage.entries.length}`,
            measureKey: buildEntryMeasureKey(
              section.sectionKey,
              item.id,
              showHeading,
            ),
            sectionKey: section.sectionKey,
            headingLabel: section.headingLabel,
            showHeading,
            item,
          });

          if (
            pageMode === "a4-paged" &&
            currentPage.usedMm + neededHeight > currentPage.capacityMm
          ) {
            currentPage.usedMm = currentPage.capacityMm;
          } else {
            currentPage.usedMm += neededHeight;
          }

          renderedAnyItemInSection = true;
          placed = true;
        }
      });
    });

    return result;
  }, [
    flowSections,
    pageMode,
    paginationMode,
    titleAtomic,
    layoutState.itemHeightsMm,
    layoutState.headingHeightsMm,
    layoutState.entryHeightsMm,
    layoutState.firstPageMetaHeightMm,
  ]);

  const headerValue = headerText?.trim() || "";
  const footerValue = footerText?.trim() || "";

  const renderFlowItem = (item: FlowItem): React.ReactNode => {
    if (item.kind === "participant") {
      return (
        <p
          className="text-[15px] text-gray-700 leading-relaxed pl-3 border-l-2 border-brand-50"
          style={{ overflowWrap: "anywhere", wordBreak: "keep-all" }}
        >
          {item.text}
        </p>
      );
    }

    if (item.kind === "decision") {
      return (
        <p
          className="flex gap-3 text-[15px] text-gray-800 leading-relaxed pl-3"
          style={{ overflowWrap: "anywhere", wordBreak: "keep-all" }}
        >
          <span className="text-brand-500 font-bold">•</span>
          <span>{item.text}</span>
        </p>
      );
    }

    if (item.kind === "schedule" && item.schedule) {
      return (
        <div className="rounded-xl border border-gray-200 bg-white px-4 py-3 shadow-sm">
          <p
            className="text-[14px] font-bold text-gray-900 leading-snug"
            style={{ overflowWrap: "anywhere", wordBreak: "keep-all" }}
          >
            {item.schedule.name}
          </p>
          <div className="mt-2 flex flex-wrap gap-2">
            {item.schedule.dueAt ? (
              <span className="text-[11px] bg-gray-50 border border-gray-100 px-2 py-1 rounded-lg text-gray-600">
                {item.schedule.dueAt}
              </span>
            ) : null}
            {item.schedule.assignee ? (
              <span className="text-[11px] bg-brand-50 border border-brand-100 px-2 py-1 rounded-lg text-brand-600 font-bold">
                {item.schedule.assignee}
              </span>
            ) : null}
          </div>
        </div>
      );
    }

    return (
      <p
        className="text-[15px] text-gray-700 leading-relaxed pl-3 border-l-2 border-brand-50 whitespace-pre-wrap"
        style={{ overflowWrap: "anywhere", wordBreak: "keep-all" }}
      >
        {item.text}
      </p>
    );
  };

  const renderFirstPageMeta = (withRef: boolean): React.ReactNode => {
    return (
      <div ref={withRef ? measurementMetaRef : undefined}>
        <div className="mb-8 text-center">
          {companyHeaderCenterText ? (
            <p
              className="mb-4 font-semibold text-gray-900"
              style={{
                fontSize: `${MEETING_LAYOUT_CONTRACT.typography.authorPx + 2}px`,
                overflowWrap: "anywhere",
                wordBreak: "keep-all",
              }}
            >
              {companyHeaderCenterText}
            </p>
          ) : null}
          <h2
            className="font-black text-gray-900 leading-tight tracking-tight"
            style={{
              overflowWrap: "anywhere",
              wordBreak: "keep-all",
              fontSize: `${MEETING_LAYOUT_CONTRACT.typography.titlePx}px`,
            }}
          >
            {meeting.title || "제목 없는 회의"}
          </h2>
        </div>

        <div className="mb-8 flex flex-col gap-4">
          <div className="flex justify-between items-end gap-8">
          <div className="flex flex-col gap-1">
            <span className="text-[10px] font-black text-gray-400 uppercase tracking-widest">
              회의 일시
            </span>
            <div className="text-[14px] font-bold text-gray-900">
              {meetingDate}
            </div>
          </div>
          <div className="flex flex-col gap-1 text-right">
            {typedMeeting.departmentName ? (
              <span className="text-[11px] font-black text-brand-500 mb-0.5">
                {typedMeeting.departmentName}
              </span>
            ) : null}
            <div className="flex flex-col gap-0.5">
              <span className="text-[10px] font-black text-gray-400 uppercase tracking-widest block">
                작성자
              </span>
              <span
                className="font-black text-gray-900"
                style={{
                  fontSize: `${MEETING_LAYOUT_CONTRACT.typography.authorPx}px`,
                }}
              >
                {authorName}
              </span>
            </div>
          </div>
          </div>
          {renderDocumentSeparator(documentSeparatorStyle)}
        </div>
      </div>
    );
  };

  const measureItemRef = React.useCallback((itemId: string) => {
    return (node: HTMLDivElement | null): void => {
      measurementItemRefs.current[itemId] = node;
    };
  }, []);

  const measureHeadingRef = React.useCallback((sectionKey: string) => {
    return (node: HTMLHeadingElement | null): void => {
      measurementHeadingRefs.current[sectionKey] = node;
    };
  }, []);

  const scaledPageWidthMm = PAGE_WIDTH_MM * zoomLevel;
  const scaledBoundaryStyle: React.CSSProperties = {
    width: `${scaledPageWidthMm}mm`,
    minWidth: `${scaledPageWidthMm}mm`,
    height: scaledBoundaryHeightPx ? `${scaledBoundaryHeightPx}px` : undefined,
    minHeight: scaledBoundaryHeightPx
      ? `${scaledBoundaryHeightPx}px`
      : undefined,
    contain: "layout paint size",
    overflow: "clip",
    overflowClipMargin: "24px",
  };

  React.useLayoutEffect(() => {
    const node = scaleContainerRef.current;
    if (!node) {
      return;
    }

    let frameId = 0;

    const updateScaledHeight = (): void => {
      const pageNodes = Array.from(
        node.querySelectorAll<HTMLElement>(
          '[data-testid^="meeting-paper-page-"]',
        ),
      );

      if (pageNodes.length === 0) {
        const fallbackHeight = node.getBoundingClientRect().height;
        setScaledBoundaryHeightPx((prev) => {
          if (prev !== null && Math.abs(prev - fallbackHeight) < 0.5) {
            return prev;
          }
          return fallbackHeight;
        });
        return;
      }

      const firstRect = pageNodes[0].getBoundingClientRect();
      const lastRect = pageNodes[pageNodes.length - 1].getBoundingClientRect();
      const nextHeight = lastRect.bottom - firstRect.top;

      setScaledBoundaryHeightPx((prev) => {
        if (prev !== null && Math.abs(prev - nextHeight) < 0.5) {
          return prev;
        }
        return nextHeight;
      });
    };

    const scheduleUpdate = (): void => {
      cancelAnimationFrame(frameId);
      frameId = requestAnimationFrame(() => {
        updateScaledHeight();
      });
    };

    scheduleUpdate();

    const resizeObserver = new ResizeObserver(() => {
      scheduleUpdate();
    });

    resizeObserver.observe(node);
    Array.from(
      node.querySelectorAll<HTMLElement>(
        '[data-testid^="meeting-paper-page-"]',
      ),
    ).forEach((pageNode) => {
      resizeObserver.observe(pageNode);
    });

    window.addEventListener("resize", scheduleUpdate);

    return () => {
      cancelAnimationFrame(frameId);
      resizeObserver.disconnect();
      window.removeEventListener("resize", scheduleUpdate);
    };
  }, [zoomLevel, pages, fontReadyTick, layoutState.passCount]);

  return (
    <div
      className="relative shrink-0 mx-auto"
      data-testid="meeting-paper-scale-boundary"
      style={scaledBoundaryStyle}
    >
      <div className="absolute inset-x-0 top-0 flex justify-center">
        <div
          ref={scaleContainerRef}
          className="origin-top shrink-0 inline-block"
          data-testid="meeting-paper-scale-container"
          style={getZoomStyle(zoomLevel)}
        >
          <div
            className="flex flex-col"
            data-testid="meeting-paper-pages"
            style={{ rowGap: `${PAGE_GAP_MM}mm` }}
          >
            {pages.map((page, pageIndex) => {
              const isFirstPage = pageIndex === 0;
              const isTopLogo = logoPosition.startsWith("top-");
              const isCenterLogo = logoPosition.endsWith("center");
              const isRightLogo = logoPosition.endsWith("right");

              const safeStartMm = MARGIN_LEFT_MM;
              const safeWidthMm =
                PAGE_WIDTH_MM - MARGIN_LEFT_MM - MARGIN_RIGHT_MM;
              const logoLeftMm = isCenterLogo
                ? safeStartMm + safeWidthMm / 2 - LOGO_WIDTH_MM / 2
                : isRightLogo
                  ? safeStartMm + safeWidthMm - LOGO_WIDTH_MM
                  : safeStartMm;
              const logoTopMm = Math.max(
                0,
                (MARGIN_TOP_MM - LOGO_HEIGHT_MM) / 2,
              );
              const logoBottomMm =
                PAGE_HEIGHT_MM -
                MARGIN_BOTTOM_MM +
                Math.max(0, (MARGIN_BOTTOM_MM - LOGO_HEIGHT_MM) / 2);

              return (
                <div
                  key={`page-${pageIndex}`}
                  data-testid={`meeting-paper-page-${pageIndex + 1}`}
                  className={`bg-white shadow-2xl relative overflow-hidden origin-top mx-auto ${className}`}
                  style={{
                    width: `${PAGE_WIDTH_MM}mm`,
                    minHeight: `${PAGE_HEIGHT_MM}mm`,
                  }}
                >
                  {shouldRenderLogoOnPage(pageIndex) ? (
                    <img
                      src={logoUrl || ""}
                      alt="Logo"
                      className="absolute object-contain opacity-90"
                      style={{
                        width: `${LOGO_WIDTH_MM}mm`,
                        height: `${LOGO_HEIGHT_MM}mm`,
                        left: `${logoLeftMm}mm`,
                        top: isTopLogo ? `${logoTopMm}mm` : `${logoBottomMm}mm`,
                      }}
                    />
                  ) : null}

                  {headerValue ? (
                    <div
                      className="absolute left-0 right-0 text-center text-[10px] font-bold text-gray-500 tracking-wide uppercase"
                      style={{ top: "1.5mm" }}
                    >
                      {headerValue}
                    </div>
                  ) : null}

                  {footerValue ? (
                    <div
                      className="absolute left-0 right-0 text-center text-[10px] font-bold text-gray-500 tracking-wide uppercase"
                      style={{ bottom: "1.5mm" }}
                    >
                      {footerValue}
                    </div>
                  ) : null}

                  {showGeneratedBadge && template?.name ? (
                    <div
                      className="absolute text-[10px] font-bold text-gray-400 uppercase tracking-[0.2em]"
                      style={{ right: `${MARGIN_RIGHT_MM}mm`, bottom: "1.8mm" }}
                    >
                      {template.name}
                    </div>
                  ) : null}

                  <div
                    className="absolute flex flex-col"
                    style={{
                      top: `${MARGIN_TOP_MM}mm`,
                      bottom: `${MARGIN_BOTTOM_MM}mm`,
                      left: `${MARGIN_LEFT_MM}mm`,
                      right: `${MARGIN_RIGHT_MM}mm`,
                    }}
                  >
                    {isFirstPage ? renderFirstPageMeta(false) : null}

                    <div className="flex-1 space-y-3">
                      {page.entries.map((entry) => (
                        <section
                          key={entry.id}
                          className="animate-enter"
                          data-flow-entry-key={entry.measureKey}
                          data-testid={`meeting-paper-section-${entry.sectionKey}`}
                        >
                          {entry.showHeading ? (
                            <h3 className="text-[16px] font-bold text-gray-900 pb-1 flex items-center gap-2">
                              <span className="w-1.5 h-4 bg-brand-500 rounded-full"></span>
                              {entry.headingLabel}
                            </h3>
                          ) : null}
                          {renderFlowItem(entry.item)}
                        </section>
                      ))}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </div>

      {shouldUseMeasuredLayout ? (
        <div
          aria-hidden="true"
          className="fixed pointer-events-none"
          style={{
            left: "-10000px",
            top: 0,
            width: `${CONTENT_WIDTH_MM}mm`,
            visibility: "hidden",
          }}
        >
          <div
            ref={measurementRulerRef}
            style={{ width: "100mm", height: "1px" }}
          />

          {titleAtomic ? renderFirstPageMeta(true) : null}

          <div className="space-y-3">
            {flowSections.map((section) => (
              <section key={`measure-${section.sectionKey}`}>
                <h3
                  ref={measureHeadingRef(section.sectionKey)}
                  className="text-[16px] font-bold text-gray-900 pb-1 flex items-center gap-2"
                >
                  <span className="w-1.5 h-4 bg-brand-500 rounded-full"></span>
                  {section.headingLabel}
                </h3>

                {section.items.map((item) => (
                  <div
                    key={`measure-item-${item.id}`}
                    ref={measureItemRef(item.id)}
                  >
                    {renderFlowItem(item)}
                  </div>
                ))}
              </section>
            ))}
          </div>
        </div>
      ) : null}
    </div>
  );
};
