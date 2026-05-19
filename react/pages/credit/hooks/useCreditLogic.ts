
import { useEffect } from 'react';
import { useQuery } from '@tanstack/react-query';
import wallet from '../../../api/modules/wallet';
import dashboard from '../../../api/modules/dashboard';
import meetings from '../../../api/modules/meetings';
import { useAuth } from '../../../auth/AuthProvider';
import { CreditStat, CreditUsageSummary, Transaction } from '../types';

interface CreditLogicResult {
  remainingHours: number;
  remainingMinutes: number;
  usageSummary: CreditUsageSummary;
  stats: CreditStat[];
  transactions: Transaction[];
  chartData: number[];
  loading: boolean;
}

export function useCreditLogic(): CreditLogicResult {
  const { user, refetchProfile } = useAuth(); 
  
  useEffect((): void => {
    void refetchProfile();
  }, [refetchProfile]);

  const { data: walletData, isLoading: isLoadingWallet } = useQuery(wallet.getWallet());

  const { data: myStats, isLoading: isLoadingStats } = useQuery(dashboard.getMyStats());

  const { data: transactionsData, isLoading: isLoadingTransactions } = useQuery(
    wallet.getTransactions({ page: 1, size: 100 }) 
  );

  const { data: minutesData, isLoading: isLoadingMinutes } = useQuery(
    meetings.getMeetings({ page: 0, size: 100 })
  );

  const isLoading = isLoadingWallet || isLoadingStats || isLoadingTransactions || isLoadingMinutes;

  const starterPackageTotalMinutes = 300;
  const creditBalance = Math.max(0, walletData?.creditBalance ?? user?.totalMinutes ?? user?.credit ?? 0);
  const remainingHours = Math.floor(creditBalance / 60);
  const remainingMinutes = creditBalance % 60;

  const usageSummary: CreditUsageSummary = {
    packageName: '스타터 패키지',
    packageStatusText: '스타터 패키지 이용중',
    totalHours: starterPackageTotalMinutes / 60,
    usagePercentage: Math.min(100, Math.max(0, Math.round((creditBalance / starterPackageTotalMinutes) * 100))),
  };

  const stats: CreditStat[] = [
    { 
      label: '총 이용시간', 
      value: myStats ? `${Math.floor(myStats.totalUsedMinutes / 60)}시간 ${myStats.totalUsedMinutes % 60}분` : '-', 
      icon: 'time' 
    },
    { 
      label: '총 회의 횟수', 
      value: myStats ? `${myStats.totalMeetingCount}회` : '-', 
      icon: 'count' 
    },
    { 
      label: '활성 부서', 
      value: myStats ? `${myStats.activeDepartmentCount}개` : '-', 
      icon: 'department' 
    },
  ];

  const today = new Date();
  const last15Days: { date: string; count: number }[] = [];

  for (let i = 14; i >= 0; i -= 1) {
    const date = new Date(today);
    date.setDate(today.getDate() - i);
    const dateStr = date.toISOString().split('T')[0];
    last15Days.push({ date: dateStr, count: 0 });
  }

  const meetingList = minutesData?.meetings || [];
  meetingList.forEach((meeting): void => {
    const meetingDateStr = meeting.createdAt || meeting.date;
    if (!meetingDateStr) return;

    const dateObj = new Date(meetingDateStr);
    const kstDate = new Date(dateObj.getTime() + 9 * 60 * 60 * 1000);
    const kstDateStr = kstDate.toISOString().split('T')[0];

    const dayData = last15Days.find((day): boolean => day.date === kstDateStr);
    if (dayData) {
      dayData.count += 1;
    }
  });

  const chartData = last15Days.map((day): number => day.count);

  const purchaseTransactionsRaw = transactionsData?.results?.filter(
    (tx: any): boolean => tx.transactionType === 'PURCHASE'
  ) || [];

  const formattedTransactions: Transaction[] = purchaseTransactionsRaw.map((tx: any): Transaction => {
    const { amount, resourceType, createdAt, price: apiPrice } = tx;

    let description = '스타터 패키지';
    let price = 0;
    if (apiPrice !== undefined && apiPrice !== null) {
      price = apiPrice;
    }

    if (resourceType === 'CREDIT') {
      const hours = amount / 60;
      if (price === 0) {
        if (hours === 1) price = 2500;
        else if (hours === 5) price = 29800;
        else if (hours === 10) price = 19800;
        else if (hours === 100) price = 168000;
        else price = hours * 2500;
      }
    } else if (resourceType === 'STORAGE' || resourceType === 'STORAGE_BYTE') {
      description = '데이터 보관 패키지';
      if (price === 0) price = 99000;
    }

    return {
      ...tx,
      description,
      price,
    } as Transaction;
  });

  return {
    remainingHours,
    remainingMinutes,
    usageSummary,
    stats,
    transactions: formattedTransactions,
    chartData,
    loading: isLoading,
  };
}
