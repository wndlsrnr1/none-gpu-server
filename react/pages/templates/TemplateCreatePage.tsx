import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useTemplates } from '../../hooks/useTemplates';
import { TemplateForm } from './components/TemplateForm';
import { AppPageContent, AppPageHeader, AppPageShell } from '../../components/Components';

export const TemplateCreatePage: React.FC = () => {
    const navigate = useNavigate();
    const {
        handleAddTemplate,
        templateCategories,
        handleCreateTemplateCategory,
        handleUpdateTemplateCategory,
        handleDeleteTemplateCategory,
    } = useTemplates();

    const onSave = async (formData: FormData) => {
        try {
            await handleAddTemplate(formData);
            navigate('/templates');
        } catch (error: any) {
            console.error('Failed to create template:', error);
            const errorMessage = error?.response?.data?.errorMessage || '저장 중 오류가 발생했습니다.';
            alert(errorMessage);
        }
    };

    return (
        <AppPageShell background="bg-white" className="flex flex-col font-sans text-[#121926]">
            <AppPageHeader
                title="회의 양식 만들기"
                contentClassName="h-[3.5rem]"
            />
            <AppPageContent as="main" className="flex flex-col px-0">
                <TemplateForm
                    onSave={onSave}
                    onCancel={() => navigate('/templates')}
                    categories={templateCategories}
                    onCreateCategory={handleCreateTemplateCategory}
                    onUpdateCategory={handleUpdateTemplateCategory}
                    onDeleteCategory={handleDeleteTemplateCategory}
                />
            </AppPageContent>
        </AppPageShell>
    );
};
