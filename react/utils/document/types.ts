import { Paragraph, Table, HeadingLevel } from 'docx';
import { Meeting } from '../../types';

export interface DocumentSection {
  id: string;
  title: string;
  renderDOCX(): (Paragraph | Table)[];
  renderHTML(): string;
}

export interface IDOCXDocumentBuilder {
  addSection(section: DocumentSection): IDOCXDocumentBuilder;
  build(): Promise<Blob>;
}

export interface IHTMLDocumentBuilder {
  addSection(section: DocumentSection): IHTMLDocumentBuilder;
  build(): string;
}

export interface LogoAlignment {
  horizontal: 'left' | 'center' | 'right';
  vertical: 'top' | 'bottom';
}

export interface LogoPositionCoordinates {
  x: number;
  y: number;
}

export interface PageSettings {
  width: number;
  height: number;
  margin: {
    top: number;
    right: number;
    bottom: number;
    left: number;
  };
}

export interface TextStyleOptions {
  size?: number;
  bold?: boolean;
  italics?: boolean;
  color?: string;
  font?: string;
}

export type MarkdownItem =
  | { type: 'heading'; level: 1 | 2 | 3; content: string }
  | { type: 'paragraph'; content: string }
  | { type: 'bullet'; content: string }
  | { type: 'ordered'; content: string; number: number }
  | { type: 'code'; content: string }
  | { type: 'empty' };

export interface InlineStyle {
  bold: boolean;
  italic: boolean;
}

export interface TextSegment {
  text: string;
  style: InlineStyle;
}

export interface DocumentContext {
  meeting: Meeting;
  authorName: string;
  formattedDate: string;
  logoBytes?: Uint8Array | null;
  logoDataUrl?: string | null;
}

export type SectionFactory = (context: DocumentContext) => DocumentSection;

export { HeadingLevel };

export interface DocumentGenerationOptions {
  includeLogo?: boolean;
  pageBreaks?: boolean;
  sectionOrder?: string[];
}

export interface DocumentGenerationResult {
  blob: Blob;
  filename: string;
  mimeType: string;
}
