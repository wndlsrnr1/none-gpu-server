import React, { useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useTemplates } from '../../hooks/useTemplates';
import { TemplateForm } from './components/TemplateForm';
import { AppPageContent, AppPageHeader, AppPageShell } from '../../components/Components';

export const TemplateEditPage: React.FC = () => {
    const { id } = useParams<{ id: string }>();
    const navigate = useNavigate();
    const {
        useTemplate,
        handleUpdateTemplate,
        templateCategories,
        handleCreateTemplateCategory,
        handleUpdateTemplateCategory,
        handleDeleteTemplateCategory,
    } = useTemplates();
    
    // Fetch fresh data for the template
    const { data: template, isLoading, isError } = useTemplate(id || '');

    useEffect(() => {
        if (isError) {
            alert('양식 정보를 불러오는데 실패했습니다.');
            navigate('/templates');
        }
    }, [isError, navigate]);

    const onSave = async (formData: FormData) => {
        if (!id) return;
        try {
            await handleUpdateTemplate(id, formData);
            navigate('/templates');
        } catch (error: any) {
            console.error('Failed to update template:', error);
            const errorMessage = error?.response?.data?.errorMessage || '저장 중 오류가 발생했습니다.';
            alert(errorMessage);
        }
    };

    if (isLoading) {
        return (
            <AppPageShell background="bg-white" className="flex flex-col font-sans text-[#121926]">
                <AppPageHeader
                    title="회의 양식 수정"
                    contentClassName="h-[3.5rem]"
                />
                <div className="flex min-h-[37.5rem] flex-col items-center justify-center gap-[1rem]">
                    <div className="h-[3rem] w-[3rem] animate-spin rounded-full border-[0.25rem] border-[#EAF2FF] border-t-[#2B7FFF]"></div>
                    <p className="text-[0.9375rem] font-medium leading-[1.25rem] tracking-[-0.02em] text-[#697586]">양식 정보를 불러오는 중...</p>
                </div>
            </AppPageShell>
        );
    }

    if (!template) return null;

    return (
        <AppPageShell background="bg-white" className="flex flex-col font-sans text-[#121926]">
            <AppPageHeader
                title="회의 양식 수정"
                contentClassName="h-[3.5rem]"
            />
            <AppPageContent as="main" className="flex flex-col px-0">
                <TemplateForm
                    initialData={template}
                    onSave={onSave}
                    onCancel={() => navigate('/templates')}
                    actionLayout="inline"
                    categories={templateCategories}
                    onCreateCategory={handleCreateTemplateCategory}
                    onUpdateCategory={handleUpdateTemplateCategory}
                    onDeleteCategory={handleDeleteTemplateCategory}
                />
            </AppPageContent>
        </AppPageShell>
    );
};
