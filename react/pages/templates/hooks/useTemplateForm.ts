import { ChangeEvent, useEffect, useRef, useState } from 'react';
import * as z from 'zod';
import { Template, LogoPosition, TemplateFieldInstructionKey, TemplateSection, DocumentSeparatorStyle } from '../../../types';
import { toDocumentSeparatorStyleValue } from '../../../utils/documentSeparatorStyle';
import {
    LogoAnalysis,
    analyzeLogoFile,
    resizeLogoFileToSpec,
} from '../../../utils/logoSpec';

const MAX_LOGO_SIZE = 10 * 1024 * 1024;
const DEFAULT_TEMPLATE_PROMPT = '회의 전사 내용을 선택한 템플릿 구성에 맞춰 회의록 JSON으로 작성하십시오.';

type HiddenAlwaysEnabledBaseFieldKey = 'useMeetingDate' | 'useAuthor';
export type TemplateBaseFieldKey = TemplateFieldInstructionKey | HiddenAlwaysEnabledBaseFieldKey;

interface BaseFieldState {
    key: TemplateBaseFieldKey;
    label: string;
    isEnabled: boolean;
    instruction: string;
}

interface OrderedSectionState extends TemplateSection {
    isDefault: boolean;
    baseKey?: TemplateBaseFieldKey;
}

const baseFieldDefinitions: { key: TemplateBaseFieldKey; label: string; defaultEnabled: boolean; stableId: string }[] = [
    { key: 'useMeetingDate', label: '회의일시', defaultEnabled: true, stableId: 'meetingDate' },
    { key: 'useAuthor', label: '작성자', defaultEnabled: true, stableId: 'author' },
    { key: 'useParticipants', label: '참석자', defaultEnabled: true, stableId: 'participants' },
    { key: 'useSummary', label: '주요요약', defaultEnabled: true, stableId: 'summary' },
    { key: 'useDecisions', label: '결정사항', defaultEnabled: true, stableId: 'decisions' },
    { key: 'useFutureSchedule', label: '향후일정', defaultEnabled: true, stableId: 'schedules' },
    { key: 'useMeetingContent', label: '회의내용', defaultEnabled: true, stableId: 'content' },
    { key: 'useRemarks', label: '비고', defaultEnabled: true, stableId: 'remarks' },
];

const hiddenAlwaysEnabledBaseKeys = new Set<TemplateBaseFieldKey>(['useMeetingDate', 'useAuthor']);

const isHiddenAlwaysEnabledBaseKey = (key: TemplateBaseFieldKey): boolean => hiddenAlwaysEnabledBaseKeys.has(key);

const defaultSectionNameToBaseKey: Record<string, TemplateBaseFieldKey> = baseFieldDefinitions.reduce<Record<string, TemplateBaseFieldKey>>((acc, definition) => {
    acc[definition.label.trim()] = definition.key;
    return acc;
}, {});

const normalizeSectionToken = (value: string): string => value.trim().toLowerCase().replace(/[\s_-]/g, '');

const defaultSectionTokenToBaseKey: Record<string, TemplateBaseFieldKey> = {
    overview: 'useMeetingOverview',
    meetingoverview: 'useMeetingOverview',
    content: 'useMeetingContent',
    meetingcontent: 'useMeetingContent',
    participants: 'useParticipants',
    summary: 'useSummary',
    majorsummary: 'useSummary',
    decisions: 'useDecisions',
    schedules: 'useFutureSchedule',
    futureschedule: 'useFutureSchedule',
    remarks: 'useRemarks',
    note: 'useRemarks',
    notes: 'useRemarks',
    memo: 'useRemarks',
    비고: 'useRemarks',
    author: 'useAuthor',
    title: 'useTitle',
    meetingdate: 'useMeetingDate',
};

const buildFieldInstructions = (
    template?: Template,
): Partial<Record<TemplateBaseFieldKey, string>> => ({
    useMeetingOverview: template?.fieldInstructions?.useMeetingOverview || '',
    useMeetingContent: template?.fieldInstructions?.useMeetingContent || '',
    useParticipants: template?.fieldInstructions?.useParticipants || '',
    useTitle: template?.fieldInstructions?.useTitle || '',
    useSummary: template?.fieldInstructions?.useSummary || '',
    useDecisions: template?.fieldInstructions?.useDecisions || '',
    useFutureSchedule: template?.fieldInstructions?.useFutureSchedule || '',
    useRemarks: template?.fieldInstructions?.useRemarks || '',
});

const buildDefaultSections = (template?: Template): OrderedSectionState[] => (
    baseFieldDefinitions
        .filter((definition) => !isHiddenAlwaysEnabledBaseKey(definition.key))
        .map((definition) => {
        let isEnabled = definition.defaultEnabled;
        if (template) {
            switch (definition.key) {
                case 'useMeetingOverview':
                    isEnabled = template.useMeetingOverview ?? definition.defaultEnabled;
                    break;
                case 'useAuthor':
                    isEnabled = template.useAuthor ?? definition.defaultEnabled;
                    break;
                case 'useMeetingContent':
                    isEnabled = template.useMeetingContent ?? definition.defaultEnabled;
                    break;
                case 'useParticipants':
                    isEnabled = template.useParticipants ?? definition.defaultEnabled;
                    break;
                case 'useTitle':
                    isEnabled = template.useTitle ?? definition.defaultEnabled;
                    break;
                case 'useSummary':
                    isEnabled = template.useSummary ?? definition.defaultEnabled;
                    break;
                case 'useDecisions':
                    isEnabled = template.useDecisions ?? definition.defaultEnabled;
                    break;
                case 'useFutureSchedule':
                    isEnabled = template.useFutureSchedule ?? definition.defaultEnabled;
                    break;
                case 'useRemarks':
                    isEnabled = template.useRemarks ?? definition.defaultEnabled;
                    break;
                case 'useMeetingDate':
                    isEnabled = template.useMeetingDate ?? definition.defaultEnabled;
                break;
            }
        }

        return {
            id: definition.stableId,
            name: definition.label,
            isEnabled,
            isDefault: true,
            baseKey: definition.key,
            instruction: template?.fieldInstructions?.[definition.key] || '',
        };
        })
);

const nextCustomSectionId = (sections: OrderedSectionState[]): string => {
    const customIndexMax = sections.reduce((maxValue, section) => {
        if (section.isDefault) {
            return maxValue;
        }
        const match = /^custom_(\d+)$/.exec(section.id);
        if (!match) {
            return maxValue;
        }
        const parsed = Number(match[1]);
        return Number.isFinite(parsed) ? Math.max(maxValue, parsed) : maxValue;
    }, -1);

    return `custom_${customIndexMax + 1}`;
};

const buildIntegratedSections = (template?: Template): OrderedSectionState[] => {
    const defaults = buildDefaultSections(template);
    if (!template) {
        return defaults;
    }

    const sourceSections = template.allSections || template.sections || [];
    if (!sourceSections.length) {
        return defaults;
    }

    const defaultByKey = new Map<TemplateBaseFieldKey, OrderedSectionState>();
    defaults.forEach((section) => {
        if (section.baseKey) {
            defaultByKey.set(section.baseKey, section);
        }
    });

    const orderedSections: OrderedSectionState[] = [];
    const includedDefaults = new Set<TemplateBaseFieldKey>();

    sourceSections.forEach((sourceSection, index) => {
        const normalizedName = sourceSection.name.trim();
        const idToken = normalizeSectionToken(sourceSection.id);
        const nameToken = normalizeSectionToken(normalizedName);
        const matchedBaseKey = defaultSectionTokenToBaseKey[idToken]
            || defaultSectionTokenToBaseKey[nameToken]
            || defaultSectionNameToBaseKey[normalizedName];

        if (matchedBaseKey) {
            const defaultSection = defaultByKey.get(matchedBaseKey);
            if (!defaultSection || includedDefaults.has(matchedBaseKey)) {
                return;
            }

            orderedSections.push({
                ...defaultSection,
                isEnabled: sourceSection.isEnabled,
                instruction: sourceSection.instruction || defaultSection.instruction,
            });
            includedDefaults.add(matchedBaseKey);
            return;
        }

        const fallbackId = sourceSection.id.trim() || `custom_${index}`;
        orderedSections.push({
            id: fallbackId,
            name: normalizedName || sourceSection.name,
            isEnabled: sourceSection.isEnabled,
            isDefault: false,
            instruction: sourceSection.instruction || '',
        });
    });

    defaults.forEach((defaultSection) => {
        if (!defaultSection.baseKey || includedDefaults.has(defaultSection.baseKey)) {
            return;
        }
        orderedSections.push(defaultSection);
    });

    return orderedSections;
};

const isBaseOrderedSection = (section: OrderedSectionState): section is OrderedSectionState & { baseKey: TemplateBaseFieldKey } => (
    section.isDefault && !!section.baseKey
);

const isInstructionFieldKey = (key: TemplateBaseFieldKey): key is TemplateFieldInstructionKey => (
    key !== 'useMeetingDate' && key !== 'useAuthor'
);

const buildInstructionVisibility = (
    sections: OrderedSectionState[],
    fieldInstructions: Partial<Record<TemplateBaseFieldKey, string>>,
): Record<string, boolean> => {
    const visibility: Record<string, boolean> = {
        useTitle: Boolean(fieldInstructions.useTitle?.trim()),
    };

    sections.forEach((section) => {
        if (section.isDefault && section.baseKey && isInstructionFieldKey(section.baseKey)) {
            visibility[section.id] = Boolean(fieldInstructions[section.baseKey]?.trim());
            return;
        }

        if (!section.isDefault) {
            visibility[section.id] = Boolean(section.instruction?.trim());
        }
    });

    return visibility;
};

export const useTemplateForm = (initialData?: Template) => {
    const [name, setName] = useState(initialData?.name || '');
    const [departmentName, setDepartmentName] = useState(initialData?.departmentName || '');
    const [companyHeaderCenterText, setCompanyHeaderCenterText] = useState(initialData?.companyHeaderCenterText || '');
    const [documentSeparatorStyle, setDocumentSeparatorStyle] = useState<DocumentSeparatorStyle>(initialData?.documentSeparatorStyle || 'solid');
    const [description, setDescription] = useState(initialData?.description || '');
    const [prompt, setPrompt] = useState(initialData?.prompt || DEFAULT_TEMPLATE_PROMPT);
    const [categoryId, setCategoryId] = useState(initialData?.categoryId ? String(initialData.categoryId) : '');
    
    // Logo State
    const [logoPreview, setLogoPreview] = useState<string>(initialData?.logoUrl || '');
    const [logoFile, setLogoFile] = useState<File | null>(null);
    const [logoPosition, setLogoPosition] = useState<LogoPosition>(initialData?.logoPosition || 'top-left');
    const [logoAnalysis, setLogoAnalysis] = useState<LogoAnalysis | null>(null);

    const [orderedSections, setOrderedSections] = useState<OrderedSectionState[]>(() => buildIntegratedSections(initialData));
    const [fieldInstructions, setFieldInstructions] = useState<Partial<Record<TemplateBaseFieldKey, string>>>(() => buildFieldInstructions(initialData));
    const [instructionVisibility, setInstructionVisibility] = useState<Record<string, boolean>>(() => (
        buildInstructionVisibility(buildIntegratedSections(initialData), buildFieldInstructions(initialData))
    ));

    const [customSectionInput, setCustomSectionInput] = useState('');

    // Initialize/Sync states when initialData changes
    useEffect(() => {
        if (initialData) {
            const nextOrderedSections = buildIntegratedSections(initialData);
            const nextFieldInstructions = buildFieldInstructions(initialData);
            setName(initialData.name || '');
            setDepartmentName(initialData.departmentName || '');
            setCompanyHeaderCenterText(initialData.companyHeaderCenterText || '');
            setDocumentSeparatorStyle(initialData.documentSeparatorStyle || 'solid');
            setDescription(initialData.description || '');
            setPrompt(initialData.prompt || DEFAULT_TEMPLATE_PROMPT);
            setCategoryId(initialData.categoryId ? String(initialData.categoryId) : '');
            setLogoPreview(initialData.logoUrl || '');
            setLogoPosition(initialData.logoPosition || 'top-left');
            setLogoAnalysis(null);
            setRecipients(initialData.recipients || []);
            setIsDefault(initialData.isDefault || false);

            setOrderedSections(nextOrderedSections);
            setFieldInstructions(nextFieldInstructions);
            setInstructionVisibility(buildInstructionVisibility(nextOrderedSections, nextFieldInstructions));
            setCustomSectionInput('');
        } else {
            const nextOrderedSections = buildIntegratedSections();
            const nextFieldInstructions = buildFieldInstructions();
            setOrderedSections(nextOrderedSections);
            setFieldInstructions(nextFieldInstructions);
            setInstructionVisibility(buildInstructionVisibility(nextOrderedSections, nextFieldInstructions));
            setCustomSectionInput('');
            setLogoAnalysis(null);
            setCategoryId('');
            setCompanyHeaderCenterText('');
            setDocumentSeparatorStyle('solid');
            setPrompt(DEFAULT_TEMPLATE_PROMPT);
        }
    }, [initialData]);

    const [recipients, setRecipients] = useState<string[]>(initialData?.recipients || []);
    const [recipientInput, setRecipientInput] = useState('');
    const [isDefault, setIsDefault] = useState(initialData?.isDefault || false);

    const authorEmail = initialData?.authorEmail || 'author@example.com';
    const fileInputRef = useRef<HTMLInputElement>(null);

    const baseFields: BaseFieldState[] = orderedSections
        .filter(isBaseOrderedSection)
        .map((section) => ({
            key: section.baseKey,
            label: section.name,
            isEnabled: section.isEnabled,
            instruction: isInstructionFieldKey(section.baseKey) ? fieldInstructions[section.baseKey] || '' : '',
        }));

    const customSections: TemplateSection[] = orderedSections.filter((section) => !section.isDefault);

    const toggleBaseField = (key: TemplateBaseFieldKey) => {
        setOrderedSections((prev) => prev.map((section) => {
            if (!isBaseOrderedSection(section) || section.baseKey !== key) {
                return section;
            }
            return {
                ...section,
                isEnabled: !section.isEnabled,
            };
        }));
    };

    const updateCustomSectionName = (id: string, newName: string) => {
        setOrderedSections((prev) => prev.map((section) => {
            if (section.isDefault || section.id !== id) {
                return section;
            }
            return {
                ...section,
                name: newName,
            };
        }));
    };

    const updateBaseFieldInstruction = (key: TemplateFieldInstructionKey, instruction: string) => {
        setFieldInstructions((prev) => ({
            ...prev,
            [key]: instruction,
        }));
    };

    const updateCustomSectionInstruction = (id: string, instruction: string) => {
        setOrderedSections((prev) => prev.map((section) => {
            if (section.isDefault || section.id !== id) {
                return section;
            }

            return {
                ...section,
                instruction,
            };
        }));
    };

    const confirmCustomSection = () => {
        const name = customSectionInput.trim();
        if (!name) return;
        const newId = nextCustomSectionId(orderedSections);
        setOrderedSections((prev) => {
            return [...prev, { id: newId, name, isEnabled: true, isDefault: false, instruction: '' }];
        });
        setInstructionVisibility((prev) => ({
            ...prev,
            [newId]: true,
        }));
        setCustomSectionInput('');
    };

    const removeCustomSection = (id: string) => {
        setOrderedSections((prev) => prev.filter((section) => section.isDefault || section.id !== id));
        setInstructionVisibility((prev) => {
            const nextVisibility = { ...prev };
            delete nextVisibility[id];
            return nextVisibility;
        });
    };

    const toggleInstructionVisibility = (key: string) => {
        setInstructionVisibility((prev) => ({
            ...prev,
            [key]: !prev[key],
        }));
    };

    const addRecipient = () => {
        const email = recipientInput.trim();
        const emailSchema = z.string().email();
        const isValid = emailSchema.safeParse(email).success;

        if (email && isValid && !recipients.includes(email)) {
            setRecipients([...recipients, email]);
            setRecipientInput('');
        }
    };

    const removeRecipient = (email: string) => {
        setRecipients(recipients.filter(r => r !== email));
    };

    const moveSection = (index: number, direction: 'up' | 'down') => {
        const destinationIndex = direction === 'up' ? index - 1 : index + 1;

        if (destinationIndex < 0 || destinationIndex >= orderedSections.length) {
            return;
        }

        const reorderedSections = Array.from(orderedSections);
        const [movedSection] = reorderedSections.splice(index, 1);
        reorderedSections.splice(destinationIndex, 0, movedSection);
        setOrderedSections(reorderedSections);
    };

    const handleLogoChange = async (e: ChangeEvent<HTMLInputElement>) => {
        const file = e.target.files?.[0];
        if (file) {
            if (file.size > MAX_LOGO_SIZE) {
                alert('파일 크기는 10MB를 초과할 수 없습니다.');
                if (fileInputRef.current) {
                    fileInputRef.current.value = '';
                }
                return;
            }

            try {
                const analysis = await analyzeLogoFile(file);
                const resized = await resizeLogoFileToSpec(file, analysis);
                setLogoAnalysis(analysis);
                setLogoFile(resized.file);

                const reader = new FileReader();
                reader.onloadend = () => setLogoPreview(reader.result as string);
                reader.readAsDataURL(file);
            } catch (error) {
                console.error('Logo processing failed:', error);
                alert('로고 이미지 처리 중 오류가 발생했습니다.');
                if (fileInputRef.current) {
                    fileInputRef.current.value = '';
                }
            }
        }
    };

    const getFormData = (): FormData => {
        const formData = new FormData();
        formData.append('name', name);
        formData.append('description', description || '양식에 대한 설명을 입력하세요');
        formData.append('prompt', prompt.trim() || DEFAULT_TEMPLATE_PROMPT);
        formData.append('departmentName', departmentName);
        formData.append('companyHeaderCenterText', companyHeaderCenterText);
        formData.append('documentSeparatorStyle', toDocumentSeparatorStyleValue(documentSeparatorStyle));
        formData.append('isDefault', String(isDefault));
        if (categoryId.trim()) {
            formData.append('categoryId', categoryId.trim());
        } else if (initialData) {
            formData.append('clearCategory', 'true');
        }
        
        // Log Position ENUM conversion
        const enumPosition = logoPosition.toUpperCase().replace(/-/g, '_');
        formData.append('logPosition', enumPosition);

        const baseFieldMap = orderedSections.reduce<Record<TemplateBaseFieldKey, boolean>>((acc, section) => {
            if (isBaseOrderedSection(section)) {
                acc[section.baseKey] = section.isEnabled;
            }
            return acc;
        }, {
            useMeetingOverview: false,
            useMeetingContent: false,
            useAuthor: true,
            useParticipants: false,
            useTitle: true,
            useSummary: false,
            useDecisions: false,
            useFutureSchedule: false,
            useRemarks: false,
            useMeetingDate: true,
        });

        baseFieldDefinitions.forEach(def => {
            formData.append(def.key, baseFieldMap[def.key] ? 'true' : 'false');
        });
        formData.append('useMeetingOverview', 'false');
        formData.append('useTitle', 'true');

        const customFields: Array<{ name: string; type: string; required: boolean; instruction?: string }> = [];
        const trimmedFieldInstructions = Object.entries(fieldInstructions).reduce<Partial<Record<TemplateFieldInstructionKey, string>>>((acc, [key, value]) => {
            const normalizedValue = value?.trim();
            if (normalizedValue) {
                acc[key as TemplateFieldInstructionKey] = normalizedValue;
            }
            return acc;
        }, {});

        orderedSections.forEach(section => {
            if (section.isDefault) {
                return;
            }
            if (section.name.trim()) {
                customFields.push({
                    name: section.name.trim(),
                    type: 'text',
                    required: false,
                    instruction: section.instruction?.trim() || undefined,
                });
            }
        });

        formData.append('fieldsSchemaJsonString', JSON.stringify(customFields));
        formData.append('fieldInstructionsJson', JSON.stringify(trimmedFieldInstructions));
        const orderedSectionNames = orderedSections
            .map((section) => section.name.trim())
            .filter((name) => Boolean(name));
        formData.append('ordersJson', JSON.stringify(orderedSectionNames));
        
        if (logoFile) {
            formData.append('logoFile', logoFile);
        }

        if (recipients.length > 0) {
            formData.append('emailRecipientsJson', JSON.stringify(recipients));
        }

        return formData;
    };

        return {
            state: {
                name,
                departmentName,
                companyHeaderCenterText,
                documentSeparatorStyle,
                description,
                prompt,
                categoryId,
                logoPreview,
                logoPosition,
                logoAnalysis,
                orderedSections,
                baseFields,
                customSections,
                fieldInstructions,
                instructionVisibility,
                customSectionInput,
                recipients,
                recipientInput,
                isDefault,
                authorEmail,
            },
        actions: {
            setName,
            setDepartmentName,
            setCompanyHeaderCenterText,
            setDocumentSeparatorStyle,
            setDescription,
            setPrompt,
            setCategoryId,
            setLogoPosition,
            setOrderedSections,
            setCustomSectionInput,
            setRecipientInput,
            setIsDefault,
            toggleBaseField,
            updateCustomSectionName,
            updateBaseFieldInstruction,
            updateCustomSectionInstruction,
            toggleInstructionVisibility,
            confirmCustomSection,
            removeCustomSection,
            moveSection,
            addRecipient,
            removeRecipient,
            handleLogoChange
        },
        refs: {
            fileInputRef
        },
        getFormData
    };
};
