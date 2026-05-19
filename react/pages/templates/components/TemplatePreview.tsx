import React from 'react';
import { Meeting, MeetingStatus, Schedule, Template, TemplateSection, LogoPosition } from '@/types';
import { MeetingPaper } from '@/pages/meeting/components/MeetingPaper';
import { useAuth } from '@/auth/AuthProvider';
import { useTemplates } from '@/hooks/useTemplates';
import { getLogoStyle } from '@/utils/logoStyle';

interface TemplatePreviewProps {
  template: Template;
  zoomLevel?: number;
  onClose?: () => void;
}

const dummySchedules: Schedule[] = [
  { id: 1, name: '다음 스프린트 기획 회의 일정 확정', dueAt: '2026-01-20', assignee: '김철수', speaker: 'System' },
  { id: 2, name: '사용자 리서치 결과 공유', dueAt: '2026-01-25', assignee: '이영희', speaker: 'System' }
];

type BaseVisibilityFlag =
  | 'useMeetingOverview'
  | 'useMeetingContent'
  | 'useParticipants'
  | 'useSummary'
  | 'useDecisions'
  | 'useFutureSchedule'
  | 'useRemarks';

const defaultSectionTokenSet = new Set([
  'meetingdate', 'meetingdatetime', '회의일시', '회의날짜',
  'author', 'writer', '작성자',
  'participants', 'attendees', 'attendee', 'participantslist', '참석자',
  'meetingoverview', 'overview', '회의개요',
  'summary', 'majorsummary', '주요요약', '주요논의',
  'decisions', 'decision', '결정사항',
  'schedules', 'schedule', 'futureschedule', '향후일정',
  'meetingcontent', 'content', '회의내용',
  'remarks', 'note', 'notes', 'memo', '비고',
]);

const getSectionPlaceholder = (sectionName: string): string => {
  switch (sectionName) {
    case '참석자':
      return '회의 참석자 명단과 소속 정보가 표시됩니다.';
    case '회의 개요':
      return '회의 날짜, 시간, 장소, 참석자 등 기본 정보가 표시됩니다.';
    case '주요 요약':
    case '주요 논의':
      return '회의에서 논의된 주요 내용의 핵심 요약이 표시됩니다.';
    case '결정 사항':
      return '회의에서 결정된 사항들이 표시됩니다.';
    case '회의 내용':
      return '회의에서 논의된 상세 내용이 표시됩니다.';
    case '비고':
      return '회의록에 덧붙일 특이사항과 참고 사항이 표시됩니다.';
    case '완료한 일':
      return '지난 스프린트에서 완료된 작업 목록이 표시됩니다.';
    case '예정된 일':
      return '다음 스프린트에서 진행할 작업 계획이 표시됩니다.';
    case '이슈 사항':
      return '프로젝트 진행을 방해하는 리스크와 이슈가 표시됩니다.';
    case '아이디어':
      return '회의 중 제안된 창의적인 아이디어들이 나열됩니다.';
    case '그룹화':
      return '아이디어들이 유사한 주제별로 분류되어 표시됩니다.';
    case '선정 안':
      return '최종적으로 채택된 핵심 아이디어가 강조됩니다.';
    case '요약 보고':
      return '임원진 보고를 위한 핵심 요약 사항이 표시됩니다.';
    case '재무 영향':
      return '결정 사항에 따른 재무적 기대 효과 및 영향도가 표시됩니다.';
    case '지시 사항':
      return '임원진의 피드백 및 하달된 지시 사항이 정리됩니다.';
    case '주요 일정':
      return '향후 프로젝트의 마일스톤 및 주요 일정이 표시됩니다.';
    default:
      return `${sectionName}에 대한 내용이 여기에 표시됩니다.`;
  }
};

const normalizeSectionToken = (value: string): string => value.trim().toLowerCase().replace(/[\s_-]/g, '');

const baseSectionTokenToFlag: Record<string, BaseVisibilityFlag> = {
  overview: 'useMeetingOverview',
  meetingoverview: 'useMeetingOverview',
  content: 'useMeetingContent',
  meetingcontent: 'useMeetingContent',
  participants: 'useParticipants',
  attendees: 'useParticipants',
  attendee: 'useParticipants',
  participantslist: 'useParticipants',
  summary: 'useSummary',
  majorsummary: 'useSummary',
  decisions: 'useDecisions',
  decision: 'useDecisions',
  schedules: 'useFutureSchedule',
  futureschedule: 'useFutureSchedule',
  remarks: 'useRemarks',
  note: 'useRemarks',
  notes: 'useRemarks',
  memo: 'useRemarks',
  비고: 'useRemarks',
};

const resolveBaseVisibilityFlag = (section: TemplateSection): BaseVisibilityFlag | undefined => {
  const normalizedId = normalizeSectionToken(String(section.id ?? ''));
  const normalizedName = normalizeSectionToken(section.name ?? '');
  return baseSectionTokenToFlag[normalizedId] || baseSectionTokenToFlag[normalizedName];
};

const isVisibleSection = (section: TemplateSection, template: Template): boolean => {
  const visibilityFlag = resolveBaseVisibilityFlag(section);
  if (!visibilityFlag) {
    return section.isEnabled;
  }
  return Boolean(template[visibilityFlag]);
};

type MeetingPreview = Meeting & { logoPosition?: LogoPosition };

const mapTemplateToMeeting = (
  template: Template,
  userEmail: string,
  visibleSections: TemplateSection[],
  schedules: Schedule[]
): MeetingPreview => {
  const logoPosition = (template.logoPosition ?? 'top-left') as LogoPosition;
  const customFields = visibleSections
    .filter((section) => {
      const normalizedId = String(section.id ?? '').trim().toLowerCase().replace(/[\s_-]/g, '');
      const normalizedName = section.name.trim().toLowerCase().replace(/[\s_-]/g, '');
      return !defaultSectionTokenSet.has(normalizedId) && !defaultSectionTokenSet.has(normalizedName);
    })
    .reduce<Record<string, string>>((acc, section) => {
      acc[section.name] = getSectionPlaceholder(section.name);
      return acc;
    }, {});

  return {
    id: template.id,
    sessionId: `template-preview-${template.id}`,
    title: '회의제목이 출력됩니다',
    date: new Date().toISOString(),
    durationSec: 0,
    status: MeetingStatus.REVIEW,
    transcript: [],
    summary: template.useSummary ? getSectionPlaceholder('주요 요약') : '',
    schedules: template.useFutureSchedule ? schedules : [],
    participants: template.useParticipants ? [getSectionPlaceholder('참석자')] : [],
    templateId: template.id,
    templateName: template.name,
    departmentName: template.departmentName,
    author: userEmail,
    meetingOverview: template.useMeetingOverview ? getSectionPlaceholder('회의 개요') : '',
    meetingContent: template.useMeetingContent ? getSectionPlaceholder('회의 내용') : '',
    remarks: template.useRemarks ? getSectionPlaceholder('비고') : '',
    decisions: template.useDecisions ? [getSectionPlaceholder('결정 사항')] : [],
    customFields: {
      ...customFields
    },
    logoFileUrl: template.logoUrl,
    logoPosition,
    companyHeaderCenterText: template.companyHeaderCenterText,
    documentSeparatorStyle: template.documentSeparatorStyle
  };
};

export const TemplatePreview: React.FC<TemplatePreviewProps> = ({ template: initialTemplate, zoomLevel = 1 }) => {
  const { user } = useAuth();
  const { useTemplate } = useTemplates();
  const { data: template = initialTemplate } = useTemplate(initialTemplate.id);

  const userEmail = user?.email || 'guest@example.com';

  const integratedSections: TemplateSection[] = (template.allSections && template.allSections.length > 0)
    ? template.allSections
    : (Array.isArray(template.sections) ? template.sections : []);
  const enabledSections = integratedSections.filter((section) => isVisibleSection(section, template));

  const previewTemplate: Template = { ...template, sections: enabledSections };
  const previewMeeting = mapTemplateToMeeting(previewTemplate, userEmail, enabledSections, dummySchedules);
  const previewLogoStyle = getLogoStyle((template.logoPosition ?? 'top-left') as LogoPosition);

  return (
    <div data-logo-position={previewLogoStyle} className="w-full animate-slide-up pb-5">
      <MeetingPaper
        meeting={previewMeeting}
        template={previewTemplate}
        pageMode="a4-paged"
        zoomLevel={zoomLevel}
        className="rounded-[2px] border border-gray-100 shadow-ios-lg origin-top"
        readOnly
      />
    </div>
  );
};
