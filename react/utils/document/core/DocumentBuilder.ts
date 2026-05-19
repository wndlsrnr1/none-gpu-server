import { Paragraph, Table } from 'docx';
import {
  DocumentSection,
  DocumentContext,
  SectionFactory,
  DocumentGenerationOptions,
} from '../types';
import { DEFAULT_SECTIONS, DEFAULT_VALUES } from '../constants';
import { formatDate } from '../helpers/dateHelper';
import { PrefaceBuilder } from './PrefaceBuilder';
import { EpilogueBuilder } from './EpilogueBuilder';
import { createSection } from '../sections';

export interface DocumentStructure {
  preface: PrefaceBuilder;
  sections: DocumentSection[];
  epilogue: EpilogueBuilder;
}

export interface IntermediateDocument {
  structure: DocumentStructure;
  context: DocumentContext;
  options: DocumentGenerationOptions;
}

export class DocumentBuilder {
  private context: DocumentContext;
  private options: DocumentGenerationOptions;
  private sectionFactories: Map<string, SectionFactory>;

  constructor(
    meeting: DocumentContext['meeting'],
    authorName: string,
    options: DocumentGenerationOptions = {}
  ) {
    this.options = {
      includeLogo: true,
      pageBreaks: true,
      sectionOrder: DEFAULT_SECTIONS as unknown as string[],
      ...options,
    };

    this.context = {
      meeting,
      authorName: authorName || DEFAULT_VALUES.AUTHOR_FALLBACK,
      formattedDate: formatDate(meeting.date || meeting.meetingAt || new Date().toISOString()),
    };

    this.sectionFactories = new Map();
  }

  /**
   * 섹션 팩토리를 등록합니다
   */
  registerSection(name: string, factory: SectionFactory): DocumentBuilder {
    this.sectionFactories.set(name, factory);
    return this;
  }

  /**
   * 여러 섹션 팩토리를 한번에 등록합니다
   */
  registerSections(factories: Record<string, SectionFactory>): DocumentBuilder {
    Object.entries(factories).forEach(([name, factory]) => {
      this.sectionFactories.set(name, factory);
    });
    return this;
  }

  /**
   * 머리말(Preface) 섹션을 생성합니다
   */
  buildPreface(): PrefaceBuilder {
    return new PrefaceBuilder(this.context);
  }

  /**
   * 결미(Epilogue) 섹션을 생성합니다
   */
  buildEpilogue(): EpilogueBuilder {
    return new EpilogueBuilder(this.context);
  }

  /**
   * 개별 섹션을 생성합니다 (팩토리가 등록된 경우)
   */
  buildSection(sectionName: string): DocumentSection | null {
    const factory = this.sectionFactories.get(sectionName);
    if (factory) {
      return factory(this.context);
    }

    return createSection(sectionName, this.context);
  }

  /**
   * 모든 본문 섹션을 생성합니다
   */
  buildSections(): DocumentSection[] {
    const sectionOrder = this.options.sectionOrder || (DEFAULT_SECTIONS as unknown as string[]);
    const sections: DocumentSection[] = [];

    for (const sectionName of sectionOrder) {
      const section = this.buildSection(sectionName);
      if (section) {
        sections.push(section);
      }
    }

    return sections;
  }

  /**
   * 전체 문서 구조를 빌드합니다
   * Preface → Sections → Epilogue 순서로 조립
   */
  build(): IntermediateDocument {
    const structure: DocumentStructure = {
      preface: this.buildPreface(),
      sections: this.buildSections(),
      epilogue: this.buildEpilogue(),
    };

    return {
      structure,
      context: this.context,
      options: this.options,
    };
  }

  /**
   * DOCX 형식으로 모든 섹션을 렌더링합니다
   */
  renderDOCX(): (Paragraph | Table)[] {
    const document = this.build();
    const elements: (Paragraph | Table)[] = [];

    elements.push(...document.structure.preface.renderDOCX());

    for (const section of document.structure.sections) {
      if (this.options.pageBreaks && elements.length > 0) {
        elements.push(new Paragraph({ pageBreakBefore: true }));
      }
      elements.push(...section.renderDOCX());
    }

    elements.push(...document.structure.epilogue.renderDOCX());

    return elements;
  }

  /**
   * HTML 형식으로 모든 섹션을 렌더링합니다
   */
  renderHTML(): string {
    const document = this.build();
    const parts: string[] = [];

    parts.push(document.structure.preface.renderHTML());

    for (const section of document.structure.sections) {
      parts.push(section.renderHTML());
    }

    parts.push(document.structure.epilogue.renderHTML());

    return parts.join('\n');
  }

  /**
   * 현재 문서 컨텍스트를 반환합니다
   */
  getContext(): DocumentContext {
    return { ...this.context };
  }

  /**
   * 현재 옵션을 반환합니다
   */
  getOptions(): DocumentGenerationOptions {
    return { ...this.options };
  }
}

/**
 * DocumentBuilder를 생성하는 팩토리 함수
 */
export function createDocumentBuilder(
  meeting: DocumentContext['meeting'],
  authorName: string,
  options?: DocumentGenerationOptions
): DocumentBuilder {
  return new DocumentBuilder(meeting, authorName, options);
}

/**
 * 미팅 데이터로부터 문서 컨텍스트를 생성합니다
 */
export function createDocumentContext(
  meeting: DocumentContext['meeting'],
  authorName: string,
  logoBytes?: Uint8Array | null,
  logoDataUrl?: string | null
): DocumentContext {
  return {
    meeting,
    authorName: authorName || DEFAULT_VALUES.AUTHOR_FALLBACK,
    formattedDate: formatDate(meeting.date || meeting.meetingAt || new Date().toISOString()),
    logoBytes,
    logoDataUrl,
  };
}
