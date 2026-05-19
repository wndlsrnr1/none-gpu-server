export type NoticeCategory = string;

export type NoticeAudience = 'ALL' | 'USER' | 'ADMIN';

export type NoticeFilter = string;

export interface NoticeItem {
  id: string;
  title: string;
  summary: string;
  content: Array<string>;
  category: NoticeCategory;
  categoryId?: number | null;
  categoryLabel?: string | null;
  publishedAt: string;
  isPinned: boolean;
  isNew: boolean;
  audience: NoticeAudience;
}

export interface NoticeFilterOption {
  value: NoticeFilter;
  label: string;
}

export interface NoticeCategoryOption {
  code: NoticeCategory;
  label: string;
  displayOrder: number;
  isActive: boolean;
}
