import React from 'react';
import { useNavigate } from 'react-router-dom';
import { Template } from '../../../types';
import { getTemplateIcon, TemplateIcons } from './TemplateIcons';

interface TemplateCardProps {
  template: Template;
  onDelete?: (id: string) => void;
  showManagementActions?: boolean;
  onSelect?: (id: string) => void;
  isSelected?: boolean;
  isDisabled?: boolean;
}

export const TemplateCard: React.FC<TemplateCardProps> = ({
  template,
  onDelete,
  showManagementActions = true,
  onSelect,
  isSelected = false,
  isDisabled
}) => {
  const navigate = useNavigate();

  const displayTags = React.useMemo(() => {
    const sectionSource = (template.allSections && template.allSections.length > 0)
      ? template.allSections
      : (template.sections || []);

    const enabledSections = sectionSource.filter((section) => section.isEnabled);
    if (enabledSections.length > 0) {
      return Array.from(
        new Set(
          enabledSections
            .map((section) => section.name)
            .filter((name) => name.trim().length > 0)
        )
      );
    }

    if (template.tags && template.tags.length > 0) return Array.from(new Set(template.tags));
    return [];
  }, [template.allSections, template.sections, template.tags]);

  const disabled = isDisabled ?? false;
  const showDefaultHighlight = template.isDefault && !disabled;
  const isSelectionMode = typeof onSelect === 'function';
  const navigateToDetail = React.useCallback((event?: React.SyntheticEvent): void => {
    event?.preventDefault();
    if (disabled) {
      return;
    }

    if (isSelectionMode) {
      onSelect?.(template.id);
      return;
    }

    if (!disabled) {
      navigate(`/templates/${template.id}`);
    }
  }, [disabled, isSelectionMode, navigate, onSelect, template.id]);

  return (
    <a
      href={disabled || isSelectionMode ? '#' : `/templates/${template.id}`}
      onClick={navigateToDetail}
      onKeyDown={(event) => {
        if (event.key === 'Enter' || event.key === ' ') {
          event.preventDefault();
          navigateToDetail();
        }
      }}
      tabIndex={disabled ? -1 : 0}
      aria-disabled={disabled}
      className={`group relative bg-white rounded-[32px] p-6 border transition-all duration-300 ${disabled
          ? 'cursor-not-allowed opacity-60 group-hover/template-list:opacity-60'
          : 'cursor-pointer hover-3d group-hover/template-list:opacity-80 hover:!opacity-100 shadow-ios hover:shadow-ios-lg'
        } ${showDefaultHighlight
          ? 'border-brand-200 ring-4 ring-brand-500/5 bg-gradient-to-br from-white to-brand-50/30'
          : 'border-gray-100/50'
        } ${isSelected ? 'border-brand-500 ring-4 ring-brand-500/10 shadow-xl shadow-brand-500/20 z-10' : ''}`}
    >
      {/* Default Label Badge */}
      {showDefaultHighlight && (
        <div className="absolute -top-3 left-8 px-3 py-1 bg-brand-500 text-white text-[10px] font-black rounded-full shadow-lg shadow-brand-500/30 flex items-center gap-1 animate-slide-up">
          <svg className="w-3 h-3" fill="currentColor" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14l-5-4.87 6.91-1.01L12 2z" /></svg>
          DEFAULT
        </div>
      )}

      <div className={`transition-all duration-500 relative ${disabled ? 'blur-[1.2px]' : ''}`}>
        {showManagementActions && (
          <div className="absolute right-0 top-0 flex items-center gap-2">
            <button
              type="button"
              onClick={(e) => {
                e.preventDefault();
                e.stopPropagation();
                navigate(`/templates/${template.id}/edit`);
              }}
              className="w-7 h-7 flex items-center justify-center rounded-full bg-white shadow-sm border border-gray-100 text-gray-400 hover:bg-brand-50 hover:text-brand-600 hover:border-brand-200 transition-all"
              title="양식 수정"
            >
              <TemplateIcons.Edit />
            </button>
            {onDelete && (
              <button
                type="button"
                onClick={(e) => {
                  e.preventDefault();
                  e.stopPropagation();
                  if (confirm('회의록 형식을 삭제할까요?')) {
                    onDelete(template.id);
                  }
                }}
                className="w-7 h-7 flex items-center justify-center rounded-full bg-white shadow-sm border border-gray-100 text-gray-400 hover:bg-red-50 hover:text-red-500 hover:border-brand-200 transition-all"
                title="양식 삭제"
              >
                <TemplateIcons.Trash />
              </button>
            )}
          </div>
        )}

        <div className="flex items-end gap-5">
          <div className={`w-16 h-16 rounded-[24px] flex items-center justify-center transition-colors shadow-sm ${disabled ? 'bg-white text-brand-500 border border-brand-100' : 'bg-gray-50 text-gray-400 group-hover:bg-brand-50 group-hover:text-brand-500'
             }`}>
            {getTemplateIcon(template.id)}
          </div>

          <div className="min-w-0">
            <div className="flex items-end gap-2">
              <h3 className="text-[18px] font-bold text-gray-900 tracking-tight group-hover:text-brand-600 transition-colors">
                {template.name}
              </h3>
              <span className="bg-gray-100 text-gray-500 text-[9px] font-black uppercase px-2 py-0.5 rounded-md tracking-tighter">
                Template
              </span>
            </div>
          </div>
        </div>

        <div className="mt-4 pt-4 border-t border-gray-100">
          <p className="text-[13px] text-gray-400 font-medium leading-snug">
            {template.departmentName ? `${template.departmentName} • ` : ''}{template.description}
          </p>
          <div className="mt-3 flex flex-wrap gap-2">
            <span className={`px-2.5 py-1 rounded-lg text-[11px] font-bold ${
              template.categoryName
                ? 'bg-brand-50 text-brand-600 border border-brand-100'
                : 'bg-gray-50 text-gray-400 border border-gray-100'
            }`}>
              {template.categoryName || '미분류'}
            </span>
          </div>
          <div className="mt-3 flex flex-wrap gap-2">
            {displayTags.map((tag) => (
              <span
                key={tag}
                className={`px-2.5 py-1 rounded-lg text-[11px] font-semibold transition-colors ${tag === 'Custom'
                    ? 'bg-blue-50 text-blue-600 border border-blue-100'
                    : 'bg-gray-50 border border-gray-100 text-gray-500'
                  }`}
              >
                #{tag}
              </span>
            ))}
          </div>
        </div>
      </div>

      {disabled && (
        <div className="absolute inset-x-0 bottom-8 flex justify-center z-20">
          <span className="bg-gray-900/10 text-gray-600 text-[11px] font-bold px-3 py-1.5 rounded-full backdrop-blur-md border border-gray-200/50 shadow-sm transition-all duration-300">
            아직 준비 중입니다
          </span>
        </div>
      )}

      {isSelected && !disabled && (
        <div className="absolute -top-2 -right-2 w-8 h-8 bg-brand-500 text-white rounded-full flex items-center justify-center shadow-lg animate-enter">
          <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={3} aria-hidden="true"><path strokeLinecap="round" strokeLinejoin="round" d="M4.5 12.75l6 6 9-13.5" /></svg>
        </div>
      )}
    </a>
  );
};
