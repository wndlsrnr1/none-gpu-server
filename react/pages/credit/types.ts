
export type TransactionType = 'PURCHASE' | 'USAGE' | 'REFUND';
export type TransactionResourceType = 'CREDIT' | 'STORAGE' | 'STORAGE_BYTE';

export interface Transaction {
  id: number | string;
  amount: number;
  transactionType: TransactionType;
  resourceType: TransactionResourceType;
  createdAt: string;
  description?: string;
  price?: number;
}

export interface CreditStat {
  label: string;
  value: string;
  icon: 'time' | 'count' | 'department';
}

export interface CreditUsageSummary {
  packageName: string;
  packageStatusText: string;
  totalHours: number;
  usagePercentage: number;
}

export interface CreditPackage {
  id: string;
  hours: number;
  price: number;
  label: string;
  desc: string;
  priceLabel: string;
  productAmountMinutes: number;
  successMessage: string;
  isPurchasable: boolean;
  resourceType: 'CREDIT' | 'STORAGE_BYTE';
}
