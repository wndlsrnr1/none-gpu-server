import { useState } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { Meeting } from '../types';
import $axios from '../api/controller';
import { type MinutesDocumentFormat, type MinutesEmailSendResult } from '../api/modules/meetings';
import { triggerBlobDownload } from '../utils/downloadFile';
import { buildMinutesDocumentFilename } from '../utils/minutesDocumentFilename';

interface UseMinutesDocumentActionsOptions {
  resolveMeetingById: (id: string) => Promise<Meeting | null>;
  deleteMeetingById?: (id: string) => Promise<void>;
  onDeleteSuccess?: (deletedId: string) => Promise<void> | void;
}

interface UseMinutesDocumentActionsResult {
  downloadTarget: Meeting | null;
  emailTarget: Meeting | null;
  emailSendResult: MinutesEmailSendResult | null;
  deleteTarget: Meeting | null;
  isFetchingTarget: boolean;
  isSendingEmail: boolean;
  isDeleting: boolean;
  openDownload: (id: string) => Promise<void>;
  openEmail: (id: string) => Promise<void>;
  openDelete: (id: string) => Promise<void>;
  closeDownload: () => void;
  closeEmail: () => void;
  closeEmailSuccess: () => void;
  closeDelete: () => void;
  executeDownload: (format: 'word' | 'pdf' | 'hwp') => Promise<void>;
  downloadTranscriptSource: (meeting: Meeting) => Promise<void>;
  executeSendEmail: (recipients: string[]) => Promise<void>;
  executeDelete: () => Promise<void>;
}

export const useMinutesDocumentActions = ({
  resolveMeetingById,
  deleteMeetingById,
  onDeleteSuccess,
}: UseMinutesDocumentActionsOptions): UseMinutesDocumentActionsResult => {
  const queryClient = useQueryClient();
  const [downloadTarget, setDownloadTarget] = useState<Meeting | null>(null);
  const [emailTarget, setEmailTarget] = useState<Meeting | null>(null);
  const [emailSendResult, setEmailSendResult] = useState<MinutesEmailSendResult | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<Meeting | null>(null);
  const [isFetchingTarget, setIsFetchingTarget] = useState(false);
  const [isSendingEmail, setIsSendingEmail] = useState(false);
  const [isDeleting, setIsDeleting] = useState(false);

  const openDownload = async (id: string): Promise<void> => {
    setIsFetchingTarget(true);
    try {
      const detail = await resolveMeetingById(id);
      if (detail) {
        setDownloadTarget(detail);
      }
    } finally {
      setIsFetchingTarget(false);
    }
  };

  const openEmail = async (id: string): Promise<void> => {
    setIsFetchingTarget(true);
    try {
      const detail = await resolveMeetingById(id);
      if (detail) {
        setEmailSendResult(null);
        setEmailTarget(detail);
      }
    } finally {
      setIsFetchingTarget(false);
    }
  };

  const openDelete = async (id: string): Promise<void> => {
    setIsFetchingTarget(true);
    try {
      const detail = await resolveMeetingById(id);
      if (detail) {
        setDeleteTarget(detail);
      }
    } finally {
      setIsFetchingTarget(false);
    }
  };

  const closeDownload = (): void => setDownloadTarget(null);
  const closeEmail = (): void => setEmailTarget(null);
  const closeEmailSuccess = (): void => setEmailSendResult(null);
  const closeDelete = (): void => setDeleteTarget(null);

  const executeDownload = async (format: 'word' | 'pdf' | 'hwp'): Promise<void> => {
    if (!downloadTarget) {
      return;
    }

    const target = downloadTarget;
    setDownloadTarget(null);

    const documentFormat: MinutesDocumentFormat = format === 'word'
      ? 'DOCX'
      : format === 'hwp'
        ? 'HWP'
        : 'PDF';

    try {
      const { blob } = await $axios.meetings.downloadMinutesDocument(target.id, documentFormat);
      const filename = buildMinutesDocumentFilename({
        title: target.title,
        meetingAt: target.meetingAt ?? target.date,
        createdAt: target.createdAt,
        format: documentFormat,
      });
      triggerBlobDownload(blob, filename);
      await queryClient.invalidateQueries({ queryKey: ['meetings'] });
    } catch (error) {
      console.error('Failed to download minutes document:', error);
      alert('문서 다운로드 중 오류가 발생했습니다.');
    }
  };

  const downloadTranscriptSource = async (meeting: Meeting): Promise<void> => {
    try {
      const { blob, filename } = await $axios.meetings.downloadMinutesTranscriptSource(meeting.id);
      triggerBlobDownload(blob, filename ?? `minutes-${meeting.id}-transcript.txt`);
      await queryClient.invalidateQueries({ queryKey: ['meetings'] });
    } catch (error) {
      console.error('Failed to download transcript source:', error);
      alert('회의 전사 원본 다운로드 중 오류가 발생했습니다.');
    }
  };

  const executeSendEmail = async (recipients: string[]): Promise<void> => {
    if (!emailTarget) {
      return;
    }

    setIsSendingEmail(true);
    try {
      const result = await $axios.meetings.sendMinutesDocumentsEmail(emailTarget.id, recipients);
      setEmailTarget(null);
      setEmailSendResult(result);
    } catch (error) {
      console.error('Failed to send minutes documents email:', error);
      alert('이메일 전송 중 오류가 발생했습니다.');
    } finally {
      setIsSendingEmail(false);
    }
  };

  const executeDelete = async (): Promise<void> => {
    if (!deleteTarget) {
      return;
    }

    const target = deleteTarget;
    if (!deleteMeetingById) {
      setDeleteTarget(null);
      return;
    }

    setIsDeleting(true);
    try {
      await deleteMeetingById(target.id);
      setDeleteTarget(null);
      if (onDeleteSuccess) {
        await onDeleteSuccess(target.id);
      }
    } catch (error) {
      console.error('Failed to delete minutes:', error);
      alert('삭제 중 오류가 발생했습니다.');
    } finally {
      setIsDeleting(false);
    }
  };

  return {
    downloadTarget,
    emailTarget,
    emailSendResult,
    deleteTarget,
    isFetchingTarget,
    isSendingEmail,
    isDeleting,
    openDownload,
    openEmail,
    openDelete,
    closeDownload,
    closeEmail,
    closeEmailSuccess,
    closeDelete,
    executeDownload,
    downloadTranscriptSource,
    executeSendEmail,
    executeDelete,
  };
};
