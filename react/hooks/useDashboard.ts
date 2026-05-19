
import { useQuery } from '@tanstack/react-query';
import $axios from '../api/controller';

export function useDashboard() {
  const { 
    data: wallet, 
    isLoading: isWalletLoading, 
    error: walletError 
  } = useQuery($axios.wallet.getWallet());

  const { 
    data: templates, 
    isLoading: isTemplatesLoading, 
    error: templatesError 
  } = useQuery($axios.templates.getTemplates());

  return {
    wallet,
    templates,
    isLoading: isWalletLoading || isTemplatesLoading,
    isWalletLoading,
    isTemplatesLoading,
    error: walletError || templatesError,
  };
}
