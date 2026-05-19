import { ALL_NOTICE_FILTER_OPTION, NOTICE_FILTER_OPTIONS } from './constants';
import type { NoticeCategoryOption, NoticeFilterOption } from './types';

export function toNoticeFilterOptions(categories: Array<NoticeCategoryOption>): Array<NoticeFilterOption> {
  if (categories.length === 0) {
    return NOTICE_FILTER_OPTIONS;
  }

  return [
    ALL_NOTICE_FILTER_OPTION,
    ...categories.map((category: NoticeCategoryOption): NoticeFilterOption => ({
      value: category.code,
      label: category.label,
    })),
  ];
}

export function resolveNoticeCategoryLabel(
  categoryCode: string,
  categoryLabel: string | null | undefined,
  filterOptions: Array<NoticeFilterOption>,
): string {
  if (categoryLabel) {
    return categoryLabel;
  }

  return filterOptions.find((option: NoticeFilterOption): boolean => option.value === categoryCode)?.label ?? categoryCode;
}
