import React, { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AsyncEmailStatus, AsyncJobStage, AsyncJobStatusResponse, DraftMeeting } from '../../types';
import $axios from '../../api/controller';
import { AppPageContent, AppPageHeader, AppPageShell } from '../../components/Components';
import { ConfirmModal } from '../../components/modals/ConfirmModal';
import { useLoopingStepProgress } from './hooks/useLoopingStepProgress';

interface GeneratingPageProps {
  draft: DraftMeeting | null;
  asyncJobId?: string;
}

type ProcessStepState = 'completed' | 'active' | 'pending' | 'warning' | 'failed' | 'skipped';

interface ProcessStep {
  id: 1 | 2 | 3 | 4 | 5;
  label: string;
}

const PROCESS_STEPS: ProcessStep[] = [
  { id: 1, label: '회의 오디오 업로드' },
  { id: 2, label: '회의 오디오 텍스트 변환' },
  { id: 3, label: '회의록 생성' },
  { id: 4, label: '메일 발송' },
  { id: 5, label: '완료' },
];

const PROGRESS_SEGMENT_COUNT = 5;
const PROGRESS_INTERVAL_MS = 1000;
const PREVIEW_MINUTES_ID_STORAGE_KEY = 'meeting.preview.minutesId';
const DEFAULT_ASYNC_FAILURE_MESSAGE = '처리 중 오류가 발생했습니다.';

/**
 * 비동기 회의록 실패 응답을 오류 모달 문구로 변환한다.
 *
 * Context:
 * - 호출자: GeneratingPage의 polling 루프가 FAILED/CANCELLED 상태를 받았을 때 호출한다.
 * - 사용 목적: 백엔드가 보장한 사용자 안전 메시지에 retry-after 안내만 덧붙인다.
 * - 데이터 흐름: AsyncJobStatusResponse -> 안전한 표시 문자열 -> ConfirmModal message.
 *
 * Side effects:
 * - 없음. provider 원문이나 개발자 상세를 만들거나 기록하지 않는다.
 *
 * @param status 백엔드 상태 API에서 받은 비동기 job 상태
 * @returns 사용자에게 표시할 실패 안내 문구
 */
const getAsyncFailureMessage = (status: AsyncJobStatusResponse): string => {
  const baseMessage = status.errorMessage || DEFAULT_ASYNC_FAILURE_MESSAGE;
  if (!status.retryAfterSeconds || status.retryAfterSeconds <= 0) {
    return baseMessage;
  }
  return `${baseMessage} 약 ${status.retryAfterSeconds}초 후 다시 시도해 주세요.`;
};

/**
 * AI Summary Generation Page
 * Polls async job status and shows stage-based progress.
 */
export const GeneratingPage: React.FC<GeneratingPageProps> = ({ draft, asyncJobId }) => {
  const navigate = useNavigate();
  const [currentStage, setCurrentStage] = useState<AsyncJobStage>('STT_IN_PROGRESS');
  const [emailStatus, setEmailStatus] = useState<AsyncEmailStatus>('NOT_REQUESTED');
  const [showErrorModal, setShowErrorModal] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [downloadInteractionState, setDownloadInteractionState] = useState<'idle' | 'preparing' | 'started'>('idle');
  const downloadInteractionTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    return () => {
      if (downloadInteractionTimerRef.current) {
        clearTimeout(downloadInteractionTimerRef.current);
        downloadInteractionTimerRef.current = null;
      }
    };
  }, []);

  // Polling effect for async job status
  useEffect(() => {
    if (!asyncJobId) {
      console.log('[GeneratingPage] No asyncJobId, skipping polling');
      return;
    }

    setCurrentStage('STT_IN_PROGRESS');
    setEmailStatus('NOT_REQUESTED');
    console.log('[GeneratingPage] Starting polling for job:', asyncJobId);

    let attempts = 0;
    const MAX_ATTEMPTS = 200;
    let isActive = true;
    let timeoutId: ReturnType<typeof setTimeout> | null = null;

    const pollStatus = async (): Promise<boolean> => {
      if (!isActive) {
        console.log('[GeneratingPage] Polling stopped (component unmounted)');
        return true;
      }

      try {
        console.log(`[GeneratingPage] Polling attempt ${attempts + 1} for job ${asyncJobId}`);
        const status: AsyncJobStatusResponse = await $axios.meetingsMutations.getAsyncJobStatus(asyncJobId);
        if (!isActive) {
          console.log('[GeneratingPage] Ignoring status response after cleanup');
          return true;
        }
        console.log('[GeneratingPage] Status received:', status);

        if (!status || !status.status) {
          console.error('[GeneratingPage] Invalid status response:', status);
          setErrorMessage('상태 응답이 유효하지 않습니다.');
          setShowErrorModal(true);
          return true;
        }

        setCurrentStage(status.stage);
        const nextEmailStatus = status.emailStatus ?? (status.status === 'SUCCEEDED' ? 'SKIPPED' : 'NOT_REQUESTED');
        setEmailStatus(nextEmailStatus);
        const isEmailDone = ['SENT', 'PARTIAL_FAILED', 'FAILED', 'SKIPPED'].includes(nextEmailStatus);

        if (status.stage === 'COMPLETED' && status.minutesId && isEmailDone) {
          schedulePreviewNavigation(String(status.minutesId));
          return true;
        }

        if (status.status === 'SUCCEEDED') {
          console.log('[GeneratingPage] Job succeeded:', status);

          if (!status.minutesId) {
            console.error('[GeneratingPage] SUCCEEDED but no minutesId provided');
            setErrorMessage('완료 정보가 누락되었습니다.');
            setShowErrorModal(true);
            return true;
          }

          if (nextEmailStatus === 'RUNNING' || status.stage === 'EMAIL_IN_PROGRESS') {
            attempts++;
            if (attempts >= MAX_ATTEMPTS) {
              setErrorMessage('처리 시간이 초과되었습니다. 다시 시도해주세요.');
              setShowErrorModal(true);
              return true;
            }
            return false;
          }

          schedulePreviewNavigation(String(status.minutesId));
          return true;
        }

        if (status.status === 'FAILED' || status.status === 'CANCELLED') {
          console.log('[GeneratingPage] Job failed or cancelled:', status.status);
          setErrorMessage(getAsyncFailureMessage(status));
          setShowErrorModal(true);
          return true;
        }

        if (status.status === 'PENDING' || status.status === 'RUNNING') {
          attempts++;
          console.log(`[GeneratingPage] Job ${status.status}, attempt ${attempts}/${MAX_ATTEMPTS}`);

          if (attempts >= MAX_ATTEMPTS) {
            console.log('[GeneratingPage] Max attempts reached, stopping polling');
            setErrorMessage('처리 시간이 초과되었습니다. 다시 시도해주세요.');
            setShowErrorModal(true);
            return true;
          }

          return false;
        }

        console.error('[GeneratingPage] Unknown status:', status.status);
        setErrorMessage('알 수 없는 상태입니다. 다시 시도해주세요.');
        setShowErrorModal(true);
        return true;
      } catch (error) {
        console.error('[GeneratingPage] Failed to poll job status:', error);
        setErrorMessage('상태 확인 중 오류가 발생했습니다.');
        setShowErrorModal(true);
        return true;
      }
    };

    const scheduleNextPoll = (): void => {
      timeoutId = setTimeout(async () => {
        if (!isActive) return;
        const shouldStop = await pollStatus();
        if (!shouldStop && isActive) {
          scheduleNextPoll();
        }
      }, 3000);
    };

    void pollStatus().then((shouldStop) => {
      if (!shouldStop && isActive) {
        scheduleNextPoll();
      }
    });

    return () => {
      console.log('[GeneratingPage] Cleaning up polling effect');
      isActive = false;
      if (timeoutId) {
        clearTimeout(timeoutId);
        timeoutId = null;
      }
    };
  }, [asyncJobId, navigate]);

  // Fallback: if no asyncJobId, use the old direct API call
  useEffect(() => {
    if (asyncJobId) return;

    if (!draft || !draft.templateId || !draft.sessionId) {
      console.error("Missing required draft data for generation", draft);
      navigate('/main');
      return;
    }

    const generateSummary = async (): Promise<void> => {
      try {
        const request = {
          sessionId: draft.sessionId!,
          templateId: draft.templateId?.toString() || '',
          meetingStartTime: new Date(draft.startTime).toISOString(),
          transcriptText: draft.transcriptText || draft.transcript?.map(t => `${t.speaker}: ${t.text}`).join('\n')
        };

        const response = await $axios.meetings.createMeeting(request);
        const { id: minutesId } = response.body || {};

        if (!minutesId) {
          setErrorMessage('완료 정보가 누락되었습니다.');
          setShowErrorModal(true);
          return;
        }

        setCurrentStage('COMPLETED');
        setEmailStatus('SKIPPED');

        schedulePreviewNavigation(String(minutesId));
      } catch (error) {
        console.error("Failed to generate summary:", error);
        setErrorMessage('요약 생성 중 오류가 발생했습니다. 다시 시도해주세요.');
        setShowErrorModal(true);
      }
    };

    void generateSummary();
  }, [draft, navigate, asyncJobId]);

  const handleDownloadAudio = (): void => {
    if (!draft?.audioFile || downloadInteractionState !== 'idle') return;
    setDownloadInteractionState('preparing');

    const url = URL.createObjectURL(draft.audioFile);
    const a = document.createElement('a');
    try {
      a.href = url;
      a.download = `recording_${new Date().toISOString().slice(0, 19).replace(/:/g, '-')}.webm`;
      document.body.appendChild(a);
      a.click();
      setDownloadInteractionState('started');
    } finally {
      setTimeout(() => {
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
      }, 100);

      if (downloadInteractionTimerRef.current) {
        clearTimeout(downloadInteractionTimerRef.current);
      }
      downloadInteractionTimerRef.current = setTimeout(() => {
        setDownloadInteractionState('idle');
      }, 1800);
    }
  };

  const handleErrorClose = (): void => {
    setShowErrorModal(false);
    navigate('/meeting/template-selection');
  };

  const schedulePreviewNavigation = (minutesId: string): void => {
    window.sessionStorage.setItem(PREVIEW_MINUTES_ID_STORAGE_KEY, minutesId);
    window.location.assign('/meeting/preview');
  };

  const resolveStepState = (stepId: ProcessStep['id']): ProcessStepState => {
    const isEmailRunning = currentStage === 'EMAIL_IN_PROGRESS' || emailStatus === 'RUNNING';
    const isEmailTerminal = ['SENT', 'PARTIAL_FAILED', 'FAILED', 'SKIPPED'].includes(emailStatus);

    if (stepId === 1) return 'completed';
    if (stepId === 2) return currentStage === 'STT_IN_PROGRESS' ? 'active' : 'completed';
    if (stepId === 3) {
      if (currentStage === 'MINUTES_IN_PROGRESS') return 'active';
      return currentStage === 'STT_IN_PROGRESS' ? 'pending' : 'completed';
    }
    if (stepId === 4) {
      if (isEmailRunning) return 'active';
      if (emailStatus === 'PARTIAL_FAILED') return 'warning';
      if (emailStatus === 'FAILED') return 'failed';
      if (emailStatus === 'SKIPPED') return 'skipped';
      if (emailStatus === 'SENT') return 'completed';
      return 'pending';
    }
    return currentStage === 'COMPLETED' && isEmailTerminal ? 'completed' : 'pending';
  };

  const resolveStatusLabel = (stepId: ProcessStep['id'], stepState: ProcessStepState): string => {
    if (stepId === 4 && emailStatus === 'PARTIAL_FAILED') return '일부 실패';
    if (stepId === 4 && emailStatus === 'FAILED') return '실패';
    if (stepId === 4 && emailStatus === 'SKIPPED') return '건너뜀';
    if (stepState === 'completed') return '완료';
    if (stepState === 'active') return '처리중';
    return '대기중';
  };
  const activeStepId: ProcessStep['id'] | null =
    PROCESS_STEPS.find((step): boolean => resolveStepState(step.id) === 'active')?.id ?? null;
  const activeProgressSegmentCount = useLoopingStepProgress({
    activeKey: activeStepId,
    segmentCount: PROGRESS_SEGMENT_COUNT,
    intervalMs: PROGRESS_INTERVAL_MS,
  });

  return (
    <AppPageShell background="bg-white" className="flex min-h-screen flex-col font-sans text-[#121926]">
      <AppPageHeader
        title="회의 저장"
      />

      <main className="flex-1 bg-[#F8FAFC] shadow-[0px_1.25rem_1.5rem_-0.25rem_rgba(16,24,40,0.08),0px_0.5rem_0.5rem_-0.25rem_rgba(16,24,40,0.03)]">
        <AppPageContent className="flex flex-col gap-[2rem] py-[1.5rem]">
          <div className="flex w-full flex-col gap-[0.5rem]">
            <h2 className="whitespace-pre-line text-[1.375rem] font-semibold leading-[1.76rem] tracking-[-0.02em] text-[#121926]">
              {`녹음된 회의를\n기록하고 있습니다.`}
            </h2>
            <p className="text-[0.9375rem] font-medium leading-[1.40625rem] tracking-[-0.02em] text-[#697586]">
              잠시만 기다려주세요.
            </p>
          </div>

          <section
            data-testid="generating-process-card"
            className="flex w-full flex-col rounded-[0.75rem] bg-white p-[1.25rem] shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)]"
            aria-label="회의 저장 진행 상태"
          >
            {PROCESS_STEPS.map((step) => {
              const isLastStep = step.id === PROCESS_STEPS.length;
              const stepState = resolveStepState(step.id);
              const isActiveStep = stepState === 'active';
              const filledSegmentCount = isActiveStep ? activeProgressSegmentCount : 0;
              const statusLabel = resolveStatusLabel(step.id, stepState);
              const labelClassName = ['completed', 'skipped', 'warning', 'failed'].includes(stepState)
                ? 'text-[#4B5565]'
                : isActiveStep
                  ? 'text-[#121926] font-semibold'
                  : 'text-[#9AA4B2]';
              const statusClassName = stepState === 'failed'
                ? 'text-[#D92D20]'
                : stepState === 'warning'
                  ? 'text-[#F79009]'
                  : stepState === 'skipped'
                    ? 'text-[#697586]'
                    : stepState === 'completed'
                      ? 'text-[#17B26A]'
                      : isActiveStep
                        ? 'text-[#2B7FFF]'
                        : 'text-[#9AA4B2]';
              const markerClassName = stepState === 'failed'
                ? 'bg-[#D92D20] text-white'
                : stepState === 'warning'
                  ? 'bg-[#F79009] text-white'
                  : ['completed', 'skipped'].includes(stepState)
                    ? 'bg-[#17B26A] text-white'
                    : isActiveStep
                      ? 'bg-[#2B7FFF] text-white'
                      : 'bg-[#EEF2F6] text-[#9AA4B2]';

              return (
                <div
                  key={step.id}
                  data-testid={`generating-step-${step.id}`}
                  className={`flex w-full items-start gap-[0.875rem] ${isLastStep ? 'min-h-[1.5rem]' : 'min-h-[4.3125rem]'}`}
                  aria-label={`${step.label} ${statusLabel}`}
                >
                  <div className="flex w-[1.5rem] shrink-0 flex-col items-center">
                    <span className={`flex h-[1.5rem] w-[1.5rem] items-center justify-center rounded-[0.375rem] text-[1rem] font-medium leading-[1.28] tracking-[-0.02em] ${markerClassName}`}>
                      {['completed', 'skipped'].includes(stepState) ? (
                        <svg className="h-[0.9375rem] w-[0.9375rem]" viewBox="0 0 15 15" fill="none" aria-hidden="true">
                          <path d="M3.75 8.08594L6.21094 10.5469L11.8359 4.92188" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
                        </svg>
                      ) : stepState === 'failed' ? (
                        <span aria-hidden="true">!</span>
                      ) : (
                        step.id
                      )}
                    </span>
                    {!isLastStep && (
                      <span className="h-[2.8125rem] w-px bg-[#E3E8EF]" aria-hidden="true" />
                    )}
                  </div>

                  <div className={`flex min-w-0 flex-1 ${isActiveStep ? 'flex-col justify-center gap-[0.75rem]' : 'h-[1.5rem] items-center'}`}>
                    <div className="flex w-full items-center gap-[0.875rem]">
                      <span className={`min-w-0 flex-1 truncate text-[1rem] font-medium leading-[1.28] tracking-[-0.02em] ${labelClassName}`}>
                        {step.label}
                      </span>
                      <span className={`shrink-0 text-[0.875rem] font-medium leading-[1.28] tracking-[-0.02em] ${statusClassName}`}>
                        {statusLabel}
                      </span>
                    </div>

                    {isActiveStep && (
                      <div
                        data-testid={`generating-step-progress-${step.id}`}
                        data-progress-segment={filledSegmentCount}
                        className="flex h-[0.25rem] w-full items-start gap-[0.125rem] overflow-hidden rounded-[6.1875rem]"
                        aria-hidden="true"
                      >
                        {Array.from({ length: PROGRESS_SEGMENT_COUNT }).map((_, segmentIndex) => (
                          <span
                            key={`${step.id}-${segmentIndex}`}
                            className={`h-[0.25rem] flex-1 ${segmentIndex < filledSegmentCount ? 'bg-[#2B7FFF]' : 'bg-[#CDD5DF]'}`}
                          />
                        ))}
                      </div>
                    )}
                  </div>
                </div>
              );
            })}
          </section>
        </AppPageContent>
      </main>

      {showErrorModal && (
        <ConfirmModal
          isOpen={showErrorModal}
          title="처리 실패"
          message={errorMessage}
          onConfirm={handleErrorClose}
          onCancel={draft?.isRecording ? handleDownloadAudio : () => { }}
          confirmText="확인"
          cancelText={draft?.isRecording ? "오디오 파일 다운로드" : undefined}
        />
      )}
    </AppPageShell>
  );
};
