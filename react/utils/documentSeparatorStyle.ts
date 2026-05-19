import type { DocumentSeparatorStyle } from "../types";
import type { CSSProperties } from "react";

export interface DocumentSeparatorStyleOption {
  id: DocumentSeparatorStyle;
  label: string;
}

const DOCUMENT_SEPARATOR_STYLES: readonly DocumentSeparatorStyle[] = [
  "solid",
  "dotted",
  "square-dotted",
  "short-dashed",
  "dashed",
  "long-dashed",
  "dash-dot",
  "dash-dot-dot",
];

export const DOCUMENT_SEPARATOR_STYLE_OPTIONS: readonly DocumentSeparatorStyleOption[] = [
  { id: "solid", label: "실선" },
  { id: "dotted", label: "둥근 점선" },
  { id: "square-dotted", label: "사각 점선" },
  { id: "short-dashed", label: "짧은 파선" },
  { id: "dashed", label: "중간 파선" },
  { id: "long-dashed", label: "긴 파선" },
  { id: "dash-dot", label: "파선+점" },
  { id: "dash-dot-dot", label: "파선+점점" },
];

export function normalizeDocumentSeparatorStyle(
  value: string | null | undefined,
): DocumentSeparatorStyle {
  const normalized = (value || "solid").trim().toLowerCase().replace(/_/g, "-");
  return DOCUMENT_SEPARATOR_STYLES.includes(normalized as DocumentSeparatorStyle)
    ? (normalized as DocumentSeparatorStyle)
    : "solid";
}

export function toDocumentSeparatorStyleValue(style: DocumentSeparatorStyle): string {
  return style.toUpperCase().replace(/-/g, "_");
}

export function getDocumentSeparatorStyle(
  style: DocumentSeparatorStyle,
  color = "#155E75",
): CSSProperties {
  switch (style) {
    case "dotted":
      return {
        backgroundImage: `repeating-linear-gradient(to right, ${color} 0, ${color} 3px, transparent 3px, transparent 8px)`,
      };
    case "square-dotted":
      return {
        backgroundImage: `repeating-linear-gradient(to right, ${color} 0, ${color} 4px, transparent 4px, transparent 8px)`,
      };
    case "short-dashed":
      return {
        backgroundImage: `repeating-linear-gradient(to right, ${color} 0, ${color} 8px, transparent 8px, transparent 14px)`,
      };
    case "dashed":
      return {
        backgroundImage: `repeating-linear-gradient(to right, ${color} 0, ${color} 12px, transparent 12px, transparent 20px)`,
      };
    case "long-dashed":
      return {
        backgroundImage: `repeating-linear-gradient(to right, ${color} 0, ${color} 28px, transparent 28px, transparent 40px)`,
      };
    case "dash-dot":
      return {
        backgroundImage: `repeating-linear-gradient(to right, ${color} 0, ${color} 24px, transparent 24px, transparent 32px, ${color} 32px, ${color} 36px, transparent 36px, transparent 44px)`,
      };
    case "dash-dot-dot":
      return {
        backgroundImage: `repeating-linear-gradient(to right, ${color} 0, ${color} 18px, transparent 18px, transparent 26px, ${color} 26px, ${color} 30px, transparent 30px, transparent 36px, ${color} 36px, ${color} 40px, transparent 40px, transparent 48px)`,
      };
    case "solid":
      return { backgroundColor: color };
  }
}
