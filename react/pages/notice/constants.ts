import type { NoticeFilterOption } from './types';

export const ALL_NOTICE_FILTER_OPTION: NoticeFilterOption = { value: 'ALL', label: '전체' };

export const NOTICE_FILTER_OPTIONS: Array<NoticeFilterOption> = [
  ALL_NOTICE_FILTER_OPTION,
  { value: 'UPDATE', label: '서비스 업데이트' },
  { value: 'MAINTENANCE', label: '점검 안내' },
  { value: 'GUIDE', label: '사용 안내' },
  { value: 'POLICY', label: '정책 공지' },
];
