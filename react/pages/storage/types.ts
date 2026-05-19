
export interface StorageItem {
  id: string;
  label: string;
  desc: string;
  sizeGB: number;
  icon: 'mic' | 'doc' | 'other';
  color: string;
  link?: string;
}

export interface StorageData {
  totalTB: number;
  usedGB: number;
  items: StorageItem[];
}
