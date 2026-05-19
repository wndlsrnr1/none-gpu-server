import { DocumentSection, DocumentContext } from '../types';
import { ParticipantSection } from './ParticipantSection';
import { OverviewSection } from './OverviewSection';
import { SummarySection } from './SummarySection';
import { DecisionSection } from './DecisionSection';
import { ScheduleSection } from './ScheduleSection';
import { CustomFieldSection } from './CustomFieldSection';

export { BaseSection } from './BaseSection';
export { ParticipantSection } from './ParticipantSection';
export { OverviewSection } from './OverviewSection';
export { SummarySection } from './SummarySection';
export { DecisionSection } from './DecisionSection';
export { ScheduleSection } from './ScheduleSection';
export { CustomFieldSection } from './CustomFieldSection';

export type SectionName =
  | '참석자'
  | '회의 개요'
  | '주요 요약'
  | '결정 사항'
  | '향후 일정'
  | string;

const sectionClassMap: Record<string, new (context: DocumentContext) => DocumentSection> = {
  참석자: ParticipantSection,
  '회의 개요': OverviewSection,
  '주요 요약': SummarySection,
  '결정 사항': DecisionSection,
  '향후 일정': ScheduleSection,
};

/**
 * 섹션 이름에 해당하는 DocumentSection 인스턴스를 생성합니다.
 *
 * @param name - 섹션 이름 (기본 제공: '참석자', '회의 개요', '주요 요약', '결정 사항', '향후 일정')
 * @param context - 문서 생성 컨텍스트
 * @returns DocumentSection 인스턴스
 */
export function createSection(name: SectionName, context: DocumentContext): DocumentSection {
  const SectionClass = sectionClassMap[name];

  if (SectionClass) {
    return new SectionClass(context);
  }

  return new CustomFieldSection(context, name);
}

/**
 * 지정된 이름이 기본 제공 섹션인지 확인합니다.
 *
 * @param name - 확인할 섹션 이름
 * @returns 기본 제공 섹션이면 true
 */
export function isDefaultSection(name: string): boolean {
  return name in sectionClassMap;
}

/**
 * 모든 기본 제공 섹션 이름 목록을 반환합니다.
 *
 * @returns 기본 제공 섹션 이름 배열
 */
export function getDefaultSectionNames(): string[] {
  return Object.keys(sectionClassMap);
}
