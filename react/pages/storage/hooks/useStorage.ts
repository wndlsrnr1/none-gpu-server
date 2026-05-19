import { useEffect } from 'react';
import { useQuery } from '@tanstack/react-query';
import wallet from '../../../api/modules/wallet';
import dashboard from '../../../api/modules/dashboard';
import { useAuth } from '../../../auth/AuthProvider';
import { StorageItem } from '../types';

interface UseStorageLogicResult {
  usedGBString: string;
  percentage: number;
  items: StorageItem[];
  isActive: boolean;
  planName: string;
  isLoading: boolean;
}

export function useStorageLogic(): UseStorageLogicResult {
  const { refetchProfile } = useAuth();
  
  useEffect(() => {
    refetchProfile();
  }, [refetchProfile]);

  // 1. Fetch Storage Stats (Usage)
  const { data: stats, isLoading: isLoadingStats } = useQuery(dashboard.getMyStats());

  // 2. Fetch Wallet (Status Source of Truth)
  const { data: walletData, isLoading: isLoadingWallet } = useQuery(wallet.getWallet());

  const usedBytes = stats?.totalAudioStorageBytes ?? 0;
  const usedGB = usedBytes / (1024 ** 3);
  const walletStorageBytes = walletData?.storageBytes ?? 0;
  const totalGB = walletStorageBytes / (1024 ** 3);
  const percentage = totalGB > 0 ? Math.min((usedGB / totalGB) * 100, 100) : 0;

  const expiresAtStr = walletData?.storageExpiresAt;
  const isActive = walletStorageBytes > 0 && !!expiresAtStr;
  const planName = isActive ? '프리미엄 요금제' : '스타터 패키지';

  const items: StorageItem[] = [
    {
      id: 'audio',
      label: '음성 회의록',
      desc: 'WAV, M4A 고음질 원본 데이터',
      sizeGB: usedGB, // Real usage
      color: 'bg-brand-500',
      icon: 'mic',
      link: '/records/audio'
    },
    {
      id: 'docs',
      label: '회의록 문서',
      desc: 'PDF, 텍스트 요약 및 분석본',
      sizeGB: 0, // API doesn't provide bytes for docs yet
      color: 'bg-orange-500',
      icon: 'doc',
      link: '/records/documents'
    },
    {
      id: 'other',
      label: '기타 파일',
      desc: '임시 보관 및 캐시 데이터',
      sizeGB: 0,
      color: 'bg-gray-300',
      icon: 'other'
    }
  ];

  // Format Display Strings
  // Display in GB with 2 decimal places (discarding further decimals appropriately)
  const usedGBString = usedGB.toFixed(2); 

  return {
    usedGBString, // Return GB string
    percentage,
    items,
    isActive,
    planName,
    isLoading: isLoadingStats || isLoadingWallet,
  };
}
