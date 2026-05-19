import React from 'react';
import { useNavigate } from 'react-router-dom';
import { AppPageShell } from '../../components/Components';
import { useTemplates } from '../../hooks/useTemplates';
import { TemplateCategoryManagementView } from './components/TemplateCategoryManagementView';

export const TemplateCategoryPage: React.FC = () => {
  const navigate = useNavigate();
  const {
    templateCategories,
    isCategoriesLoading,
    handleCreateTemplateCategory,
    handleUpdateTemplateCategory,
    handleDeleteTemplateCategory,
  } = useTemplates({
    fetchTemplates: false,
    fetchCategories: true,
  });

  return (
    <AppPageShell background="bg-white" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <TemplateCategoryManagementView
        categories={templateCategories}
        isLoading={isCategoriesLoading}
        onClose={() => navigate('/templates')}
        onCreateCategory={handleCreateTemplateCategory}
        onUpdateCategory={handleUpdateTemplateCategory}
        onDeleteCategory={handleDeleteTemplateCategory}
      />
    </AppPageShell>
  );
};
