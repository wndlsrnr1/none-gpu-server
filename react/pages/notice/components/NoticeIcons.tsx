import React from 'react';
import type { NoticeCategory } from '../types';

const baseClassName = 'w-5 h-5';

export const NoticeIcons = {
  Sparkles: (): React.JSX.Element => (
    <svg className={baseClassName} fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={1.8}>
      <path strokeLinecap="round" strokeLinejoin="round" d="m9.813 15.904.977-2.451 2.452-.977-2.452-.977-.977-2.452-.977 2.452-2.452.977 2.452.977.977 2.451ZM17.5 8.5 18 7l1.5-.5L18 6l-.5-1.5L17 6l-1.5.5L17 7l.5 1.5Z" />
      <path strokeLinecap="round" strokeLinejoin="round" d="M4.5 19.5 5 18l1.5-.5L5 17l-.5-1.5L4 17l-1.5.5L4 18l.5 1.5Z" />
    </svg>
  ),
  Pin: (): React.JSX.Element => (
    <svg className={baseClassName} fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={1.8}>
      <path strokeLinecap="round" strokeLinejoin="round" d="m15 5 4 4M7 20l4.586-4.586a2 2 0 0 0 .482-.79L13 12l2.624-2.624a2.121 2.121 0 1 0-3-3L10 9l-2.624.932a2 2 0 0 0-.79.482L2 15" />
    </svg>
  ),
  Clock: (): React.JSX.Element => (
    <svg className={baseClassName} fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={1.8}>
      <circle cx="12" cy="12" r="8" />
      <path strokeLinecap="round" strokeLinejoin="round" d="M12 8v4l3 2" />
    </svg>
  ),
  Book: (): React.JSX.Element => (
    <svg className={baseClassName} fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={1.8}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M4 6.5A2.5 2.5 0 0 1 6.5 4H20v15.5a.5.5 0 0 1-.5.5H6.5A2.5 2.5 0 0 1 4 17.5v-11Z" />
      <path strokeLinecap="round" strokeLinejoin="round" d="M8 8h8M8 12h8" />
    </svg>
  ),
  Shield: (): React.JSX.Element => (
    <svg className={baseClassName} fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={1.8}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M12 3 6 6v5c0 4.5 2.9 8.4 6 10 3.1-1.6 6-5.5 6-10V6l-6-3Z" />
    </svg>
  ),
  Megaphone: (): React.JSX.Element => (
    <svg className={baseClassName} fill="none" stroke="currentColor" viewBox="0 0 24 24" strokeWidth={1.8}>
      <path strokeLinecap="round" strokeLinejoin="round" d="M3 11v2a2 2 0 0 0 2 2h2l3.5 4V5L7 9H5a2 2 0 0 0-2 2Z" />
      <path strokeLinecap="round" strokeLinejoin="round" d="M14 8.5V15a7 7 0 0 0 0-6.5Z" />
      <path strokeLinecap="round" strokeLinejoin="round" d="M16.5 6a10 10 0 0 1 0 12" />
    </svg>
  ),
};

export function getNoticeCategoryMeta(category: NoticeCategory): {
  label: string;
  icon: React.JSX.Element;
} {
  if (category === 'MAINTENANCE') {
    return {
      label: '점검 안내',
      icon: <NoticeIcons.Clock />,
    };
  }

  if (category === 'GUIDE') {
    return {
      label: '사용 안내',
      icon: <NoticeIcons.Book />,
    };
  }

  if (category === 'POLICY') {
    return {
      label: '정책 공지',
      icon: <NoticeIcons.Shield />,
    };
  }

  return {
    label: '서비스 업데이트',
    icon: <NoticeIcons.Sparkles />,
  };
}
