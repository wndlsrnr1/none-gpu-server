import { useQuery } from '@tanstack/react-query';
import $axios from '../api/controller';
import { TemplateCategory } from '../types';

interface UseTemplateCategoriesResult {
  categories: TemplateCategory[];
  isLoading: boolean;
  error: Error | null;
}

export function useTemplateCategories(): UseTemplateCategoriesResult {
  const { data, isLoading, error } = useQuery($axios.templates.getTemplateCategories());

  return {
    categories: data || [],
    isLoading,
    error,
  };
}
