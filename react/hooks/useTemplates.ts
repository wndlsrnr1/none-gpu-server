import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import $axios from '../api/controller';
import type { TemplateCategory } from '../types';

interface UseTemplatesOptions {
    fetchTemplates?: boolean;
    fetchCategories?: boolean;
}

export const useTemplates = ({
    fetchTemplates = true,
    fetchCategories = true,
}: UseTemplatesOptions = {}) => {
    const queryClient = useQueryClient();

    const { data: apiTemplates = [], isLoading } = useQuery({
        ...$axios.templates.getTemplates(),
        enabled: fetchTemplates,
    });
    const { data: templateCategories = [], isLoading: isCategoriesLoading } = useQuery(
        {
            ...$axios.templates.getTemplateCategories(),
            enabled: fetchCategories,
        },
    );

    const templates = apiTemplates;

    const createMutation = useMutation({
        ...$axios.templates.createTemplate(),
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["templates"] });
        }
    });

    const updateMutation = useMutation({
        ...$axios.templates.updateTemplate(),
        onSuccess: (updatedTemplate, variables) => {
            queryClient.setQueryData(["template", variables.id], updatedTemplate);
            queryClient.invalidateQueries({ queryKey: ["templates"] });
            queryClient.invalidateQueries({ queryKey: ["template", variables.id] });
        }
    });

    const deleteMutation = useMutation({
        ...$axios.templates.deleteTemplate(),
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["templates"] });
        }
    });

    const createCategoryMutation = useMutation({
        ...$axios.templates.createTemplateCategory(),
        onSuccess: (createdCategory) => {
            queryClient.setQueryData<TemplateCategory[]>(
                ["template-categories", 0, 100],
                (currentCategories = []) => {
                    const nextCategories = currentCategories.filter((category) => category.id !== createdCategory.id);
                    return [...nextCategories, createdCategory].sort((firstCategory, secondCategory) =>
                        firstCategory.name.localeCompare(secondCategory.name, 'ko'),
                    );
                },
            );
            queryClient.invalidateQueries({ queryKey: ["template-categories"] });
        }
    });

    const updateCategoryMutation = useMutation({
        ...$axios.templates.updateTemplateCategory(),
        onSuccess: (updatedCategory) => {
            queryClient.setQueryData<TemplateCategory[]>(
                ["template-categories", 0, 100],
                (currentCategories = []) => currentCategories
                    .map((category) => (category.id === updatedCategory.id ? updatedCategory : category))
                    .sort((firstCategory, secondCategory) =>
                        firstCategory.name.localeCompare(secondCategory.name, 'ko'),
                    ),
            );
            queryClient.invalidateQueries({ queryKey: ["template-categories"] });
            queryClient.invalidateQueries({ queryKey: ["templates"] });
        }
    });

    const deleteCategoryMutation = useMutation({
        ...$axios.templates.deleteTemplateCategory(),
        onSuccess: (_data, deletedCategoryId) => {
            queryClient.setQueryData<TemplateCategory[]>(
                ["template-categories", 0, 100],
                (currentCategories = []) => currentCategories.filter((category) => category.id !== deletedCategoryId),
            );
            queryClient.invalidateQueries({ queryKey: ["template-categories"] });
            queryClient.invalidateQueries({ queryKey: ["templates"] });
        }
    });

    const handleAddTemplate = async (formData: FormData) => {
        return createMutation.mutateAsync(formData);
    };
    
    const handleUpdateTemplate = async (id: string, formData: FormData) => {
        return updateMutation.mutateAsync({ id, formData });
    };
    
    const handleDeleteTemplate = async (id: string) => {
        return deleteMutation.mutateAsync(id);
    };

    const handleCreateTemplateCategory = async (name: string) => {
        return createCategoryMutation.mutateAsync({ name });
    };

    const handleUpdateTemplateCategory = async (id: number, name: string) => {
        return updateCategoryMutation.mutateAsync({ id, name });
    };

    const handleDeleteTemplateCategory = async (id: number) => {
        return deleteCategoryMutation.mutateAsync(id);
    };

    const useTemplate = (id: string) => {
        return useQuery($axios.templates.getTemplate(id));
    };

    return {
        templates,
        isLoading,
        templateCategories,
        isCategoriesLoading,
        useTemplate,
        handleAddTemplate,
        handleUpdateTemplate,
        handleDeleteTemplate,
        handleCreateTemplateCategory,
        handleUpdateTemplateCategory,
        handleDeleteTemplateCategory
    };
};
