import { Template } from '../../../types';

export type MinutesBaseSectionKey =
  | 'participants'
  | 'meetingOverview'
  | 'summary'
  | 'meetingContent'
  | 'decisions'
  | 'schedules'
  | 'remarks';

interface MinutesSectionDefinition {
  key: MinutesBaseSectionKey;
  label: string;
  aliases: readonly string[];
}

const MINUTES_SECTION_DEFINITIONS: readonly MinutesSectionDefinition[] = [
  {
    key: 'participants',
    label: '참석자',
    aliases: ['participants', 'attendees', 'attendee', 'participantslist', '참석자'],
  },
  {
    key: 'summary',
    label: '주요 요약',
    aliases: ['summary', 'majorsummary', '주요요약', '주요 요약'],
  },
  {
    key: 'decisions',
    label: '결정 사항',
    aliases: ['decisions', 'decision', '결정사항', '결정 사항'],
  },
  {
    key: 'schedules',
    label: '향후 일정',
    aliases: ['schedules', 'schedule', 'futureschedule', '향후일정', '향후 일정'],
  },
  {
    key: 'meetingContent',
    label: '회의 내용',
    aliases: ['meetingcontent', 'content', '회의내용', '회의 내용'],
  },
  {
    key: 'remarks',
    label: '비고',
    aliases: ['remarks', 'note', 'notes', 'memo', '비고'],
  },
  {
    key: 'meetingOverview',
    label: '회의 개요',
    aliases: ['meetingoverview', 'overview', '회의개요', '회의 개요'],
  },
];

const MINUTES_SECTION_BY_KEY = new Map<MinutesBaseSectionKey, MinutesSectionDefinition>(
  MINUTES_SECTION_DEFINITIONS.map((definition) => [definition.key, definition]),
);

const BASE_SECTION_ALIAS_LOOKUP = new Map<string, MinutesBaseSectionKey>();

const DEFAULT_MINUTES_SECTION_KEYS: MinutesBaseSectionKey[] = [
  'participants',
  'summary',
  'decisions',
  'schedules',
  'meetingContent',
  'remarks',
];

for (const definition of MINUTES_SECTION_DEFINITIONS) {
  BASE_SECTION_ALIAS_LOOKUP.set(normalizeSectionToken(definition.key), definition.key);
  BASE_SECTION_ALIAS_LOOKUP.set(normalizeSectionToken(definition.label), definition.key);
  for (const alias of definition.aliases) {
    BASE_SECTION_ALIAS_LOOKUP.set(normalizeSectionToken(alias), definition.key);
  }
}

export function normalizeSectionToken(token: string): string {
  return token.trim().toLowerCase().replace(/[\s_-]/g, '');
}

function dedupeStable(values: string[]): string[] {
  const seen = new Set<string>();
  const deduped: string[] = [];
  for (const value of values) {
    if (!value || seen.has(value)) {
      continue;
    }
    seen.add(value);
    deduped.push(value);
  }
  return deduped;
}

export function isMinutesBaseSectionKey(value: string): value is MinutesBaseSectionKey {
  return MINUTES_SECTION_BY_KEY.has(value as MinutesBaseSectionKey);
}

export function getMinutesSectionLabel(key: MinutesBaseSectionKey): string {
  return MINUTES_SECTION_BY_KEY.get(key)?.label ?? key;
}

function resolveBaseSectionKey(token: string): MinutesBaseSectionKey | undefined {
  return BASE_SECTION_ALIAS_LOOKUP.get(normalizeSectionToken(token));
}

export function resolveVisibleBaseSectionKeys(template?: Template): MinutesBaseSectionKey[] {
  const sourceSections = template?.sections;
  if (!sourceSections || sourceSections.length === 0) {
    return DEFAULT_MINUTES_SECTION_KEYS;
  }

  const visibleKeys: MinutesBaseSectionKey[] = [];
  for (const section of sourceSections) {
    const candidates = typeof section === 'string'
      ? [section]
      : [section.id, section.name];

    let matchedKey: MinutesBaseSectionKey | undefined;
    for (const candidate of candidates) {
      if (!candidate) {
        continue;
      }
      const resolvedKey = resolveBaseSectionKey(candidate);
      if (resolvedKey) {
        matchedKey = resolvedKey;
        break;
      }
    }

    if (!matchedKey || visibleKeys.includes(matchedKey)) {
      continue;
    }
    visibleKeys.push(matchedKey);
  }

  return visibleKeys.length > 0 ? visibleKeys : DEFAULT_MINUTES_SECTION_KEYS;
}

export interface ResolveSectionOrderParams {
  sectionOrders?: string[] | null;
  visibleSectionKeys: string[];
  customFieldKeys?: string[];
}

export function resolveSectionOrder({
  sectionOrders,
  visibleSectionKeys,
  customFieldKeys = [],
}: ResolveSectionOrderParams): string[] {
  const visible = dedupeStable(
    visibleSectionKeys
      .map((key) => key.trim())
      .filter(Boolean),
  );
  const custom = dedupeStable(
    customFieldKeys
      .map((key) => key.trim())
      .filter(Boolean),
  );

  const orderedCandidates = dedupeStable([...visible, ...custom]);
  if (orderedCandidates.length === 0) {
    return [];
  }

  const tokenToKeys = new Map<string, string[]>();
  const pushToken = (rawToken: string, key: string): void => {
    const normalizedToken = normalizeSectionToken(rawToken);
    if (!normalizedToken) {
      return;
    }
    const existing = tokenToKeys.get(normalizedToken) ?? [];
    if (!existing.includes(key)) {
      tokenToKeys.set(normalizedToken, [...existing, key]);
    }
  };

  for (const key of orderedCandidates) {
    pushToken(key, key);
    if (!isMinutesBaseSectionKey(key)) {
      continue;
    }

    const definition = MINUTES_SECTION_BY_KEY.get(key);
    if (!definition) {
      continue;
    }

    pushToken(definition.label, key);
    for (const alias of definition.aliases) {
      pushToken(alias, key);
    }
  }

  const persistedOrder = Array.isArray(sectionOrders)
    ? sectionOrders.map((token) => token.trim()).filter(Boolean)
    : [];
  const usedKeys = new Set<string>();
  const resolvedOrder: string[] = [];

  for (const persistedToken of persistedOrder) {
    const candidateKeys = tokenToKeys.get(normalizeSectionToken(persistedToken));
    if (!candidateKeys || candidateKeys.length === 0) {
      continue;
    }

    const nextKey = candidateKeys.find((key) => !usedKeys.has(key));
    if (!nextKey) {
      continue;
    }

    usedKeys.add(nextKey);
    resolvedOrder.push(nextKey);
  }

  for (const key of visible) {
    if (!usedKeys.has(key)) {
      usedKeys.add(key);
      resolvedOrder.push(key);
    }
  }

  for (const key of custom) {
    if (!usedKeys.has(key)) {
      usedKeys.add(key);
      resolvedOrder.push(key);
    }
  }

  return resolvedOrder;
}
