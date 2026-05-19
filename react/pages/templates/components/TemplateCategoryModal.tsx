import React, { useEffect, useState } from 'react';
import { TemplateCategory } from '../../../types';

type TemplateCategoryModalMode = 'create' | 'edit';

interface TemplateCategoryModalProps {
  isOpen: boolean;
  mode?: TemplateCategoryModalMode;
  category?: TemplateCategory | null;
  onClose: () => void;
  onCreate?: (name: string) => Promise<TemplateCategory>;
  onUpdate?: (id: number, name: string) => Promise<TemplateCategory>;
  onCreated?: (category: TemplateCategory) => void;
  onUpdated?: (category: TemplateCategory) => void;
}

const TEMPLATE_ASSET_BASE_PATH = '/assets/templates';

export const TemplateCategoryModal: React.FC<TemplateCategoryModalProps> = ({
  isOpen,
  mode = 'create',
  category = null,
  onClose,
  onCreate,
  onUpdate,
  onCreated,
  onUpdated,
}) => {
  const [name, setName] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);
  const isEditMode = mode === 'edit';
  const title = isEditMode ? '카테고리 수정' : '새 카테고리 추가';

  useEffect(() => {
    if (!isOpen) {
      return;
    }

    setName(isEditMode ? category?.name || '' : '');
    setErrorMessage('');
  }, [category?.name, isEditMode, isOpen]);

  const handleClose = (): void => {
    if (isSaving) {
      return;
    }
    setName('');
    setErrorMessage('');
    onClose();
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>): Promise<void> => {
    event.preventDefault();
    const trimmedName = name.trim();
    if (!trimmedName) {
      setErrorMessage('카테고리명을 입력해주세요.');
      return;
    }

    setIsSaving(true);
    setErrorMessage('');
    try {
      if (isEditMode && category && onUpdate) {
        const updated = await onUpdate(category.id, trimmedName);
        onUpdated?.(updated);
      } else if (onCreate) {
        const created = await onCreate(trimmedName);
        onCreated?.(created);
      }
      setName('');
      onClose();
    } catch (error: any) {
      const responseMessage = error?.response?.data?.errorMessage;
      setErrorMessage(responseMessage || '카테고리를 저장하지 못했습니다.');
    } finally {
      setIsSaving(false);
    }
  };

  if (!isOpen) {
    return null;
  }

  return (
    <div className="fixed inset-0 z-[110] flex items-center justify-center bg-black/70 px-[1rem]">
      <form
        role="dialog"
        aria-modal="true"
        aria-labelledby="template-category-dialog-title"
        onSubmit={handleSubmit}
        className="w-full max-w-[20.5rem] overflow-hidden rounded-[1rem] bg-white tracking-[-0.02em] shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]"
      >
        <div className="flex h-[3.6875rem] items-start gap-[1.5rem] border-b border-[#EEF2F6] px-[1.25rem] pb-[1rem] pt-[1.25rem]">
          <h2
            id="template-category-dialog-title"
            className="min-w-0 flex-1 text-[1.125rem] font-semibold leading-[1.4375rem] text-[#121926]"
          >
            {title}
          </h2>
          <button
            type="button"
            onClick={handleClose}
            className="flex h-[1.25rem] w-[1.25rem] shrink-0 items-center justify-center"
            aria-label="닫기"
          >
            <img
              src={`${TEMPLATE_ASSET_BASE_PATH}/modal-close.svg`}
              alt=""
              aria-hidden="true"
              className="h-[1.25rem] w-[1.25rem]"
            />
          </button>
        </div>

        <div className="bg-white p-[1.25rem]">
          <label
            htmlFor="template-category-name"
            className="mb-[0.375rem] block text-[0.875rem] font-medium leading-[1.125rem] text-[#364152]"
          >
            카테고리명
          </label>
          <input
            id="template-category-name"
            value={name}
            onChange={(event) => setName(event.target.value)}
            className="h-[2.75rem] w-full rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[0.875rem] py-[0.75rem] text-[1rem] font-normal leading-[1.25rem] text-[#121926] shadow-[0px_1px_2px_rgba(16,24,40,0.05)] outline-none placeholder:text-[#9AA4B2] focus:border-[#2B7FFF]"
            placeholder="카테고리명 입력"
            autoFocus
          />
          {errorMessage && (
            <p className="mt-[0.5rem] text-[0.75rem] font-medium leading-[0.9375rem] text-[#F04438]">{errorMessage}</p>
          )}
        </div>

        <div className={`flex h-[5.1875rem] items-center bg-white px-[1rem] pb-[1rem] pt-[0.75rem] ${isEditMode ? 'gap-[0.75rem]' : ''}`}>
          {isEditMode && (
            <button
              type="button"
              onClick={handleClose}
              disabled={isSaving}
              className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] bg-[#EEF2F6] px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] text-[#4B5565] transition disabled:cursor-not-allowed disabled:opacity-60"
            >
              취소
            </button>
          )}
          <button
            type="submit"
            disabled={isSaving}
            className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] bg-[#2B7FFF] px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.4375rem] text-white shadow-[0px_1px_2px_rgba(16,24,40,0.05)] transition disabled:cursor-not-allowed disabled:bg-[#CDD5DF]"
          >
            {isSaving ? '저장 중...' : isEditMode ? '확인' : '완료'}
          </button>
        </div>
      </form>
    </div>
  );
};
