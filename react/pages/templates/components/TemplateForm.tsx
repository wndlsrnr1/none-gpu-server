import React, { useEffect, useRef, useState } from 'react';
import { ChevronDown, ChevronUp, PencilLine, Plus, Upload, X } from 'lucide-react';
import * as z from 'zod';

import { Template, TemplateCategory, LogoPosition, TemplateFieldInstructionKey } from '../../../types';
import { useTemplateForm } from '../hooks/useTemplateForm';
import { useAuth } from '../../../auth/AuthProvider';
import { getLogoRatioMessage, getSavedLogoRatioMessage, LOGO_SPEC } from '@/utils/logoSpec';
import { TemplateCategoryModal } from './TemplateCategoryModal';
import { TemplateCategoryManagementView } from './TemplateCategoryManagementView';
import { DOCUMENT_SEPARATOR_STYLE_OPTIONS, getDocumentSeparatorStyle, normalizeDocumentSeparatorStyle } from '../../../utils/documentSeparatorStyle';

interface TemplateFormProps {
  initialData?: Template;
  onSave: (formData: FormData) => void;
  onCancel: () => void;
  actionLayout?: 'floating' | 'inline';
  categories?: TemplateCategory[];
  onCreateCategory?: (name: string) => Promise<TemplateCategory>;
  onUpdateCategory?: (id: number, name: string) => Promise<TemplateCategory>;
  onDeleteCategory?: (id: number) => Promise<void>;
}

const TEMPLATE_ASSET_BASE_PATH = '/assets/templates';

export const TemplateForm: React.FC<TemplateFormProps> = ({
  initialData,
  onSave,
  onCancel,
  actionLayout = 'floating',
  categories = [],
  onCreateCategory,
  onUpdateCategory,
  onDeleteCategory,
}) => {
  const { user } = useAuth();
  const { state, actions, refs, getFormData } = useTemplateForm(initialData);
  const customInputRef = useRef<HTMLInputElement>(null);
  const [isCategoryModalOpen, setIsCategoryModalOpen] = useState(false);
  const [isCategoryManagementOpen, setIsCategoryManagementOpen] = useState(false);
  const [editingCategory, setEditingCategory] = useState<TemplateCategory | null>(null);
  const [isCategorySelectionEnabled, setIsCategorySelectionEnabled] = useState(true);
  const selectedCategoryId = state.categoryId || '';
  const canCreateCategory = typeof onCreateCategory === 'function';
  const canEditCategory = typeof onUpdateCategory === 'function';
  const canManageCategories =
    typeof onCreateCategory === 'function'
    && typeof onUpdateCategory === 'function'
    && typeof onDeleteCategory === 'function';
  const isInlineActionLayout = actionLayout === 'inline';
  const isRecipientInputValid = z.string().email().safeParse(state.recipientInput.trim()).success;

  useEffect(() => {
    setIsCategorySelectionEnabled(true);
  }, [initialData]);

  const onValidSubmit = (): void => {
    if (!state.name.trim()) {
      alert('양식 이름을 입력해주세요.');
      return;
    }

    onSave(getFormData());
  };

  const handleLogoPositionBtn = (event: React.MouseEvent, positionId: LogoPosition): void => {
    event.preventDefault();
    actions.setLogoPosition(positionId);
  };

  const handleSeparatorStyleChange = (event: React.ChangeEvent<HTMLSelectElement>): void => {
    actions.setDocumentSeparatorStyle(normalizeDocumentSeparatorStyle(event.target.value));
  };

  const positionMap: { id: LogoPosition; label: string }[] = [
    { id: 'top-left', label: '상단 좌' },
    { id: 'top-center', label: '상단 중' },
    { id: 'top-right', label: '상단 우' },
    { id: 'bottom-left', label: '하단 좌' },
    { id: 'bottom-center', label: '하단 중' },
    { id: 'bottom-right', label: '하단 우' },
  ];

  return (
    <>
      <form
        onSubmit={(event) => {
          event.preventDefault();
          onValidSubmit();
        }}
        className="flex w-full flex-col bg-white tracking-[-0.02em]"
      >
      <section className="flex flex-col gap-[1.5rem] bg-white px-[1.25rem] py-[1.5rem]">
        <div className="flex h-[2rem] items-center gap-[0.625rem]">
          <span className="flex h-[2rem] w-[2rem] shrink-0 items-center justify-center rounded-[0.5rem] bg-[#EAF2FF] text-[1.125rem] font-semibold leading-[1.4375rem] text-[#2B7FFF]">
            1
          </span>
          <h2 className="min-w-0 flex-1 text-[1.25rem] font-semibold leading-[1.625rem] text-[#121926]">
            회사 로고 입력
          </h2>
        </div>

        <div className="flex flex-col gap-[0.5rem]">
          <label className="text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]">
            로고 업로드
          </label>
          <button
            type="button"
            onClick={() => refs.fileInputRef.current?.click()}
            className="group relative flex h-[6.875rem] w-full items-center justify-center overflow-hidden rounded-[0.5rem] border border-dashed border-[#CDD5DF] bg-[#FCFCFD] transition hover:bg-[#F8FAFC]"
          >
            {state.logoPreview ? (
              <>
                <img src={state.logoPreview} className="h-full w-full object-contain p-[0.75rem]" alt="회사 로고 미리보기" />
                <span className="absolute inset-0 flex items-center justify-center bg-black/35 text-[0.875rem] font-semibold leading-[1.125rem] text-white opacity-0 transition group-hover:opacity-100">
                  변경하기
                </span>
              </>
            ) : (
              <span className="inline-flex h-[2.125rem] items-center justify-center gap-[0.25rem] rounded-[0.5rem] bg-[#2B7FFF] px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)]">
                <Upload className="h-[1rem] w-[1rem]" aria-hidden="true" />
                파일 선택
              </span>
            )}
            <input
              type="file"
              ref={refs.fileInputRef}
              className="hidden"
              accept="image/*"
              onChange={actions.handleLogoChange}
            />
          </button>
          {!state.logoAnalysis ? (
            <p className="w-full max-w-[16rem] text-[0.75rem] font-normal leading-[0.9375rem] text-[#697586]">
              권장 로고 규격: 35 x 12mm (파일 크기 최대 10mb)
              <br />
              저장시 세로 12mm 기준으로 비율 유지 저장됩니다.
              <br />
              1:1 이미지는 142 x 142px로 저장
            </p>
          ) : (
            <p className="w-full max-w-[16rem] text-[0.75rem] font-normal leading-[0.9375rem] text-[#697586]">
              {getLogoRatioMessage(state.logoAnalysis)}
              {!state.logoAnalysis.isWithinTolerance && ` 세로 ${LOGO_SPEC.targetMm.height}mm 기준으로 저장됩니다.`}
              <br />
              {getSavedLogoRatioMessage(state.logoAnalysis)}
            </p>
          )}
        </div>

        <div className="flex flex-col gap-[0.5rem]">
          <span className="text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]">로고 배치</span>
          <div className="grid grid-cols-3 gap-[0.5rem]">
            {positionMap.map((position) => {
              const isSelected = state.logoPosition === position.id;
              return (
                <button
                  key={position.id}
                  type="button"
                  onClick={(event) => handleLogoPositionBtn(event, position.id)}
                  className={`flex h-[3.25rem] min-w-[3.375rem] items-center justify-center gap-[0.125rem] rounded-[0.5rem] border px-[0.75rem] py-[0.5rem] text-center text-[1rem] font-medium leading-[1.25rem] transition ${
                    isSelected
                      ? 'border-[#2B7FFF] bg-[#EAF2FF] text-[#2B7FFF]'
                      : 'border-[#E3E8EF] bg-white text-[#4B5565]'
                  }`}
                >
                  {isSelected && (
                    <img
                      src={`${TEMPLATE_ASSET_BASE_PATH}/check-blue.svg`}
                      alt=""
                      aria-hidden="true"
                      className="h-[0.875rem] w-[0.875rem]"
                    />
                  )}
                  {position.label}
                </button>
              );
            })}
          </div>
        </div>
      </section>

      <div className="h-[0.5rem] w-full bg-[#EEF2F6]" />

      <section className="flex flex-col gap-[1.5rem] bg-white px-[1.25rem] py-[1.5rem]">
        <div className="flex h-[2rem] items-center gap-[0.625rem]">
          <span className="flex h-[2rem] w-[2rem] shrink-0 items-center justify-center rounded-[0.5rem] bg-[#EAF2FF] text-[1.125rem] font-semibold leading-[1.4375rem] text-[#2B7FFF]">
            2
          </span>
          <h2 className="min-w-0 flex-1 text-[1.25rem] font-semibold leading-[1.625rem] text-[#121926]">
            회사정보 입력
          </h2>
        </div>

        <div className="flex flex-col gap-[0.375rem]">
          <label htmlFor="company-header-center" className="text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]">중앙 문구</label>
          <input
            id="company-header-center"
            value={state.companyHeaderCenterText}
            onChange={(event) => actions.setCompanyHeaderCenterText(event.target.value)}
            placeholder="예) 플레이콘 회의 기록 문서"
            className="h-[2.75rem] w-full rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF]"
          />
        </div>
      </section>

      <div className="h-[0.5rem] w-full bg-[#EEF2F6]" />

      <section className="flex flex-col gap-[1.5rem] bg-white px-[1.25rem] py-[1.5rem]">
        <div className="flex h-[2rem] items-center gap-[0.625rem]">
          <span className="flex h-[2rem] w-[2rem] shrink-0 items-center justify-center rounded-[0.5rem] bg-[#EAF2FF] text-[1.125rem] font-semibold leading-[1.4375rem] text-[#2B7FFF]">
            3
          </span>
          <h2 className="min-w-0 flex-1 text-[1.25rem] font-semibold leading-[1.625rem] text-[#121926]">
            구분선 입력
          </h2>
        </div>

        <div className="flex flex-col gap-[0.5rem]">
          <label htmlFor="separator-style-select" className="text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]">구분선 스타일</label>
          <select
            id="separator-style-select"
            value={state.documentSeparatorStyle}
            onChange={handleSeparatorStyleChange}
            data-testid="separator-style-select"
            className="h-[2.75rem] w-full rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none focus:border-[#2B7FFF]"
          >
            {DOCUMENT_SEPARATOR_STYLE_OPTIONS.map((style) => (
              <option key={style.id} value={style.id}>
                {style.label}
              </option>
            ))}
          </select>
          <div
            data-testid="separator-style-preview"
            className="h-[2px] w-full"
            style={getDocumentSeparatorStyle(state.documentSeparatorStyle)}
            aria-hidden="true"
          />
        </div>
      </section>

      <div className="h-[0.5rem] w-full bg-[#EEF2F6]" />

      <section className="flex flex-col gap-[1.5rem] bg-white px-[1.25rem] py-[1.5rem]">
        <div className="flex h-[2rem] items-center gap-[0.625rem]">
          <span className="flex h-[2rem] w-[2rem] shrink-0 items-center justify-center rounded-[0.5rem] bg-[#EAF2FF] text-[1.125rem] font-semibold leading-[1.4375rem] text-[#2B7FFF]">
            4
          </span>
          <h2 className="text-[1.25rem] font-semibold leading-[1.625rem] text-[#121926]">기본 정보</h2>
        </div>

        <div className="flex flex-col gap-[0.375rem]">
          <label htmlFor="template-name" className="text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]">회의록 이름</label>
          <input
            id="template-name"
            value={state.name}
            onChange={(event) => actions.setName(event.target.value)}
            placeholder="예) 프로젝트 회의"
            className="h-[2.75rem] w-full rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF]"
          />
        </div>

        <div className="flex flex-col gap-[0.375rem]">
          <label htmlFor="template-department" className="text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]">부서</label>
          <input
            id="template-department"
            value={state.departmentName}
            onChange={(event) => actions.setDepartmentName(event.target.value)}
            placeholder="예) 개발팀"
            className="h-[2.75rem] w-full rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF]"
          />
        </div>

        <div className="flex flex-col gap-[0.375rem]">
          <label htmlFor="template-description" className="text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]">설명</label>
          <textarea
            id="template-description"
            value={state.description}
            onChange={(event) => actions.setDescription(event.target.value)}
            placeholder="양식에 대한 설명을 입력하세요"
            className="min-h-[9.625rem] w-full resize-y rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[0.9375rem] font-normal leading-[1.40625rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF]"
          />
        </div>

        <textarea
          value={state.prompt}
          onChange={(event) => actions.setPrompt(event.target.value)}
          data-testid="template-prompt-input"
          aria-label="유저 메시지"
          className="sr-only"
          tabIndex={-1}
        />
      </section>

      <div className="h-[0.5rem] w-full bg-[#EEF2F6]" />

      <section className="flex flex-col gap-[1.5rem] bg-white px-[1.25rem] py-[1.5rem]">
        <div className="flex min-h-[2.125rem] items-center gap-[0.625rem]">
          <span className="flex h-[2rem] w-[2rem] shrink-0 items-center justify-center rounded-[0.5rem] bg-[#EAF2FF] text-[1.125rem] font-semibold leading-[1.4375rem] text-[#2B7FFF]">
            5
          </span>
          <h2 className="min-w-0 flex-1 text-[1.25rem] font-semibold leading-[1.625rem] text-[#121926]">항목 구성</h2>
          <button
            type="button"
            onClick={() => customInputRef.current?.focus()}
            className="flex h-[2.125rem] shrink-0 items-center justify-center gap-[0.25rem] rounded-[0.5rem] bg-[#2B7FFF] px-[0.75rem] py-[0.5rem] text-[0.875rem] font-semibold leading-[1.125rem] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)]"
          >
            <img src={`${TEMPLATE_ASSET_BASE_PATH}/plus-small.svg`} alt="" aria-hidden="true" className="h-[1rem] w-[1rem]" />
            항목 추가
          </button>
        </div>

        <div className="flex flex-col gap-[0.375rem]">
          <label htmlFor="add-section-input" className="text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]">항목 추가</label>
          <div className="flex h-[2.75rem] items-center gap-[0.25rem]">
            <input
              id="add-section-input"
              ref={customInputRef}
              value={state.customSectionInput}
              onChange={(event) => actions.setCustomSectionInput(event.target.value)}
              onKeyDown={(event) => {
                if (event.key === 'Enter') {
                  if (event.nativeEvent.isComposing || event.nativeEvent.keyCode === 229) {
                    return;
                  }
                  event.preventDefault();
                  actions.confirmCustomSection();
                }
              }}
              placeholder="항목 이름 입력"
              data-testid="add-section-input"
              className="h-[2.75rem] min-w-0 flex-1 rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF]"
            />
            <button
              type="button"
              onClick={actions.confirmCustomSection}
              disabled={!state.customSectionInput.trim()}
              data-testid="add-section-button"
              className="flex h-[2.5rem] w-[4rem] shrink-0 items-center justify-center rounded-[0.5rem] border border-[#9DC4FF] bg-white px-[1rem] py-[0.625rem] text-[1rem] font-semibold leading-[1.25rem] text-[#2B7FFF] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition disabled:border-[#E3E8EF] disabled:text-[#9AA4B2]"
            >
              추가
            </button>
          </div>
        </div>

        <div
          className="flex min-h-[5.25rem] flex-col gap-[0.5625rem] rounded-[0.75rem] border border-[#E3E8EF] bg-[#FCFCFD] p-[1rem]"
          data-testid="fixed-title-section-row"
        >
          <div className="flex h-[1.375rem] items-center gap-[0.625rem]">
            <img src={`${TEMPLATE_ASSET_BASE_PATH}/lock-01.svg`} alt="" aria-hidden="true" className="h-[1.25rem] w-[1.25rem]" />
            <span className="text-[1.0625rem] font-semibold leading-[1.375rem] text-[#121926]">회의 제목</span>
          </div>
          <p className="text-[0.875rem] font-medium leading-[1.3125rem] text-[#4B5565]">
            회의 제목은 자동 생성되며 수정 가능합니다.
          </p>
          <button
            type="button"
            data-testid="section-instruction-toggle-useTitle"
            className="sr-only"
            tabIndex={-1}
            aria-hidden="true"
          >
            작성 지침 안내
          </button>
        </div>

        <div
          className="flex flex-col gap-[0.75rem]"
          data-testid="template-sections-list"
        >
          {state.orderedSections.map((section, index) => {
            const instructionVisible = Boolean(state.instructionVisibility[section.id]);
            const isBaseInstruction = section.isDefault && section.baseKey !== 'useMeetingDate' && section.baseKey !== 'useAuthor';

            return (
              <article
                key={section.id}
                data-testid={`section-item-${section.id}`}
                className="flex flex-col gap-[0.875rem] rounded-[0.75rem] border border-[#E3E8EF] bg-[#FCFCFD] p-[1rem] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition"
              >
                <div className="flex min-h-[1.875rem] items-center gap-[0.625rem]">
                  {section.isDefault ? (
                    <label className="flex min-w-0 flex-1 cursor-pointer items-center gap-[0.5rem]">
                      <span className={`flex h-[1.25rem] w-[1.25rem] shrink-0 items-center justify-center rounded-[0.375rem] ${section.isEnabled ? 'bg-[#2B7FFF]' : 'border border-[#E3E8EF] bg-white'}`}>
                        {section.isEnabled && (
                          <svg className="h-[0.875rem] w-[0.875rem] text-white" fill="none" viewBox="0 0 14 14" aria-hidden="true">
                            <path d="M11.667 3.5L5.25 9.917L2.333 7" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
                          </svg>
                        )}
                      </span>
                      <input
                        type="checkbox"
                        className="sr-only"
                        checked={section.isEnabled}
                        onChange={() => actions.toggleBaseField(section.baseKey!)}
                        data-testid={`section-toggle-${section.id}`}
                      />
                      <span className="min-w-0 flex-1 text-[1.0625rem] font-semibold leading-[1.375rem] text-[#121926]">
                        {section.name}
                      </span>
                    </label>
                  ) : (
                    <div className="flex min-w-0 flex-1 items-center gap-[0.5rem]">
                      <button
                        type="button"
                        onClick={() => actions.removeCustomSection(section.id)}
                        className="flex h-[1.875rem] w-[1.875rem] shrink-0 items-center justify-center rounded-[0.5rem] bg-[#FEF3F2]"
                        aria-label="항목 삭제"
                        data-testid={`section-delete-${section.id}`}
                      >
                        <img
                          src={`${TEMPLATE_ASSET_BASE_PATH}/trash-03.svg`}
                          alt=""
                          aria-hidden="true"
                          className="h-[0.875rem] w-[0.875rem]"
                        />
                      </button>
                      <input
                        value={section.name}
                        onChange={(event) => actions.updateCustomSectionName(section.id, event.target.value)}
                        placeholder="항목 이름을 입력하세요"
                        data-testid={`section-input-${section.id}`}
                        className="min-w-0 flex-1 bg-transparent text-[1.0625rem] font-semibold leading-[1.375rem] text-[#121926] outline-none placeholder:text-[#9AA4B2]"
                      />
                    </div>
                  )}

                  <div className="ml-auto flex h-[1.875rem] shrink-0 items-center gap-[0.375rem]">
                    <button
                      type="button"
                      onClick={() => actions.moveSection(index, 'up')}
                      disabled={index === 0}
                      className="flex h-[1.875rem] w-[1.875rem] items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] disabled:text-[#CDD5DF]"
                      aria-label="항목 위로 이동"
                      data-testid={`section-move-left-${section.id}`}
                    >
                      <ChevronUp className="h-[0.875rem] w-[0.875rem]" aria-hidden="true" />
                    </button>
                    <button
                      type="button"
                      onClick={() => actions.moveSection(index, 'down')}
                      disabled={index === state.orderedSections.length - 1}
                      className="flex h-[1.875rem] w-[1.875rem] items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] disabled:text-[#CDD5DF]"
                      aria-label="항목 아래로 이동"
                      data-testid={`section-move-right-${section.id}`}
                    >
                      <ChevronDown className="h-[0.875rem] w-[0.875rem]" aria-hidden="true" />
                    </button>
                  </div>
                </div>

                <div className="h-[1px] w-full bg-[#EEF2F6]" />

                <div className="flex flex-col gap-[0.5rem]">
                  <div className="flex h-[1.3125rem] items-center justify-between gap-[0.375rem]">
                    <span className="text-[0.875rem] font-medium leading-[1.3125rem] text-[#4B5565]">작성지침</span>
                    <button
                      type="button"
                      onClick={() => actions.toggleInstructionVisibility(section.id)}
                      aria-expanded={instructionVisible}
                      aria-label="작성 지침 안내"
                      data-testid={`section-instruction-toggle-${section.id}`}
                      className="flex h-[1.25rem] w-[2.25rem] items-center"
                    >
                      <img
                        src={`${TEMPLATE_ASSET_BASE_PATH}/${instructionVisible ? 'toggle-on.svg' : 'toggle-off.svg'}`}
                        alt=""
                        aria-hidden="true"
                        className="h-[1.25rem] w-[2.25rem]"
                      />
                    </button>
                  </div>
                  {instructionVisible && (
                    <textarea
                      value={isBaseInstruction ? state.fieldInstructions[section.baseKey as TemplateFieldInstructionKey] || '' : section.instruction || ''}
                      onChange={(event) => {
                        if (isBaseInstruction) {
                          actions.updateBaseFieldInstruction(section.baseKey as TemplateFieldInstructionKey, event.target.value);
                          return;
                        }
                        actions.updateCustomSectionInstruction(section.id, event.target.value);
                      }}
                      placeholder={section.isDefault ? '예) 프로젝트 회의' : '예) 이 항목의 작성 기준을 입력하세요'}
                      data-testid={isBaseInstruction ? `section-instruction-${section.baseKey}` : `section-instruction-${section.id}`}
                      className="h-[2.75rem] w-full resize-y rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF]"
                    />
                  )}
                </div>
              </article>
            );
          })}
          {state.orderedSections.length === 0 && (
            <p className="text-[0.875rem] font-medium leading-[1.125rem] text-[#697586]">항목이 없습니다.</p>
          )}
        </div>
      </section>

      <div className="h-[0.5rem] w-full bg-[#EEF2F6]" />

      <section className="flex flex-col gap-[1.5rem] bg-white px-[1.25rem] py-[1.5rem]">
        <div className="flex h-[2rem] items-center gap-[0.625rem]">
          <span className="flex h-[2rem] w-[2rem] shrink-0 items-center justify-center rounded-[0.5rem] bg-[#EAF2FF] text-[1.125rem] font-semibold leading-[1.4375rem] text-[#2B7FFF]">
            6
          </span>
          <h2 className="min-w-0 flex-1 text-[1.25rem] font-semibold leading-[1.625rem] text-[#121926]">
            이메일 발송 설정
          </h2>
        </div>

        <div className="flex flex-col gap-[0.375rem]">
          <label htmlFor="template-author" className="text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]">작성자명</label>
          <input
            id="template-author"
            value={user?.name || '사용자'}
            disabled
            className="h-[2.75rem] w-full rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none disabled:opacity-100"
          />
        </div>

        <div className="flex flex-col gap-[0.75rem]">
          <div className="flex flex-col gap-[0.375rem]">
            <label htmlFor="recipient-input" className="text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]">회의록 수신 이메일</label>
            <div className="flex h-[2.75rem] items-center gap-[0.25rem]">
              <input
                id="recipient-input"
                value={state.recipientInput}
                onChange={(event) => actions.setRecipientInput(event.target.value)}
                onKeyDown={(event) => {
                  if (event.key === 'Enter') {
                    if (event.nativeEvent.isComposing || event.nativeEvent.keyCode === 229) {
                      return;
                    }
                    event.preventDefault();
                    actions.addRecipient();
                  }
                }}
                placeholder="입력 후 Enter"
                className={`h-[2.75rem] min-w-0 flex-1 rounded-[0.5rem] border bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF] ${
                  state.recipientInput && !isRecipientInputValid ? 'border-[#F97066]' : 'border-[#E3E8EF]'
                }`}
              />
              <button
                type="button"
                onClick={actions.addRecipient}
                disabled={!state.recipientInput || !isRecipientInputValid}
                className="flex h-[2.5rem] w-[4rem] shrink-0 items-center justify-center rounded-[0.5rem] border border-[#9DC4FF] bg-white px-[1rem] py-[0.625rem] text-[1rem] font-semibold leading-[1.25rem] text-[#2B7FFF] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition disabled:border-[#E3E8EF] disabled:text-[#9AA4B2]"
              >
                추가
              </button>
            </div>
          </div>

          <div
            className={`flex min-h-[11.25rem] w-full flex-wrap gap-[0.625rem] rounded-[0.5rem] border border-[#E3E8EF] bg-[#FCFCFD] p-[0.75rem] ${
              state.recipients.length === 0
                ? 'content-center items-center justify-center'
                : 'content-start items-start justify-start'
            }`}
          >
            {state.recipients.length === 0 ? (
              <p className="text-center text-[0.8125rem] font-normal leading-[1.0625rem] text-[#9AA4B2]">
                추가된 이메일이 없습니다.
              </p>
            ) : (
              state.recipients.map((email) => {
                const isValidEmail = z.string().email().safeParse(email).success;
                return (
                  <span
                    key={email}
                    className={`inline-flex h-[1.875rem] max-w-full items-center gap-[0.375rem] rounded-[0.5rem] border px-[0.5rem] text-[0.875rem] font-normal leading-[1.125rem] ${
                      isValidEmail
                        ? 'border-[#E3E8EF] bg-white text-[#4B5565]'
                        : 'border-[#F97066] bg-[#FEF3F2] text-[#B42318]'
                    }`}
                  >
                    <span className="min-w-0 truncate">{email}</span>
                    <button type="button" onClick={() => actions.removeRecipient(email)} className="shrink-0 text-[#9AA4B2]">
                      <X className="h-[0.875rem] w-[0.875rem]" aria-hidden="true" />
                      <span className="sr-only">이메일 삭제</span>
                    </button>
                  </span>
                );
              })
            )}
          </div>
        </div>
      </section>

      <div className="h-[0.5rem] w-full bg-[#EEF2F6]" />

      <section className="flex flex-col gap-[1.25rem] bg-white px-[1.25rem] py-[1.5rem]">
        <label className="flex h-[1.25rem] cursor-pointer items-center gap-[0.5rem]">
          <span className={`flex h-[1.25rem] w-[1.25rem] shrink-0 items-center justify-center rounded-[0.375rem] ${state.isDefault ? 'bg-[#2B7FFF]' : 'border border-[#E3E8EF] bg-white'}`}>
            {state.isDefault && (
              <svg className="h-[0.875rem] w-[0.875rem] text-white" fill="none" viewBox="0 0 14 14" aria-hidden="true">
                <path d="M11.667 3.5L5.25 9.917L2.333 7" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
              </svg>
            )}
          </span>
          <input
            type="checkbox"
            className="sr-only"
            checked={state.isDefault}
            onChange={(event) => actions.setIsDefault(event.target.checked)}
          />
          <span className="text-[1rem] font-medium leading-[1.25rem] text-[#121926]">기본 양식으로 설정</span>
        </label>

        <div className="flex flex-col gap-[0.8125rem]">
          <label className="flex h-[1.25rem] cursor-pointer items-center gap-[0.5rem]">
            <span className={`flex h-[1.25rem] w-[1.25rem] shrink-0 items-center justify-center rounded-[0.375rem] ${isCategorySelectionEnabled ? 'bg-[#2B7FFF]' : 'border border-[#E3E8EF] bg-white'}`}>
              {isCategorySelectionEnabled && (
                <svg className="h-[0.875rem] w-[0.875rem] text-white" fill="none" viewBox="0 0 14 14" aria-hidden="true">
                  <path d="M11.667 3.5L5.25 9.917L2.333 7" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
                </svg>
              )}
            </span>
            <input
              type="checkbox"
              className="sr-only"
              checked={isCategorySelectionEnabled}
              onChange={(event) => {
                setIsCategorySelectionEnabled(event.target.checked);
                if (!event.target.checked) {
                  actions.setCategoryId('');
                }
              }}
            />
            <span className="text-[1rem] font-medium leading-[1.25rem] text-[#121926]">카테고리 추가</span>
          </label>

          {isCategorySelectionEnabled && (
            <div className="flex flex-wrap gap-[0.5rem]">
              <button
                type="button"
                onClick={() => actions.setCategoryId('')}
                className={`flex h-[2.25rem] min-w-[3.375rem] items-center justify-center gap-[0.3125rem] rounded-[0.5rem] border px-[0.75rem] py-[0.5rem] text-[1rem] font-medium leading-[1.25rem] ${
                  selectedCategoryId === ''
                    ? 'border-[#2B7FFF] bg-[#EAF2FF] text-[#2B7FFF]'
                    : 'border-[#E3E8EF] bg-white text-[#4B5565]'
                }`}
              >
                미분류
              </button>
              {categories.map((category) => {
                const categoryId = String(category.id);
                const isSelected = selectedCategoryId === categoryId;
                return (
                  <div
                    key={category.id}
                    className={`flex h-[2.25rem] min-w-[3.375rem] items-center justify-center rounded-[0.5rem] border text-[1rem] font-medium leading-[1.25rem] ${
                      isSelected
                        ? 'border-[#2B7FFF] bg-[#EAF2FF] text-[#2B7FFF]'
                        : 'border-[#E3E8EF] bg-white text-[#4B5565]'
                    }`}
                  >
                    <button
                      type="button"
                      onClick={() => actions.setCategoryId(categoryId)}
                      className="flex h-full min-w-0 items-center justify-center rounded-l-[0.5rem] py-[0.5rem] pl-[0.75rem] pr-[0.3125rem]"
                    >
                      <span className="max-w-[8.5rem] truncate">{category.name}</span>
                    </button>
                    {canEditCategory && (
                      <button
                        type="button"
                        onClick={() => setEditingCategory(category)}
                        aria-label={`${category.name} 카테고리 수정`}
                        className="flex h-full w-[1.9375rem] shrink-0 items-center justify-center rounded-r-[0.5rem] pr-[0.75rem]"
                      >
                        <PencilLine className="h-[1rem] w-[1rem] shrink-0" strokeWidth={1.75} aria-hidden="true" />
                      </button>
                    )}
                  </div>
                );
              })}
              {canCreateCategory && (
                <button
                  type="button"
                  onClick={() => setIsCategoryModalOpen(true)}
                  className="flex h-[2.25rem] min-w-[3.375rem] items-center justify-center gap-[0.3125rem] rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.75rem] py-[0.5rem] text-[1rem] font-medium leading-[1.25rem] text-[#4B5565]"
                >
                  <Plus className="h-[1rem] w-[1rem] shrink-0 text-[#9AA4B2]" strokeWidth={2} aria-hidden="true" />
                  새 카테고리 추가
                </button>
              )}
              {canManageCategories && (
                <button
                  type="button"
                  onClick={() => setIsCategoryManagementOpen(true)}
                  className="flex h-[2.25rem] min-w-[3.375rem] items-center justify-center rounded-[0.5rem] bg-[#EEF2F6] px-[0.75rem] py-[0.5rem] text-[1rem] font-medium leading-[1.25rem] text-[#4B5565]"
                >
                  카테고리 수정/삭제
                </button>
              )}
            </div>
          )}
        </div>
      </section>

      <footer className="sticky bottom-0 z-20 w-full bg-white">
        <div className="flex h-[4.6875rem] w-full items-center gap-[0.75rem] px-[1rem] pb-[0.75rem] pt-[0.5rem]">
          <button
            type="button"
            onClick={onCancel}
            className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[1rem] py-[0.625rem] text-[1rem] font-semibold leading-[1.25rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)]"
          >
            취소
          </button>
          <button
            type="submit"
            data-testid={isInlineActionLayout ? 'template-form-inline-mobile-actions' : 'template-form-mobile-actions'}
            aria-label="저장"
            className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] active:scale-[0.98]"
          >
            확인
          </button>
        </div>
      </footer>

      </form>

      {onCreateCategory && (
        <TemplateCategoryModal
          isOpen={isCategoryModalOpen}
          mode="create"
          onClose={() => setIsCategoryModalOpen(false)}
          onCreate={onCreateCategory}
          onCreated={(category) => actions.setCategoryId(String(category.id))}
        />
      )}

      {canEditCategory && (
        <TemplateCategoryModal
          isOpen={Boolean(editingCategory)}
          mode="edit"
          category={editingCategory}
          onClose={() => setEditingCategory(null)}
          onUpdate={onUpdateCategory}
        />
      )}

      {canManageCategories && isCategoryManagementOpen && (
        <div className="fixed inset-0 z-[90] overflow-y-auto bg-white">
          <TemplateCategoryManagementView
            categories={categories}
            onClose={() => setIsCategoryManagementOpen(false)}
            onCreateCategory={onCreateCategory!}
            onUpdateCategory={onUpdateCategory!}
            onDeleteCategory={onDeleteCategory!}
          />
        </div>
      )}
    </>
  );
};
