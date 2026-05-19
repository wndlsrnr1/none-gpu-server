import { Meeting, LogoPosition } from "../types";
import { getMediaUrl } from "./mediaUrl";
import jsPDF from "jspdf";
import html2canvas from "html2canvas";
import {
  Document,
  Packer,
  Paragraph,
  TextRun,
  Table,
  TableRow,
  TableCell,
  WidthType,
  BorderStyle,
  AlignmentType,
  HeadingLevel,
  VerticalAlign,
  ImageRun,
  Header,
  Footer,
} from "docx";
import { readUserInfo } from "../auth/tokenStorage";

/**
 * Logo alignment configuration for DOCX
 * Supports 6 positions: top/bottom × left/center/right
 */
interface LogoAlignment {
  horizontal: "left" | "center" | "right";
  vertical: "top" | "bottom";
}

/**
 * Maps logoPosition to DOCX AlignmentType and vertical position
 * Supports 6 positions: top/bottom × left/center/right
 */
const getLogoAlignment = (logoPosition?: string): LogoAlignment => {
  const normalizedPosition = normalizeLogoPosition(logoPosition);

  switch (normalizedPosition) {
    case "top-left":
      return { horizontal: AlignmentType.LEFT, vertical: "top" };
    case "top-center":
      return { horizontal: AlignmentType.CENTER, vertical: "top" };
    case "top-right":
      return { horizontal: AlignmentType.RIGHT, vertical: "top" };
    case "bottom-left":
      return { horizontal: AlignmentType.LEFT, vertical: "bottom" };
    case "bottom-center":
      return { horizontal: AlignmentType.CENTER, vertical: "bottom" };
    case "bottom-right":
    default:
      return { horizontal: AlignmentType.RIGHT, vertical: "bottom" };
  }
};

const normalizeLogoPosition = (
  logoPosition?: string,
): LogoPosition | undefined => {
  if (!logoPosition) return undefined;

  const normalized = logoPosition
    .toLowerCase()
    .replace(/_/g, "-") as LogoPosition;
  const validPositions: LogoPosition[] = [
    "top-left",
    "top-center",
    "top-right",
    "bottom-left",
    "bottom-center",
    "bottom-right",
  ];

  return validPositions.includes(normalized) ? normalized : undefined;
};

const calculateLogoPosition = (
  position: LogoPosition | undefined,
  pageWidth: number,
  pageHeight: number,
  logoWidth: number = 50,
  logoHeight: number = 25,
  margin: number = 10,
): { x: number; y: number } => {
  const normalizedPosition = normalizeLogoPosition(position) || "top-right";

  switch (normalizedPosition) {
    case "top-left":
      return { x: margin, y: margin };
    case "top-center":
      return { x: (pageWidth - logoWidth) / 2, y: margin };
    case "top-right":
      return { x: pageWidth - logoWidth - margin, y: margin };
    case "bottom-left":
      return { x: margin, y: pageHeight - logoHeight - margin };
    case "bottom-center":
      return {
        x: (pageWidth - logoWidth) / 2,
        y: pageHeight - logoHeight - margin,
      };
    case "bottom-right":
      return {
        x: pageWidth - logoWidth - margin,
        y: pageHeight - logoHeight - margin,
      };
    default:
      return { x: pageWidth - logoWidth - margin, y: margin };
  }
};

const getAlignmentFromPosition = (position: LogoPosition | undefined) => {
  const normalizedPosition = normalizeLogoPosition(position);
  if (normalizedPosition?.includes("left")) return AlignmentType.LEFT;
  if (normalizedPosition?.includes("center")) return AlignmentType.CENTER;
  return AlignmentType.RIGHT;
};

const createLogoHeader = (
  logoBytes: Uint8Array | null,
  position: LogoPosition | undefined,
): Header => {
  if (!logoBytes) {
    return new Header({ children: [] });
  }

  return new Header({
    children: [
      new Paragraph({
        children: [
          new ImageRun({
            data: logoBytes,
            transformation: { width: 80, height: 40 },
          }),
        ],
        alignment: getAlignmentFromPosition(position),
      }),
    ],
  });
};

const createLogoFooter = (
  logoBytes: Uint8Array | null,
  position: LogoPosition | undefined,
): Footer => {
  if (!logoBytes) {
    return new Footer({ children: [] });
  }

  return new Footer({
    children: [
      new Paragraph({
        children: [
          new ImageRun({
            data: logoBytes,
            transformation: { width: 80, height: 40 },
          }),
        ],
        alignment: getAlignmentFromPosition(position),
      }),
    ],
  });
};

/**
 * Document Generator Service
 * Handles the logic for converting Meeting entities into downloadable file formats (Word/PDF).
 * Updated to match MeetingPaper.tsx UI exactly with all new API fields.
 */

const formatDate = (isoString: string | number | Date): string => {
  if (!isoString) return "정보 없음";
  const date = new Date(isoString);
  if (isNaN(date.getTime())) return "정보 없음";

  return date.toLocaleDateString("ko-KR", {
    year: "numeric",
    month: "long",
    day: "numeric",
  });
};

const getAuthorName = (meeting: Meeting): string => {
  if (meeting.author) {
    return meeting.author;
  }

  const userInfo = readUserInfo<{ name?: string }>();
  if (userInfo?.name) {
    return userInfo.name;
  }

  return "정보 없음";
};

const getSectionOrder = (meeting: Meeting): string[] => {
  const defaultSections = [
    "참석자",
    "회의 개요",
    "주요 요약",
    "결정 사항",
    "향후 일정",
  ];

  const customFieldNames = meeting.customFields
    ? Object.keys(meeting.customFields)
    : [];

  const allSections = [...defaultSections];
  customFieldNames.forEach((field) => {
    if (!allSections.includes(field)) {
      allSections.push(field);
    }
  });

  return allSections;
};

const fetchLogoAsBytes = async (
  url: string,
  timeoutMs: number = 10000,
): Promise<Uint8Array | null> => {
  if (!url) return null;

  try {
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), timeoutMs);

    const response = await fetch(url, {
      signal: controller.signal,
      mode: "cors",
    });

    clearTimeout(timeoutId);

    if (!response.ok) {
      console.warn(`Logo fetch failed with status: ${response.status}`);
      return null;
    }

    const arrayBuffer = await response.arrayBuffer();
    return new Uint8Array(arrayBuffer);
  } catch (error) {
    console.warn("Logo fetch error:", error);
    return null;
  }
};

const fetchLogoAsDataUrl = async (
  url: string,
  timeoutMs: number = 10000,
): Promise<string | null> => {
  if (!url) return null;

  try {
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), timeoutMs);

    const response = await fetch(url, {
      signal: controller.signal,
      mode: "cors",
    });

    clearTimeout(timeoutId);

    if (!response.ok) {
      console.warn(`Logo fetch failed with status: ${response.status}`);
      return null;
    }

    const blob = await response.blob();
    return await new Promise<string | null>((resolve) => {
      const reader = new FileReader();
      reader.onloadend = () => {
        if (typeof reader.result === "string") {
          resolve(reader.result);
          return;
        }
        resolve(null);
      };
      reader.onerror = () => resolve(null);
      reader.readAsDataURL(blob);
    });
  } catch (error) {
    console.warn("Logo fetch error:", error);
    return null;
  }
};

const normalizeCustomField = (value: any): string => {
  if (value === null || value === undefined) {
    return "정보 없음";
  }

  if (typeof value === "string") {
    return value || "정보 없음";
  }

  if (typeof value === "number") {
    return String(value);
  }

  if (typeof value === "boolean") {
    return value ? "예" : "아니오";
  }

  if (Array.isArray(value)) {
    return value.map((item) => normalizeCustomField(item)).join(", ");
  }

  if (typeof value === "object") {
    return JSON.stringify(value);
  }

  return "정보 없음";
};

const handleGenerationError = (error: Error, context: string): void => {
  console.error(`[DocumentGenerator] ${context}:`, error);
};

/**
 * Parse markdown text to Docx Paragraphs with extended support
 * Supported: Headers (# ## ###), Bold (**text**), Italic (*text*), Lists (- 1.), Code blocks
 * NOT supported: Tables, nested lists beyond 1 level, links, images
 */
const parseMarkdownToParagraphs = (text: string): Paragraph[] => {
  if (!text || text.trim().length === 0) {
    return [
      new Paragraph({
        children: [
          new TextRun({
            text: "정보 없음",
            size: 22,
            color: "9CA3AF",
            font: "Malgun Gothic",
          }),
        ],
        spacing: { before: 100, after: 100 },
      }),
    ];
  }

  const lines = text.split("\n");
  const paragraphs: Paragraph[] = [];
  let inCodeBlock = false;
  let codeBlockContent: string[] = [];

  for (let i = 0; i < lines.length; i++) {
    const line = lines[i];
    const trimmed = line.trim();

    if (trimmed.startsWith("```")) {
      if (inCodeBlock) {
        paragraphs.push(
          new Paragraph({
            children: [
              new TextRun({
                text: codeBlockContent.join("\n"),
                font: "Consolas",
                size: 20,
                color: "374151",
              }),
            ],
            shading: { fill: "F3F4F6" },
            spacing: { before: 100, after: 100 },
            indent: { left: 200 },
          }),
        );
        codeBlockContent = [];
        inCodeBlock = false;
      } else {
        inCodeBlock = true;
      }
      continue;
    }

    if (inCodeBlock) {
      codeBlockContent.push(line);
      continue;
    }

    if (trimmed.length === 0) {
      paragraphs.push(new Paragraph({ text: "", spacing: { after: 100 } }));
      continue;
    }

    if (trimmed.startsWith("# ") && !trimmed.startsWith("## ")) {
      paragraphs.push(
        new Paragraph({
          children: parseInlineMarkdown(trimmed.substring(2)),
          heading: HeadingLevel.HEADING_1,
          spacing: { before: 400, after: 200 },
        }),
      );
      continue;
    }

    if (trimmed.startsWith("## ")) {
      paragraphs.push(
        new Paragraph({
          children: parseInlineMarkdown(trimmed.substring(3)),
          heading: HeadingLevel.HEADING_2,
          spacing: { before: 300, after: 150 },
        }),
      );
      continue;
    }

    if (trimmed.startsWith("### ")) {
      paragraphs.push(
        new Paragraph({
          children: parseInlineMarkdown(trimmed.substring(4)),
          heading: HeadingLevel.HEADING_3,
          spacing: { before: 250, after: 100 },
        }),
      );
      continue;
    }

    if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
      const content = trimmed.substring(2);
      paragraphs.push(
        new Paragraph({
          children: parseInlineMarkdown(content),
          bullet: { level: 0 },
          spacing: { before: 50, after: 50 },
        }),
      );
      continue;
    }

    const orderedMatch = trimmed.match(/^(\d+)\.\s(.+)$/);
    if (orderedMatch) {
      paragraphs.push(
        new Paragraph({
          children: parseInlineMarkdown(orderedMatch[2]),
          numbering: {
            reference: "ordered-list",
            level: 0,
          },
          spacing: { before: 50, after: 50 },
        }),
      );
      continue;
    }

    paragraphs.push(
      new Paragraph({
        children: parseInlineMarkdown(trimmed),
        spacing: { before: 100, after: 100 },
      }),
    );
  }

  if (inCodeBlock && codeBlockContent.length > 0) {
    paragraphs.push(
      new Paragraph({
        children: [
          new TextRun({
            text: codeBlockContent.join("\n"),
            font: "Consolas",
            size: 20,
            color: "374151",
          }),
        ],
        shading: { fill: "F3F4F6" },
        spacing: { before: 100, after: 100 },
        indent: { left: 200 },
      }),
    );
  }

  return paragraphs;
};

const parseInlineMarkdown = (text: string): TextRun[] => {
  const runs: TextRun[] = [];
  const pattern = /(\*\*\*.*?\*\*\*|\*\*.*?\*\*|\*[^*]+\*)/g;
  let lastIndex = 0;
  let match;

  while ((match = pattern.exec(text)) !== null) {
    if (match.index > lastIndex) {
      runs.push(
        new TextRun({
          text: text.substring(lastIndex, match.index),
          size: 22,
          font: "Malgun Gothic",
        }),
      );
    }

    const matched = match[0];
    if (matched.startsWith("***") && matched.endsWith("***")) {
      runs.push(
        new TextRun({
          text: matched.slice(3, -3),
          bold: true,
          italics: true,
          size: 22,
          font: "Malgun Gothic",
        }),
      );
    } else if (matched.startsWith("**") && matched.endsWith("**")) {
      runs.push(
        new TextRun({
          text: matched.slice(2, -2),
          bold: true,
          size: 22,
          font: "Malgun Gothic",
        }),
      );
    } else if (matched.startsWith("*") && matched.endsWith("*")) {
      runs.push(
        new TextRun({
          text: matched.slice(1, -1),
          italics: true,
          size: 22,
          font: "Malgun Gothic",
        }),
      );
    }

    lastIndex = pattern.lastIndex;
  }

  if (lastIndex < text.length) {
    runs.push(
      new TextRun({
        text: text.substring(lastIndex),
        size: 22,
        font: "Malgun Gothic",
      }),
    );
  }

  if (runs.length === 0) {
    runs.push(
      new TextRun({
        text: text,
        size: 22,
        font: "Malgun Gothic",
      }),
    );
  }

  return runs;
};

const generateWordDocument = async (meeting: Meeting): Promise<Blob> => {
  const authorName = getAuthorName(meeting);
  const meetingDate = formatDate(meeting.meetingAt || meeting.date);
  const sections = getSectionOrder(meeting);

  const logoUrl = meeting.logoFileUrl
    ? getMediaUrl(meeting.logoFileUrl) || meeting.logoFileUrl
    : null;
  const logoBytes = logoUrl ? await fetchLogoAsBytes(logoUrl) : null;
  const isTopPosition = meeting.logoPosition?.includes("top");

  const children: (Paragraph | Table)[] = [];

  children.push(
    new Paragraph({
      alignment: AlignmentType.CENTER,
      spacing: { after: 400 },
      children: [
        new TextRun({
          text: meeting.title || "제목 없는 회의",
          size: 48,
          bold: true,
          color: "111827",
          font: "Malgun Gothic",
        }),
      ],
    }),
  );

  if (meeting.departmentName) {
    children.push(
      new Paragraph({
        alignment: AlignmentType.RIGHT,
        spacing: { after: 100 },
        children: [
          new TextRun({
            text: meeting.departmentName,
            size: 20,
            bold: true,
            color: "3B82F6",
            font: "Malgun Gothic",
          }),
        ],
      }),
    );
  }

  children.push(
    new Paragraph({
      spacing: { after: 200 },
      border: {
        bottom: { style: BorderStyle.SINGLE, size: 12, color: "111827" },
      },
      children: [
        new TextRun({
          text: meetingDate,
          size: 24,
          bold: true,
          color: "111827",
          font: "Malgun Gothic",
        }),
        new TextRun({
          text: "\t",
          size: 24,
        }),
        new TextRun({
          text: "작성자: ",
          size: 16,
          bold: true,
          color: "9CA3AF",
          font: "Malgun Gothic",
        }),
        new TextRun({
          text: authorName,
          size: 24,
          bold: true,
          color: "111827",
          font: "Malgun Gothic",
        }),
      ],
      tabStops: [{ type: "right", position: 9500 }],
    }),
  );

  children.push(new Paragraph({ spacing: { after: 400 } }));

  for (const sectionName of sections) {
    switch (sectionName) {
      case "참석자":
        children.push(createSectionTitle("참석자"));

        let participantsText = "정보 없음";
        if (meeting.participants && meeting.participants.length > 0) {
          participantsText = meeting.participants.join(", ");
        }

        children.push(
          new Paragraph({
            children: [
              new TextRun({
                text: participantsText,
                size: 22,
                color: "374151",
                font: "Malgun Gothic",
              }),
            ],
            spacing: { after: 400 },
            indent: { left: 100 },
          }),
        );
        break;

      case "회의 개요":
        children.push(createSectionTitle("회의 개요"));

        const overviewText = meeting.meetingOverview || "정보 없음";
        children.push(
          new Paragraph({
            children: [
              new TextRun({
                text: overviewText,
                size: 22,
                color: "374151",
                font: "Malgun Gothic",
              }),
            ],
            spacing: { after: 400 },
            indent: { left: 100 },
          }),
        );
        break;

      case "주요 요약":
        children.push(createSectionTitle("주요 요약"));
        children.push(...parseMarkdownToParagraphs(meeting.summary || ""));
        children.push(new Paragraph({ text: "", spacing: { after: 400 } }));
        break;

      case "결정 사항":
        children.push(createSectionTitle("결정 사항"));

        if (meeting.decisions && meeting.decisions.length > 0) {
          for (const decision of meeting.decisions) {
            children.push(
              new Paragraph({
                children: [
                  new TextRun({
                    text: "• ",
                    size: 22,
                    bold: true,
                    color: "3B82F6",
                    font: "Malgun Gothic",
                  }),
                  new TextRun({
                    text: decision,
                    size: 22,
                    color: "111827",
                    font: "Malgun Gothic",
                  }),
                ],
                spacing: { before: 50, after: 50 },
                indent: { left: 100 },
              }),
            );
          }
        } else {
          children.push(
            new Paragraph({
              children: [
                new TextRun({
                  text: "정보 없음",
                  size: 22,
                  color: "9CA3AF",
                  italics: true,
                  font: "Malgun Gothic",
                }),
              ],
              spacing: { after: 400 },
              indent: { left: 100 },
            }),
          );
        }

        children.push(new Paragraph({ text: "", spacing: { after: 400 } }));
        break;

      case "향후 일정":
        children.push(createSectionTitle("향후 일정"));

        if (meeting.schedules && meeting.schedules.length > 0) {
          for (const schedule of meeting.schedules) {
            const scheduleRunChildren: TextRun[] = [
              new TextRun({
                text: "[일정] ",
                size: 22,
                bold: true,
                color: "3B82F6",
                font: "Malgun Gothic",
              }),
              new TextRun({
                text: schedule.name,
                size: 22,
                bold: true,
                color: "1F2937",
                font: "Malgun Gothic",
              }),
            ];

            const metaParts: string[] = [];
            if (schedule.dueAt) {
              metaParts.push(`기한: ${schedule.dueAt}`);
            }
            if (schedule.assignee) {
              metaParts.push(`담당: ${schedule.assignee}`);
            }

            if (metaParts.length > 0) {
              scheduleRunChildren.push(
                new TextRun({
                  text: `  (${metaParts.join(" | ")})`,
                  size: 18,
                  color: "6B7280",
                  font: "Malgun Gothic",
                }),
              );
            }

            children.push(
              new Paragraph({
                children: scheduleRunChildren,
                spacing: { before: 100, after: 100 },
                indent: { left: 100 },
              }),
            );
          }
        } else {
          children.push(
            new Paragraph({
              children: [
                new TextRun({
                  text: "정보 없음",
                  size: 22,
                  color: "9CA3AF",
                  italics: true,
                  font: "Malgun Gothic",
                }),
              ],
              spacing: { after: 400 },
              indent: { left: 100 },
            }),
          );
        }

        children.push(new Paragraph({ spacing: { after: 400 } }));
        break;

      default:
        if (
          meeting.customFields &&
          meeting.customFields[sectionName] !== undefined
        ) {
          children.push(createSectionTitle(sectionName));

          const customValue = normalizeCustomField(
            meeting.customFields[sectionName],
          );
          children.push(
            new Paragraph({
              children: [
                new TextRun({
                  text: customValue,
                  size: 22,
                  color: "374151",
                  font: "Malgun Gothic",
                }),
              ],
              spacing: { after: 400 },
              indent: { left: 100 },
            }),
          );
        }
        break;
    }
  }

  children.push(new Paragraph({ text: "", spacing: { after: 600 } }));
  children.push(
    new Paragraph({
      children: [
        new TextRun({
          text: "Meeting Flow 자동 생성",
          size: 16,
          color: "9CA3AF",
          font: "Malgun Gothic",
        }),
        new TextRun({
          text: `\t${meeting.templateName || "회의록 보고서"}`,
          size: 16,
          color: "9CA3AF",
          font: "Malgun Gothic",
        }),
      ],
      tabStops: [{ type: "right", position: 9500 }],
      border: {
        top: { style: BorderStyle.SINGLE, size: 2, color: "E5E7EB" },
      },
      spacing: { before: 200 },
    }),
  );

  const header = isTopPosition
    ? createLogoHeader(logoBytes, meeting.logoPosition)
    : new Header({ children: [] });
  const footer = !isTopPosition
    ? createLogoFooter(logoBytes, meeting.logoPosition)
    : new Footer({ children: [] });

  const doc = new Document({
    sections: [
      {
        properties: {
          page: {
            margin: { top: 1440, right: 1440, bottom: 1440, left: 1440 },
          },
        },
        headers: {
          default: header,
        },
        footers: {
          default: footer,
        },
        children: children,
      },
    ],
  });

  return await Packer.toBlob(doc);
};

const createSectionTitle = (title: string): Paragraph => {
  return new Paragraph({
    children: [
      new TextRun({
        text: "▐  ",
        color: "3B82F6",
        size: 24,
        font: "Malgun Gothic",
      }),
      new TextRun({
        text: title,
        color: "111827",
        size: 28,
        bold: true,
        font: "Malgun Gothic",
      }),
    ],
    spacing: { before: 300, after: 200 },
  });
};

const generateMeetingHTML = (
  meeting: Meeting,
  logoBase64: string | null,
  includeLogo: boolean = true,
): string => {
  const authorName = getAuthorName(meeting);
  const meetingDate = formatDate(meeting.meetingAt || meeting.date);
  const sections = getSectionOrder(meeting);

  let sectionsHTML = "";

  for (const sectionName of sections) {
    switch (sectionName) {
      case "참석자": {
        let participantsText = "정보 없음";
        if (meeting.participants && meeting.participants.length > 0) {
          participantsText = meeting.participants.join(", ");
        }
        sectionsHTML += createPDFSection(
          "참석자",
          `<p>${participantsText}</p>`,
        );
        break;
      }

      case "회의 개요": {
        const overviewText = meeting.meetingOverview || "정보 없음";
        sectionsHTML += createPDFSection("회의 개요", `<p>${overviewText}</p>`);
        break;
      }

      case "주요 요약": {
        const summaryHTML = meeting.summary
          ? parseMarkdownToHTML(meeting.summary)
          : "<p>정보 없음</p>";
        sectionsHTML += createPDFSection("주요 요약", summaryHTML);
        break;
      }

      case "결정 사항": {
        let decisionsHTML = "";
        if (meeting.decisions && meeting.decisions.length > 0) {
          decisionsHTML =
            "<ul>" +
            meeting.decisions
              .map(
                (d) =>
                  `<li><span style="color: #3B82F6; font-weight: bold;">•</span> ${d}</li>`,
              )
              .join("") +
            "</ul>";
        } else {
          decisionsHTML =
            '<p style="color: #9CA3AF; font-style: italic;">정보 없음</p>';
        }
        sectionsHTML += createPDFSection("결정 사항", decisionsHTML);
        break;
      }

      case "향후 일정": {
        let schedulesHTML = "";
        if (meeting.schedules && meeting.schedules.length > 0) {
          schedulesHTML = meeting.schedules
            .map((s) => {
              const metaParts: string[] = [];
              if (s.dueAt) metaParts.push(`기한: ${s.dueAt}`);
              if (s.assignee) metaParts.push(`담당: ${s.assignee}`);
              const metaHtml =
                metaParts.length > 0
                  ? `<span style="color: #6B7280; font-size: 12px; margin-left: 8px;">| ${metaParts.join(" | ")}</span>`
                  : "";

              return `
              <div style="margin-bottom: 12px; padding: 12px; border: 1px solid #E5E7EB; background: #F9FAFB; border-radius: 4px;">
                <div style="font-size: 14px; font-weight: 700; color: #1F2937;">📅 ${s.name} ${metaHtml}</div>
              </div>
            `;
            })
            .join("");
        } else {
          schedulesHTML =
            '<p style="color: #9CA3AF; font-style: italic;">정보 없음</p>';
        }
        sectionsHTML += createPDFSection("향후 일정", schedulesHTML);
        break;
      }

      default: {
        if (
          meeting.customFields &&
          meeting.customFields[sectionName] !== undefined
        ) {
          const customValue = normalizeCustomField(
            meeting.customFields[sectionName],
          );
          sectionsHTML += createPDFSection(
            sectionName,
            `<p>${customValue}</p>`,
          );
        }
        break;
      }
    }
  }

  const getLogoPDFStyle = (position?: string): string => {
    const normalizedPosition = normalizeLogoPosition(position);
    // A4 용지 기준으로 상세 페이지의 40px에 해당하는 비율 적용
    // 210mm × 297mm A4, padding 25mm (약 94px @ 96dpi)
    // top-10 (40px) ≈ 10.6mm
    const offset = "10.6mm";

    switch (normalizedPosition) {
      case "top-left":
        return `top: ${offset}; left: ${offset};`;
      case "top-center":
        return `top: ${offset}; left: 50%; transform: translateX(-50%);`;
      case "top-right":
      default:
        return `top: ${offset}; right: ${offset};`;
      case "bottom-left":
        return `bottom: ${offset}; left: ${offset};`;
      case "bottom-center":
        return `bottom: ${offset}; left: 50%; transform: translateX(-50%);`;
      case "bottom-right":
        return `bottom: ${offset}; right: ${offset};`;
    }
  };

  const logoHTML =
    includeLogo && logoBase64
      ? `<div style="position: absolute; ${getLogoPDFStyle(meeting.logoPosition)}"><img src="${logoBase64}" style="height: 10.6mm; object-fit: contain; max-width: 50mm;" /></div>`
      : "";

  return `
    <!DOCTYPE html>
    <html>
    <head>
      <meta charset="UTF-8">
      <title>${meeting.title || "회의록"}</title>
      <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        
        body {
          font-family: 'Malgun Gothic', 'Apple SD Gothic Neo', sans-serif;
          line-height: 1.8;
          color: #111827;
          -webkit-font-smoothing: antialiased;
          background: white;
        }
        
        .container {
          width: 210mm;
          min-height: 297mm;
          padding: 25mm;
          padding-top: 30mm;
          margin: 0 auto;
          position: relative;
          background: white;
        }
        
        .top-border {
          position: absolute;
          top: 0;
          left: 0;
          right: 0;
          height: 6px;
          background: linear-gradient(to right, #111827, #374151, #111827);
        }
        
        .header {
          text-align: center;
          margin-bottom: 40px;
        }
        
        .title {
          font-size: 32px;
          font-weight: 900;
          color: #111827;
          line-height: 1.2;
          word-break: keep-all;
        }
        
        .meta-grid {
          display: flex;
          justify-content: space-between;
          align-items: flex-end;
          border-bottom: 2px solid #111827;
          padding-bottom: 16px;
          margin-bottom: 40px;
        }
        
        .meta-left {
          display: flex;
          flex-direction: column;
          gap: 4px;
        }
        
        .meta-label {
          font-size: 10px;
          font-weight: 800;
          color: #9CA3AF;
          text-transform: uppercase;
          letter-spacing: 0.1em;
        }
        
        .meta-value {
          font-size: 15px;
          font-weight: 700;
          color: #111827;
        }
        
        .meta-right {
          text-align: right;
          display: flex;
          flex-direction: column;
          gap: 4px;
        }
        
        .department {
          font-size: 11px;
          font-weight: 800;
          color: #3B82F6;
          margin-bottom: 2px;
        }
        
        .section {
          margin-bottom: 32px;
        }
        
        .section-title {
          font-size: 16px;
          font-weight: 700;
          color: #111827;
          margin-bottom: 12px;
          display: flex;
          align-items: center;
          gap: 8px;
        }
        
        .section-title::before {
          content: '';
          width: 6px;
          height: 16px;
          background: #3B82F6;
          border-radius: 3px;
        }
        
        .section-content {
          font-size: 15px;
          color: #374151;
          line-height: 1.8;
          padding-left: 14px;
          border-left: 2px solid #EFF6FF;
          white-space: pre-wrap;
          word-wrap: break-word;
        }
        
        .section-content p {
          margin-bottom: 8px;
        }
        
        .section-content ul {
          list-style: none;
          padding: 0;
        }
        
        .section-content li {
          margin-bottom: 8px;
          display: flex;
          gap: 12px;
          align-items: flex-start;
        }
        
        .section-content h1 {
          font-size: 20px;
          font-weight: 800;
          color: #111827;
          margin: 24px 0 12px;
        }
        
        .section-content h2 {
          font-size: 18px;
          font-weight: 700;
          color: #111827;
          margin: 20px 0 10px;
        }
        
        .section-content h3 {
          font-size: 16px;
          font-weight: 700;
          color: #111827;
          margin: 16px 0 8px;
        }
        
        .section-content strong {
          font-weight: 800;
          color: #111827;
        }
        
        .section-content em {
          font-style: italic;
        }
        
        .section-content code {
          font-family: 'Consolas', monospace;
          background: #F3F4F6;
          padding: 2px 6px;
          border-radius: 3px;
          font-size: 13px;
        }
        
        .footer {
          margin-top: 60px;
          padding-top: 24px;
          border-top: 1px solid #E5E7EB;
          display: flex;
          justify-content: space-between;
          align-items: center;
          font-size: 10px;
          color: #9CA3AF;
          font-weight: 700;
          text-transform: uppercase;
          letter-spacing: 0.2em;
        }
        
        .footer-left {
          display: flex;
          align-items: center;
          gap: 8px;
        }
        
        .footer-dot {
          width: 8px;
          height: 8px;
          border-radius: 50%;
          background: #3B82F6;
        }
      </style>
    </head>
    <body>
      <div class="container">
        <div class="top-border"></div>
        ${logoHTML}
        
        <div class="header">
          <h1 class="title">${meeting.title || "제목 없는 회의"}</h1>
        </div>
        
        <div class="meta-grid">
          <div class="meta-left">
            <span class="meta-label">회의 일시</span>
            <span class="meta-value">${meetingDate}</span>
          </div>
          <div class="meta-right">
            ${meeting.departmentName ? `<div class="department">${meeting.departmentName}</div>` : ""}
            <span class="meta-label">작성자</span>
            <span class="meta-value">${authorName}</span>
          </div>
        </div>
        
        ${sectionsHTML}
        
        <div class="footer">
          <div class="footer-left">
            <div class="footer-dot"></div>
            <span>Meeting Flow 자동 생성</span>
          </div>
          <span>${meeting.templateName || "회의록 보고서"}</span>
        </div>
      </div>
    </body>
    </html>
  `;
};

const createPDFSection = (title: string, content: string): string => {
  return `
    <div class="section">
      <h2 class="section-title">${title}</h2>
      <div class="section-content">
        ${content}
      </div>
    </div>
  `;
};

const parseMarkdownToHTML = (text: string): string => {
  if (!text) return "<p>정보 없음</p>";

  let html = "";
  const lines = text.split("\n");
  let inCodeBlock = false;
  let codeBlockContent: string[] = [];
  let inList = false;
  let listType: "ul" | "ol" | null = null;

  const closeList = () => {
    if (inList && listType) {
      html += `</${listType}>`;
      inList = false;
      listType = null;
    }
  };

  for (const line of lines) {
    const trimmed = line.trim();

    if (trimmed.startsWith("```")) {
      if (inCodeBlock) {
        html += `<pre style="background: #F3F4F6; padding: 12px; border-radius: 4px; overflow-x: auto; font-family: Consolas, monospace; font-size: 13px;"><code>${codeBlockContent.join("\n")}</code></pre>`;
        codeBlockContent = [];
        inCodeBlock = false;
      } else {
        closeList();
        inCodeBlock = true;
      }
      continue;
    }

    if (inCodeBlock) {
      codeBlockContent.push(line);
      continue;
    }

    if (trimmed.length === 0) {
      closeList();
      continue;
    }

    if (trimmed.startsWith("# ") && !trimmed.startsWith("## ")) {
      closeList();
      html += `<h1>${parseInlineMarkdownToHTML(trimmed.substring(2))}</h1>`;
      continue;
    }

    if (trimmed.startsWith("## ")) {
      closeList();
      html += `<h2>${parseInlineMarkdownToHTML(trimmed.substring(3))}</h2>`;
      continue;
    }

    if (trimmed.startsWith("### ")) {
      closeList();
      html += `<h3>${parseInlineMarkdownToHTML(trimmed.substring(4))}</h3>`;
      continue;
    }

    if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
      if (!inList || listType !== "ul") {
        closeList();
        html += "<ul>";
        inList = true;
        listType = "ul";
      }
      html += `<li>${parseInlineMarkdownToHTML(trimmed.substring(2))}</li>`;
      continue;
    }

    const orderedMatch = trimmed.match(/^(\d+)\.\s(.+)$/);
    if (orderedMatch) {
      if (!inList || listType !== "ol") {
        closeList();
        html += "<ol>";
        inList = true;
        listType = "ol";
      }
      html += `<li>${parseInlineMarkdownToHTML(orderedMatch[2])}</li>`;
      continue;
    }

    closeList();
    html += `<p>${parseInlineMarkdownToHTML(trimmed)}</p>`;
  }

  closeList();

  if (inCodeBlock && codeBlockContent.length > 0) {
    html += `<pre style="background: #F3F4F6; padding: 12px; border-radius: 4px; overflow-x: auto;"><code>${codeBlockContent.join("\n")}</code></pre>`;
  }

  return html;
};

const parseInlineMarkdownToHTML = (text: string): string => {
  let html = text
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");

  html = html.replace(/\*\*\*(.+?)\*\*\*/g, "<strong><em>$1</em></strong>");
  html = html.replace(/\*\*(.+?)\*\*/g, "<strong>$1</strong>");
  html = html.replace(/\*(.+?)\*/g, "<em>$1</em>");

  return html;
};

export const documentGenerator = {
  generateWord: async (meeting: Meeting) => {
    try {
      const blob = await generateWordDocument(meeting);
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = `${(meeting.title || "회의록").replace(/[^a-z0-9가-힣\s]/gi, "_")}.docx`;
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      setTimeout(() => URL.revokeObjectURL(url), 100);
    } catch (error) {
      handleGenerationError(error as Error, "DOCX generation failed");
      alert("문서 생성 중 오류가 발생했습니다.");
      throw error;
    }
  },

  generatePDF: async (meeting: Meeting) => {
    let logoBase64: string | null = null;
    if (meeting.logoFileUrl) {
      try {
        const logoUrl = getMediaUrl(meeting.logoFileUrl) || meeting.logoFileUrl;
        logoBase64 = await fetchLogoAsDataUrl(logoUrl);
      } catch (error) {
        console.warn("Failed to load logo for PDF:", error);
      }
    }

    const container = document.createElement("div");
    container.style.position = "fixed";
    container.style.top = "0";
    container.style.left = "-10000px";
    container.style.zIndex = "-1000";
    container.innerHTML = generateMeetingHTML(meeting, logoBase64, false);
    document.body.appendChild(container);

    const element = container.querySelector(".container") as HTMLElement;

    try {
      const canvas = await html2canvas(element, {
        scale: 2,
        useCORS: true,
        logging: false,
        backgroundColor: "#ffffff",
        scrollX: 0,
        scrollY: 0,
      });

      const imgData = canvas.toDataURL("image/jpeg", 1.0);
      const pdf = new jsPDF("p", "mm", "a4");
      const pdfWidth = pdf.internal.pageSize.getWidth();
      const pdfHeight = pdf.internal.pageSize.getHeight();
      const imgWidth = pdfWidth;
      const imgHeight = (canvas.height * imgWidth) / canvas.width;

      let heightLeft = imgHeight;
      let position = 0;

      pdf.addImage(imgData, "JPEG", 0, position, imgWidth, imgHeight);
      heightLeft -= pdfHeight;

      while (heightLeft >= 0) {
        position = heightLeft - imgHeight;
        pdf.addPage();
        pdf.addImage(imgData, "JPEG", 0, position, imgWidth, imgHeight);
        heightLeft -= pdfHeight;
      }

      if (logoBase64) {
        const logoWidth = 50;
        const logoHeight = 25;
        const logoPos = calculateLogoPosition(
          meeting.logoPosition,
          pdfWidth,
          pdfHeight,
          logoWidth,
          logoHeight,
        );
        pdf.addImage(
          logoBase64,
          "JPEG",
          logoPos.x,
          logoPos.y,
          logoWidth,
          logoHeight,
        );
      }

      pdf.save(
        `${(meeting.title || "회의록").replace(/[^a-z0-9가-힣\s]/gi, "_")}.pdf`,
      );
    } catch (error) {
      handleGenerationError(error as Error, "PDF generation failed");
      alert("PDF 생성 중 오류가 발생했습니다.");
      throw error;
    } finally {
      document.body.removeChild(container);
    }
  },
};

export default documentGenerator;
