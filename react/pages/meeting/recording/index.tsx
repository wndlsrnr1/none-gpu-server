
import React, { useState, useEffect, useRef } from 'react';
import { useLocation, useNavigate } from 'react-router';
import { sttService, type WLKStreamMessage } from '../../../services/sttService';
import { RecordingContent, RecordingControls } from './components/RecordingVisualizer';
import { meetingsMutations } from '../../../api/modules/meetings';
import $axios from '../../../api/controller';
import { RecoveryNavigationState } from '../../../types';
import { AppPageHeader, AppPageShell } from '../../../components/layout/AppPageLayout';

interface RecordingPageProps {
  onRecordingComplete: (file: File, sessionId?: number, recoveryMode?: boolean) => void;
}

/**
 * RecordingPage Controller
 * Manages Gemini API connection, Audio Timer, and Navigation
 */
export const RecordingPage: React.FC<RecordingPageProps> = ({ onRecordingComplete }) => {
  const navigate = useNavigate();
  const location = useLocation();
  const recoveryState = location.state as RecoveryNavigationState | null;
  const [streamPayload, setStreamPayload] = useState<WLKStreamMessage | null>(null);
  const [status, setStatus] = useState<'idle' | 'recording'>('idle');
  const [duration, setDuration] = useState(0);
  const [audioLevel, setAudioLevel] = useState(0);
  const [hasAudioLevelSignal, setHasAudioLevelSignal] = useState(false);
  const timerRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const wakeLockRef = useRef<WakeLockSentinel | null>(null);
  const reconnectTimerRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const cleanupTimerRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const [isCancelModalOpen, setIsCancelModalOpen] = useState(false);
  const recordingSessionIdRef = useRef<number | null>(null);

  const RECONNECT_INTERVAL = 10 * 60 * 1000;
  // const RECONNECT_INTERVAL = 10 * 1000; //10초 테스트용 todo: 테스트 이후에 10분으로 복원하기

  const handleReconnect = async () => {
    if (status !== 'recording') return;
    if (!recordingSessionIdRef.current) return;
    console.log("🔄 WebSocket reconnecting...");
    try {
      const realtimeGrant = await $axios.stt.issueRealtimeGrant(recordingSessionIdRef.current);
      await sttService.reconnect(
        (payload: WLKStreamMessage) => setStreamPayload(payload),
        (error: string) => {
          console.error("STT Reconnect Error:", error);
        },
        () => {},
        {
          externalSttToken: realtimeGrant.externalSttToken,
          onReconnect: () => console.log("WebSocket reconnected"),
        }
      );
    } catch (e) {
      console.error("Reconnect failed:", e);
    }
  };

  const handleCleanup = () => {
    const elements = document.querySelectorAll('[data-hidden-message="true"]');
    if (elements.length === 0) return;

    elements.forEach((el, index) => {
      const element = el as HTMLElement;
      element.style.transition = 'all 0.6s cubic-bezier(0.4, 0, 0.2, 1)';
      element.style.opacity = '0';
      element.style.transform = 'translateY(-20px)';
      element.style.pointerEvents = 'none';

      setTimeout(() => {
        element.remove();
      }, 600 + index * 50);
    });

    console.log('🧹 Cleaned up hidden message elements');
  };

  useEffect(() => {
    return () => {
      if (timerRef.current) clearInterval(timerRef.current);
      if (reconnectTimerRef.current) clearInterval(reconnectTimerRef.current);
      if (cleanupTimerRef.current) clearInterval(cleanupTimerRef.current);
      sttService.disconnect();
      if (wakeLockRef.current) {
        wakeLockRef.current.release().catch(() => {});
        wakeLockRef.current = null;
      }
    };
  }, []);

  useEffect(() => {
    if (status === 'recording') {
      reconnectTimerRef.current = setInterval(handleReconnect, RECONNECT_INTERVAL);
      cleanupTimerRef.current = setInterval(handleCleanup, RECONNECT_INTERVAL);
    } else {
      if (reconnectTimerRef.current) {
        clearInterval(reconnectTimerRef.current);
        reconnectTimerRef.current = null;
      }
      if (cleanupTimerRef.current) {
        clearInterval(cleanupTimerRef.current);
        cleanupTimerRef.current = null;
      }
    }

    return () => {
      if (reconnectTimerRef.current) {
        clearInterval(reconnectTimerRef.current);
        reconnectTimerRef.current = null;
      }
      if (cleanupTimerRef.current) {
        clearInterval(cleanupTimerRef.current);
        cleanupTimerRef.current = null;
      }
    };
  }, [status]);

  useEffect(() => {
    const manageWakeLock = async () => {
      if (!('wakeLock' in navigator)) {
        return;
      }

      try {
        if (status === 'recording' && !wakeLockRef.current) {
          wakeLockRef.current = await navigator.wakeLock.request('screen');
          console.log('Wake Lock requested');
        } else if (status === 'idle' && wakeLockRef.current) {
          await wakeLockRef.current.release();
          wakeLockRef.current = null;
          console.log('Wake Lock released');
        }
      } catch (err) {
        console.error('Wake Lock error:', err);
      }
    };

    manageWakeLock();
  }, [status]);

  useEffect(() => {
    const handleVisibilityChange = async () => {
      if (!('wakeLock' in navigator)) {
        return;
      }

      if (document.visibilityState === 'visible' && status === 'recording' && !wakeLockRef.current) {
        try {
          wakeLockRef.current = await navigator.wakeLock.request('screen');
          console.log('Wake Lock re-acquired after visibility change');
        } catch (err) {
          console.error('Wake Lock re-acquisition error:', err);
        }
      }
    };

    document.addEventListener('visibilitychange', handleVisibilityChange);
    return () => document.removeEventListener('visibilitychange', handleVisibilityChange);
  }, [status]);

  const handleStart = async () => {
    setDuration(0);
    setStatus('recording');
    setStreamPayload(null);
    setAudioLevel(0);
    setHasAudioLevelSignal(false);

    timerRef.current = setInterval(() => {
      setDuration(prev => prev + 1);
    }, 1000);

    try {
      const bootstrap = await meetingsMutations.startRecordingSession({
        sessionId: recoveryState?.sessionId,
        recoveryMode: recoveryState?.recoveryMode,
      });
      recordingSessionIdRef.current = bootstrap.sessionId;
      const realtimeGrant = await $axios.stt.issueRealtimeGrant(bootstrap.sessionId);

      await sttService.connect(
        (payload: WLKStreamMessage) => setStreamPayload(payload),
        (error: string) => {
          console.error("STT Error:", error);
          alert(error);
          setStatus('idle');
          setAudioLevel(0);
          setHasAudioLevelSignal(false);
          if (timerRef.current) clearInterval(timerRef.current);
        },
        () => {},
        {
          sessionId: bootstrap.sessionId,
          backupWsUrl: bootstrap.backupWsUrl,
          externalSttToken: realtimeGrant.externalSttToken,
          onAudioLevel: (level: number) => {
            setHasAudioLevelSignal(true);
            setAudioLevel(level);
          },
        }
      );
    } catch (e) {
      console.error("Connection failed", e);
      setStatus('idle');
      setAudioLevel(0);
      setHasAudioLevelSignal(false);
      if (timerRef.current) clearInterval(timerRef.current);
    }
  };

  const handleStop = async () => {
    if (timerRef.current) clearInterval(timerRef.current);
    setAudioLevel(0);
    setHasAudioLevelSignal(false);
    
    // 1. Get audio blob and stop session
    const audioBlob = await sttService.stopSession();
    
    if (audioBlob) {
      const file = new File([audioBlob], `recording_${Date.now()}.webm`, { type: audioBlob.type });
      const shouldUseRecoveryMode = Boolean(recoveryState?.recoveryMode && recordingSessionIdRef.current);
      // 2. Delegate completion flow to parent (which handles Upload -> STT -> Polling)
      onRecordingComplete(file, recordingSessionIdRef.current ?? undefined, shouldUseRecoveryMode);
    } else {
      console.warn("No audio recording found.");
      navigate('/main');
    }
  };

  const formatTime = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  };

  return (
    <AppPageShell
      background="bg-[#121926]"
      className="fixed inset-0 z-50 flex flex-col overflow-hidden text-white"
    >
      <AppPageHeader
        title="새 회의 기록"
        tone="dark"
        titleAlign="center"
        showBorder={false}
        className="bg-[#121926]"
        // 녹음 중 데이터 손실 방지를 위해 history back 대신 취소 확인을 연다.
        onBack={() => setIsCancelModalOpen(true)}
      />

      {isCancelModalOpen && (
        <div className="fixed inset-0 z-[100] flex items-center justify-center bg-black/70 p-4">
          <section
            role="dialog"
            aria-modal="true"
            aria-labelledby="recording-cancel-title"
            aria-describedby="recording-cancel-description"
            className="w-full max-w-[20.5rem] overflow-hidden rounded-[1rem] bg-white shadow-[0px_0.75rem_1rem_-0.25rem_rgba(16,24,40,0.08),0px_0.25rem_0.375rem_-0.125rem_rgba(16,24,40,0.03)]"
          >
            <div className="flex flex-col items-center justify-center gap-[1rem] bg-white px-[1.25rem] pb-[1.25rem] pt-[2rem] text-center">
              <div className="flex w-full flex-col items-center gap-[0.5rem]">
                <h2
                  id="recording-cancel-title"
                  className="w-full text-center text-[1.125rem] font-semibold leading-[1.44rem] tracking-[-0.02em] text-[#121926]"
                >
                  회의 취소
                </h2>
                <p
                  id="recording-cancel-description"
                  className="w-full whitespace-pre-line break-keep text-center text-[0.9375rem] font-normal leading-[1.40625rem] tracking-[-0.02em] text-[#697586]"
                >
                  {`회의를 취소하시겠습니까?\n저장되지 않은 데이터는 사라집니다.`}
                </p>
              </div>
            </div>

            <div className="flex items-center gap-[0.75rem] bg-white px-[1rem] pb-[1rem] pt-[0.75rem]">
              <button
                type="button"
                onClick={() => setIsCancelModalOpen(false)}
                className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] border border-[#E3E8EF] bg-white px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.44rem] tracking-[-0.02em] text-[#121926] shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition active:scale-[0.98]"
              >
                닫기
              </button>
              <button
                type="button"
                onClick={() => {
                  sttService.disconnect();
                  navigate('/main');
                }}
                className="flex h-[3.4375rem] flex-1 items-center justify-center rounded-[0.5rem] bg-[#F04438] px-[1.375rem] py-[1rem] text-[1.125rem] font-semibold leading-[1.44rem] tracking-[-0.02em] text-white shadow-[0px_0.0625rem_0.125rem_rgba(16,24,40,0.05)] transition active:scale-[0.98]"
              >
                회의 취소
              </button>
            </div>
          </section>
        </div>
      )}

      <RecordingContent
        status={status}
        durationText={formatTime(duration)}
        streamPayload={streamPayload}
        audioLevel={audioLevel}
        hasAudioLevelSignal={hasAudioLevelSignal}
      />

      <RecordingControls 
        status={status}
        onStart={handleStart}
        onStop={handleStop}
      />
    </AppPageShell>
  );
};
