import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import { Meeting, DraftMeeting } from '../types';
import { MainLayout } from '../layout/MainLayout';

// Page Imports
import { MainPage } from '../pages/main';
import { LoginPage } from '../pages/login/LoginPage';
import { SignupPage } from '../pages/auth/signup/SignupPage';
import { FindIdPage } from '../pages/login/FindIdPage';
import { FindPasswordPage } from '../pages/login/FindPasswordPage';
import { ResetPasswordPage } from '../pages/login/ResetPasswordPage';
import { RecordingPage } from '../pages/meeting/recording';
import { MeetingDetailPage } from '../pages/meeting/detail';
import { MeetingEditPage } from '../pages/meetings/MeetingEditPage';
import { TemplateSelectionPage } from '../pages/meeting/TemplateSelectionPage';
import { GeneratingPage } from '../pages/meeting/GeneratingPage';
import { PreviewPage } from '../pages/meeting/PreviewPage';
import { RecoveryPage } from '../pages/meeting/recovery/RecoveryPage';
import { CreditPage } from '../pages/credit/CreditPage';
import { CreditPurchasePage } from '../pages/credit/CreditPurchasePage';
import { ProfilePage } from '../pages/profile/ProfilePage';
import { ProfileInfoPage } from '../pages/profile/ProfileInfoPage';
import { SupportPage } from '../pages/support/SupportPage';
import { SupportCreatePage } from '../pages/support/SupportCreatePage';
import { SupportDetailPage } from '../pages/support/SupportDetailPage';
import { TemplateManagerPage } from '../pages/templates/TemplateManagerPage';
import { TemplateCreatePage } from '../pages/templates/TemplateCreatePage';
import { TemplateCategoryPage } from '../pages/templates/TemplateCategoryPage';
import { TemplateEditPage } from '../pages/templates/TemplateEditPage';
import { TemplatePreviewPage } from '../pages/templates/TemplatePreviewPage';
import { CalendarPage } from '../pages/calendar/CalendarPage';
import { CalendarCreatePage } from '../pages/calendar/CalendarCreatePage';
import { CalendarEditPage } from '../pages/calendar/CalendarEditPage';
import { StoragePage } from '../pages/storage/StoragePage';
import { MeetingRecordsPage } from '../pages/records/MeetingRecordsPage';
import { AudioRecordsPage } from '../pages/records/AudioRecordsPage';
import { DocumentRecordsPage } from '../pages/records/DocumentRecordsPage';
import { InstallPage } from '../pages/download/InstallPage';
import { NoticePage, NoticeDetailPage } from '../pages/notice';
import { PolicyDetailPage } from '../pages/policies';

interface AppRoutesProps {
    meetings: Meeting[];
    draftMeeting: DraftMeeting | null;
    processingStep: number;
    onFileSelect: (file: File) => void;
    onRecordingComplete: (file: File, sessionId?: number, recoveryMode?: boolean) => void;
    onUpdateDraft: (updates: Partial<DraftMeeting>) => void;
    onSetDraftMeeting: (draft: DraftMeeting | null) => void;
    onStartAsyncProcessing: (templateId: string) => Promise<void>;
    asyncJobId: string | null;
}

export const AppRoutes: React.FC<AppRoutesProps> = ({
    meetings,
    draftMeeting,
    processingStep,
    onFileSelect,
    onRecordingComplete,
    onUpdateDraft,
    onSetDraftMeeting,
    onStartAsyncProcessing,
    asyncJobId
}) => {
    return (
        <Routes>
            {/* Public Routes */}
            <Route path="/login" element={<LoginPage />} />
            <Route path="/signup" element={<SignupPage />} />
            <Route path="/find-id" element={<FindIdPage />} />
            <Route path="/find-password" element={<FindPasswordPage />} />
            <Route path="/reset-password" element={<ResetPasswordPage />} />
            <Route path="/download" element={<InstallPage />} />
            <Route path="/policies/:policyType" element={<PolicyDetailPage />} />

            {/* Protected Routes */}
            <Route element={<MainLayout processingStep={processingStep} />}>
                <Route path="/main" element={<MainPage onFileSelect={onFileSelect} />} />
                <Route path="/recording" element={<RecordingPage onRecordingComplete={onRecordingComplete} />} />
                <Route path="/meeting/recovery" element={<RecoveryPage onSetDraftMeeting={onSetDraftMeeting} />} />
                <Route path="/meeting/template-selection" element={<TemplateSelectionPage draft={draftMeeting} updateDraft={onUpdateDraft} onStartAsyncProcessing={onStartAsyncProcessing} />} />
                <Route path="/meeting/generating" element={<GeneratingPage draft={draftMeeting} asyncJobId={asyncJobId} />} />
                <Route path="/meeting/preview" element={<PreviewPage />} />
                <Route path="/meetings/detail/:id" element={<MeetingDetailPage />} />
                <Route path="/meetings/edit/:id" element={<MeetingEditPage />} />
                <Route path="/credit" element={<CreditPage />} />
                <Route path="/credit/purchase" element={<CreditPurchasePage />} />
                <Route path="/profile" element={<ProfilePage />} />
                <Route path="/profile/info" element={<ProfileInfoPage />} />
                <Route path="/support" element={<SupportPage />} />
                <Route path="/support/new" element={<SupportCreatePage />} />
                <Route path="/support/:id" element={<SupportDetailPage />} />
                <Route path="/calendar" element={<CalendarPage />} />
                <Route path="/calendar/new" element={<CalendarCreatePage />} />
                <Route path="/calendar/:id/edit" element={<CalendarEditPage />} />
                <Route path="/storage" element={<StoragePage />} />
                <Route path="/records" element={<MeetingRecordsPage />} />
                <Route path="/records/audio" element={<AudioRecordsPage />} />
                <Route path="/records/documents" element={<DocumentRecordsPage />} />
                <Route path="/notice" element={<NoticePage />} />
                <Route path="/notice/:id" element={<NoticeDetailPage />} />
                <Route path="/templates" element={<TemplateManagerPage />} />
                <Route path="/templates/new" element={<TemplateCreatePage />} />
                <Route path="/templates/categories" element={<TemplateCategoryPage />} />
                <Route path="/templates/:id" element={<TemplatePreviewPage />} />
                <Route path="/templates/:id/edit" element={<TemplateEditPage />} />
                {/* deprecated: Prompt Codex is no longer exposed and direct access now falls back to /main */}
                <Route path="/prompts" element={<Navigate to="/main" replace />} />
                {/* Fallback to /main for root / */}
                <Route path="/" element={<Navigate to="/main" replace />} />
            </Route>

            {/* Global Fallback */}
            <Route path="*" element={<Navigate to="/login" replace />} />
        </Routes>
    );
};
