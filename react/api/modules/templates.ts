
import { UseQueryOptions, UseMutationOptions } from "@tanstack/react-query";
import axiosInstance from "../axiosInstance";
import { Template, TemplateCategory, LogoPosition, TemplateFieldInstructionKey } from "../../types";
import { getMediaUrl } from "../../utils/mediaUrl";
import { normalizeDocumentSeparatorStyle } from "../../utils/documentSeparatorStyle";

type TemplateSchemaField = {
  name?: string;
  type?: string;
  required?: boolean;
  instruction?: string;
};

type TemplateOrderValue = string;

type CanonicalSectionContract = {
  id: string;
  name: string;
  orderToken: string;
  flagKey: keyof Pick<
    RawTemplate,
    | "useMeetingDate"
    | "useAuthor"
    | "useMeetingOverview"
    | "useParticipants"
    | "useSummary"
    | "useMeetingContent"
    | "useDecisions"
    | "useFutureSchedule"
    | "useRemarks"
  >;
  legacyAliases: string[];
};

interface RawTemplate extends Partial<Template> {
  logoFileUrl?: string | null;
  logoUrl?: string | null;
  department?: string;
  logPosition?: string;
  companyHeaderCenterText?: string | null;
  documentSeparatorStyle?: string | null;
  emailRecipients?: string[] | string;
  emailRecipientsJson?: string[] | string;
  fieldsSchemaJson?: TemplateSchemaField[] | string;
  fieldsSchemaJsonString?: string;
  fieldInstructionsJson?: Partial<Record<TemplateFieldInstructionKey, string>> | string | null;
  orders?: TemplateOrderValue[] | string | null;
  ordersJson?: TemplateOrderValue[] | string | null;
  categoryId?: number | string | null;
  categoryName?: string | null;
  useMeetingContent?: boolean;
}

interface RawTemplateCategory extends TemplateCategory {}

// 백엔드 페이지네이션 응답 타입 (Swagger 스펙)
interface PaginatedResponse<T> {
  errorCode: string;
  errorMessage: string;
  body: {
    count: number;
    next: string | null;
    previous: string | null;
    results: T[];
  };
}

export interface TemplatesPageParams {
  page?: number;
  size?: number;
  keyword?: string;
  departmentName?: string;
  categoryId?: number | string | null;
  sort?: string;
}

export interface TemplatesPageResult {
  templates: Template[];
  totalCount: number;
  next: string | null;
  previous: string | null;
}

// 회의록 형식 단일 응답 타입 (Swagger 스펙)
interface TemplateResponse {
  errorCode: string;
  errorMessage: string;
  body: RawTemplate;
}

interface TemplateCategoryResponse {
  errorCode: string;
  errorMessage: string;
  body: RawTemplateCategory;
}

const CANONICAL_SECTION_CONTRACT: CanonicalSectionContract[] = [
  {
    id: "meetingDate",
    name: "회의일시",
    orderToken: "meetingdate",
    flagKey: "useMeetingDate",
    legacyAliases: ["meeting_date"],
  },
  {
    id: "author",
    name: "작성자",
    orderToken: "author",
    flagKey: "useAuthor",
    legacyAliases: ["writer"],
  },
  {
    id: "participants",
    name: "참석자",
    orderToken: "participants",
    flagKey: "useParticipants",
    legacyAliases: ["attendee", "attendees"],
  },
  {
    id: "summary",
    name: "주요요약",
    orderToken: "majorsummary",
    flagKey: "useSummary",
    legacyAliases: ["summary"],
  },
  {
    id: "decisions",
    name: "결정사항",
    orderToken: "decisions",
    flagKey: "useDecisions",
    legacyAliases: ["decision"],
  },
  {
    id: "schedules",
    name: "향후일정",
    orderToken: "futureschedule",
    flagKey: "useFutureSchedule",
    legacyAliases: ["schedules"],
  },
  {
    id: "content",
    name: "회의내용",
    orderToken: "meetingcontent",
    flagKey: "useMeetingContent",
    legacyAliases: ["content"],
  },
  {
    id: "remarks",
    name: "비고",
    orderToken: "remarks",
    flagKey: "useRemarks",
    legacyAliases: ["note", "notes", "memo", "비고"],
  },
];

const SUPPORTED_FIELD_INSTRUCTION_KEYS: TemplateFieldInstructionKey[] = [
  "useMeetingOverview",
  "useMeetingContent",
  "useParticipants",
  "useTitle",
  "useSummary",
  "useDecisions",
  "useFutureSchedule",
  "useRemarks",
];

function isTemplateFieldInstructionKey(value: string): value is TemplateFieldInstructionKey {
  return SUPPORTED_FIELD_INSTRUCTION_KEYS.includes(value as TemplateFieldInstructionKey);
}

function normalizeOrderToken(token: string): string {
  return token.trim().toLowerCase().replace(/[_\-\s]/g, "");
}

function parseOrderValues(rawOrders: RawTemplate["orders"] | RawTemplate["ordersJson"]): string[] {
  // PATCH preserve invariant: null/blank/[] means "preserve server-side order".
  // We therefore treat these values as no explicit FE order contract.
  if (rawOrders == null) {
    return [];
  }

  let parsed: unknown = rawOrders;
  if (typeof rawOrders === "string") {
    const trimmed = rawOrders.trim();
    if (!trimmed || trimmed === "[]") {
      return [];
    }
    try {
      parsed = JSON.parse(trimmed);
    } catch {
      parsed = trimmed.split(",").map((value) => value.trim()).filter(Boolean);
    }
  }

  if (!Array.isArray(parsed)) {
    return [];
  }

  return parsed
    .filter((value): value is string => typeof value === "string")
    .map((value) => value.trim())
    .filter(Boolean);
}

function parseCustomSchema(rawFields: RawTemplate["fieldsSchemaJson"] | RawTemplate["fieldsSchemaJsonString"]): TemplateSchemaField[] {
  if (!rawFields) {
    return [];
  }

  try {
    const parsed = typeof rawFields === "string" ? JSON.parse(rawFields) : rawFields;
    if (!Array.isArray(parsed)) {
      return [];
    }
    return parsed as TemplateSchemaField[];
  } catch (error) {
    console.error("Failed to parse custom sections in normalization", error);
    return [];
  }
}

function compareSectionsByNameThenId(
  left: Template["allSections"][number],
  right: Template["allSections"][number],
): number {
  const leftName = left.name.trim();
  const rightName = right.name.trim();
  if (leftName < rightName) {
    return -1;
  }
  if (leftName > rightName) {
    return 1;
  }

  const leftId = left.id.trim();
  const rightId = right.id.trim();
  if (leftId < rightId) {
    return -1;
  }
  if (leftId > rightId) {
    return 1;
  }

  return 0;
}

export function compareTemplatesByDefaultThenDate(left: Template, right: Template): number {
  const leftRank = getTemplateOrderRank(left);
  const rightRank = getTemplateOrderRank(right);

  if (leftRank !== rightRank) {
    return leftRank - rightRank;
  }

  const leftCreatedAt = parseCreatedAtEpoch(left.createdAt);
  const rightCreatedAt = parseCreatedAtEpoch(right.createdAt);
  if (leftCreatedAt !== rightCreatedAt) {
    return rightCreatedAt - leftCreatedAt;
  }

  return left.id.localeCompare(right.id);
}

function getTemplateOrderRank(template: Template): number {
  return template.isDefault ? 0 : 1;
}

function parseCreatedAtEpoch(createdAt: string | undefined): number {
  if (!createdAt) {
    return Number.NEGATIVE_INFINITY;
  }

  const epoch = new Date(createdAt).getTime();
  return Number.isNaN(epoch) ? Number.NEGATIVE_INFINITY : epoch;
}

function parseFieldInstructions(
  rawFieldInstructions: RawTemplate["fieldInstructionsJson"],
): Partial<Record<TemplateFieldInstructionKey, string>> {
  if (!rawFieldInstructions) {
    return {};
  }

  try {
    const parsed = typeof rawFieldInstructions === "string"
      ? JSON.parse(rawFieldInstructions)
      : rawFieldInstructions;

    if (!parsed || Array.isArray(parsed) || typeof parsed !== "object") {
      return {};
    }

    const normalizedEntries = Object.entries(parsed)
      .filter((entry): entry is [TemplateFieldInstructionKey, string] => (
        typeof entry[1] === "string" && isTemplateFieldInstructionKey(entry[0])
      ));

    return Object.fromEntries(normalizedEntries);
  } catch (error) {
    console.error("Failed to parse field instructions", error);
    return {};
  }
}

function buildCanonicalSections(
  data: RawTemplate,
  fieldInstructions: Partial<Record<TemplateFieldInstructionKey, string>>,
): Template["allSections"] {
  const sections = CANONICAL_SECTION_CONTRACT.map((definition) => ({
    id: definition.id,
    name: definition.name,
    isEnabled: Boolean(data[definition.flagKey]),
    isDefault: true,
    instruction: isTemplateFieldInstructionKey(definition.flagKey)
      ? fieldInstructions[definition.flagKey]
      : undefined,
  }));

  const customFields = parseCustomSchema(data.fieldsSchemaJson || data.fieldsSchemaJsonString);
  customFields.forEach((field, index) => {
    if (!field.name || !field.name.trim()) {
      return;
    }

    // Deterministic invariant: custom ids are index-based, never Date.now/random.
    sections.push({
      id: `custom_${index}`,
      name: field.name.trim(),
      isEnabled: true,
      isDefault: false,
      instruction: field.instruction?.trim() || undefined,
    });
  });

  const explicitOrders = parseOrderValues(data.ordersJson ?? data.orders);
  if (!explicitOrders.length) {
    return sections;
  }

  const baseOrderAliasMap = new Map<string, string>();
  CANONICAL_SECTION_CONTRACT.forEach((definition) => {
    baseOrderAliasMap.set(normalizeOrderToken(definition.orderToken), definition.id);
    definition.legacyAliases.forEach((alias) => {
      baseOrderAliasMap.set(normalizeOrderToken(alias), definition.id);
    });
  });

  const sectionById = new Map<string, (typeof sections)[number]>();
  const sectionTokenToIds = new Map<string, Set<string>>();

  sections.forEach((section) => {
    sectionById.set(section.id, section);

    const normalizedId = normalizeOrderToken(section.id);
    const normalizedName = normalizeOrderToken(section.name);
    const aliasToken = section.isDefault ? normalizeOrderToken(section.id) : null;
    const canonicalAlias = aliasToken ? baseOrderAliasMap.get(aliasToken) : null;

    const tokens = new Set<string>([normalizedId, normalizedName]);
    if (canonicalAlias) {
      tokens.add(normalizeOrderToken(canonicalAlias));
    }

    tokens.forEach((token) => {
      const ids = sectionTokenToIds.get(token) ?? new Set<string>();
      ids.add(section.id);
      sectionTokenToIds.set(token, ids);
    });
  });

  const usedIds = new Set<string>();
  const validOrderedSections: typeof sections = [];
  const problematicIds = new Set<string>();

  explicitOrders.forEach((rawToken) => {
    const normalizedToken = normalizeOrderToken(rawToken);
    const canonicalBaseId = baseOrderAliasMap.get(normalizedToken);
    const lookupKey = canonicalBaseId ?? normalizedToken;
    const matchedIds = sectionTokenToIds.get(lookupKey);

    if (!matchedIds || matchedIds.size === 0) {
      return;
    }

    if (matchedIds.size > 1) {
      matchedIds.forEach((id) => {
        if (!usedIds.has(id)) {
          problematicIds.add(id);
        }
      });
      return;
    }

    const [matchedId] = Array.from(matchedIds);
    const section = sectionById.get(matchedId);

    if (!section || usedIds.has(section.id)) {
      return;
    }

    usedIds.add(section.id);
    validOrderedSections.push(section);
  });

  const invalidOrProblematicSections = sections
    .filter((section) => problematicIds.has(section.id) && !usedIds.has(section.id))
    .sort(compareSectionsByNameThenId);
  invalidOrProblematicSections.forEach((section) => {
    usedIds.add(section.id);
  });

  const missingSections = sections.filter((section) => !usedIds.has(section.id));

  return [...validOrderedSections, ...invalidOrProblematicSections, ...missingSections];
}

function parseRecipients(data: RawTemplate): string[] {
  const rawRecipients = data.emailRecipients || data.emailRecipientsJson;
  if (!rawRecipients) {
    return [];
  }

  try {
    const parsed = typeof rawRecipients === "string" ? JSON.parse(rawRecipients) : rawRecipients;
    return Array.isArray(parsed) ? parsed.filter((value): value is string => typeof value === "string") : [];
  } catch (error) {
    console.error("Failed to parse recipients", error);
    return [];
  }
}

function normalizeLogoPosition(position: string | undefined): LogoPosition {
  const normalized = (position || "top-left").toLowerCase().replace(/_/g, "-");
  const allowedPositions: LogoPosition[] = [
    "top-left",
    "top-center",
    "top-right",
    "bottom-left",
    "bottom-center",
    "bottom-right",
  ];
  return allowedPositions.includes(normalized as LogoPosition) ? (normalized as LogoPosition) : "top-left";
}

/**
 * 백엔드 응답 데이터를 프론트엔드 Template 형식으로 정규화
 */
function normalizeTemplate(data: RawTemplate): Template {
  const typedData = data;
  let logoFileUrl = getMediaUrl(data.logoFileUrl);

  if (data.id && !logoFileUrl) {
    const storageKey = `template-logo-${data.id}`;
    const cachedLogo = localStorage.getItem(storageKey);
    if (cachedLogo) {
      logoFileUrl = cachedLogo;
    }
  }

  const logoUrl = getMediaUrl(data.logoUrl) || logoFileUrl;
  const fieldInstructions = parseFieldInstructions(typedData.fieldInstructionsJson);
  const allSections = buildCanonicalSections(typedData, fieldInstructions) || [];
  const recipients = parseRecipients(typedData);

  return {
    ...data,
    id: data.id == null ? "" : String(data.id),
    name: data.name || "",
    description: data.description || "",
    prompt: data.prompt || "",
    icon: data.icon || "",
    isDefault: Boolean(typedData.isDefault),
    logoUrl,
    useMeetingOverview: Boolean(typedData.useMeetingOverview),
    useMeetingContent: Boolean(typedData.useMeetingContent),
    useRemarks: Boolean(typedData.useRemarks),
    sections: allSections.filter((section) => section.isEnabled), // For display components
    allSections, // For form initialization if needed
    fieldInstructions,
    recipients,
    departmentName: data.departmentName || data.department, // Handle both names
    logoPosition: normalizeLogoPosition(data.logPosition || data.logoPosition),
    companyHeaderCenterText: data.companyHeaderCenterText || "",
    documentSeparatorStyle: normalizeDocumentSeparatorStyle(data.documentSeparatorStyle),
    categoryId: data.categoryId ?? null,
    categoryName: data.categoryName ?? null,
  };
}

function normalizeTemplateCategory(data: RawTemplateCategory): TemplateCategory {
  return {
    id: Number(data.id),
    companyId: Number(data.companyId),
    name: data.name || "",
    createdAt: data.createdAt,
    updatedAt: data.updatedAt,
  };
}

const templates = {
  getTemplates: (): UseQueryOptions<Template[], Error, Template[], string[]> => ({
    queryKey: ["templates"],
    queryFn: async () => {
      try {
        const { data } = await axiosInstance.get<PaginatedResponse<RawTemplate>>("/templates");
        return (data.body?.results || []).map(normalizeTemplate);
      } catch (error) {
        console.error("Failed to fetch templates:", error);
        throw error;
      }
    },
  }),

  getTemplatesPage: ({
    page = 0,
    size = 5,
    keyword = "",
    departmentName = "",
    categoryId = null,
    sort = "createdAt,desc",
  }: TemplatesPageParams = {}): UseQueryOptions<
    TemplatesPageResult,
    Error,
    TemplatesPageResult,
    (string | number | null)[]
  > => ({
    queryKey: ["templates", "page", page, size, keyword, departmentName, categoryId, sort],
    queryFn: async () => {
      const { data } = await axiosInstance.get<PaginatedResponse<RawTemplate>>("/templates", {
        params: {
          page,
          size,
          keyword,
          departmentName,
          categoryId,
          sort,
        },
      });
      const body = data.body;

      return {
        templates: (body?.results || []).map(normalizeTemplate),
        totalCount: body?.count || 0,
        next: body?.next || null,
        previous: body?.previous || null,
      };
    },
  }),

  getTemplate: (id: string): UseQueryOptions<Template, Error, Template, string[]> => ({
    queryKey: ["template", id],
    queryFn: async () => {
      const { data } = await axiosInstance.get<TemplateResponse>(`/templates/${id}`);
      return normalizeTemplate(data.body);
    },
    enabled: !!id,
  }),

  createTemplate: (): UseMutationOptions<Template, Error, FormData, unknown> => ({
    mutationFn: async (formData) => {
      const { data } = await axiosInstance.post<TemplateResponse>("/templates", formData);
      return normalizeTemplate(data.body);
    },
  }),

  updateTemplate: (): UseMutationOptions<Template, Error, { id: string; formData: FormData }, unknown> => ({
    mutationFn: async ({ id, formData }) => {
      const { data } = await axiosInstance.patch<TemplateResponse>(`/templates/${id}`, formData);
      return normalizeTemplate(data.body);
    },
  }),

  deleteTemplate: (): UseMutationOptions<void, Error, string, unknown> => ({
    mutationFn: async (id) => {
      await axiosInstance.delete(`/templates/${id}`);
    },
  }),

  getTemplateCategories: (
    page = 0,
    size = 100,
  ): UseQueryOptions<TemplateCategory[], Error, TemplateCategory[], (string | number)[]> => ({
    queryKey: ["template-categories", page, size],
    queryFn: async () => {
      const { data } = await axiosInstance.get<PaginatedResponse<RawTemplateCategory>>(
        "/template-categories",
        {
          params: {
            page,
            size,
            sort: "name,asc",
          },
        },
      );
      return (data.body?.results || []).map(normalizeTemplateCategory);
    },
  }),

  createTemplateCategory: (): UseMutationOptions<TemplateCategory, Error, { name: string }, unknown> => ({
    mutationFn: async ({ name }) => {
      const { data } = await axiosInstance.post<TemplateCategoryResponse>(
        "/template-categories",
        { name },
      );
      return normalizeTemplateCategory(data.body);
    },
  }),

  updateTemplateCategory: (): UseMutationOptions<TemplateCategory, Error, { id: number; name: string }, unknown> => ({
    mutationFn: async ({ id, name }) => {
      const { data } = await axiosInstance.patch<TemplateCategoryResponse>(
        `/template-categories/${id}`,
        { name },
      );
      return normalizeTemplateCategory(data.body);
    },
  }),

  deleteTemplateCategory: (): UseMutationOptions<void, Error, number, unknown> => ({
    mutationFn: async (id) => {
      await axiosInstance.delete(`/template-categories/${id}`);
    },
  }),
};

export default templates;
