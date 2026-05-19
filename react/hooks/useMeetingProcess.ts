import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { DraftMeeting } from '../types';
import { meetingsMutations } from '../api/modules/meetings';

export const useMeetingProcess = () => {
    const navigate = useNavigate();
    const [draftMeeting, setDraftMeeting] = useState<DraftMeeting | null>(null);
    const [processingStep, setProcessingStep] = useState<number>(0);
    const [asyncJobId, setAsyncJobId] = useState<string | null>(null);

    const handleUpdateDraft = (updates: Partial<DraftMeeting>) =>
        setDraftMeeting(prev => prev ? { ...prev, ...updates } : null);

    const clearDraft = () => {
        setDraftMeeting(null);
        setAsyncJobId(null);
    };

    const handleRecordingComplete = (file: File, sessionId?: number, recoveryMode?: boolean) => {
        const nextSessionId = sessionId !== undefined ? String(sessionId) : draftMeeting?.sessionId;
        const shouldUseRecoveryMode = Boolean(recoveryMode && nextSessionId);
        setDraftMeeting({
            startTime: Date.now(),
            audioFile: file,
            isRecording: true,
            sessionId: nextSessionId,
            recoveryMode: shouldUseRecoveryMode,
            recoverySessionId: shouldUseRecoveryMode && sessionId !== undefined ? sessionId : draftMeeting?.recoverySessionId,
        });
        navigate('/meeting/template-selection');
    };

    const handleFileSelect = (file: File) => {
        if (!file.type.startsWith('audio/') && !file.type.startsWith('video/')) {
            alert('Please select an audio or video file.');
            return;
        }

        setDraftMeeting({
            startTime: Date.now(),
            audioFile: file,
            isRecording: false,
            recoveryMode: false,
        });
        navigate('/meeting/template-selection');
    };

    const startAsyncProcessing = async (templateId: string) => {
        try {
            let response;
            if (draftMeeting?.recoveryMode && draftMeeting.sessionId) {
                response = await meetingsMutations.startRecoveryAsync({
                    sessionId: Number(draftMeeting.sessionId),
                    templateId,
                    meetingDateTime: new Date(draftMeeting.startTime).toISOString().slice(0, 19),
                });
            } else if (draftMeeting?.audioFile) {
                response = await meetingsMutations.startAsyncUpload({
                    audio: draftMeeting.audioFile,
                    templateId,
                    meetingDateTime: new Date(draftMeeting.startTime).toISOString().slice(0, 19),
                    sessionId: draftMeeting.sessionId ? Number(draftMeeting.sessionId) : undefined,
                });
            } else {
                alert('No audio file selected.');
                return;
            }

            setAsyncJobId(response.jobId);
            navigate('/meeting/generating');
        } catch (error: any) {
            console.error(error);
            const errorCode = error?.response?.data?.errorCode;
            const errorMessage = error?.response?.data?.errorMessage;

            if (errorCode === 'FILE_SIZE_EXCEEDED') {
                alert('파일 크기가 제한을 초과했습니다. (최대 50MB)');
            } else {
                alert(errorMessage || '파일 처리를 시작하는데 실패했습니다.');
            }
        }
    };

    return {
        draftMeeting,
        processingStep,
        asyncJobId,
        handleUpdateDraft,
        handleRecordingComplete,
        handleFileSelect,
        startAsyncProcessing,
        clearDraft,
        setDraftMeeting,
    };
};
