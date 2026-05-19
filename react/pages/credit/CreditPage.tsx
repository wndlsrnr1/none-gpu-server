
import React from 'react';
import {
  AppPageContent,
  AppPageHeader,
  AppPageShell,
} from '../../components/Components';
import { CreditStats } from './components/CreditStats';
import { UsageChart } from './components/UsageChart';
import { TransactionHistory } from './components/TransactionHistory';
import { useCreditLogic } from './hooks/useCreditLogic';

export const CreditPage: React.FC = () => {
  const { 
    remainingHours, 
    remainingMinutes, 
    usageSummary,
    stats, 
    transactions, 
    chartData, 
    loading,
  } = useCreditLogic();

  return (
    <AppPageShell background="bg-[#F8FAFC]" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader title="이용확인 및 충전" />
      
      <AppPageContent as="main" className="flex flex-1 flex-col gap-[1.25rem] pb-[6rem] pt-[1.5rem]">
        <CreditStats 
          remainingHours={remainingHours} 
          remainingMinutes={remainingMinutes} 
          usageSummary={usageSummary}
          stats={stats}
          isLoading={loading}
        />

        <UsageChart data={chartData} isLoading={loading} />
        <TransactionHistory transactions={transactions} isLoading={loading} />
      </AppPageContent>
    </AppPageShell>
  );
};
