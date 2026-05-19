
import { StorageItem } from './types';

export const MOCK_STORAGE_ITEMS: StorageItem[] = [
  { 
    id: 'audio', 
    label: '음성 회의록', 
    desc: 'WAV, M4A 고음질 원본 데이터', 
    sizeGB: 12.2, 
    icon: 'mic', 
    color: 'bg-brand-500' 
  },
  { 
    id: 'docs', 
    label: '회의록 문서', 
    desc: 'PDF, 텍스트 요약 및 분석본', 
    sizeGB: 0.3, 
    icon: 'doc', 
    color: 'bg-orange-500' 
  }
];

export const TOTAL_STORAGE_TB = 1.0;
