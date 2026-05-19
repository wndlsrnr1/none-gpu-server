import React, { useEffect, useMemo, useRef } from 'react';
import { AppPageContent } from '../../../../components/layout/AppPageLayout';
import type { WLKStreamMessage } from '../../../../services/sttService';

const RECORDING_MARK_ICON_PATH = '/assets/recording/meeting-flow-mark.svg';
const RECORDING_MICROPHONE_ICON_PATH = '/assets/recording/microphone.svg';
const RECORDING_STOP_ICON_PATH = '/assets/recording/stop-square.svg';

const waveformBarHeights = [
  'h-[0.125rem]',
  'h-[0.125rem]',
  'h-[0.1875rem]',
  'h-[0.4375rem]',
  'h-[1rem]',
  'h-[1.625rem]',
  'h-[1.25rem]',
  'h-[0.625rem]',
  'h-[1.875rem]',
  'h-[0.8125rem]',
  'h-[1.25rem]',
  'h-[0.375rem]',
  'h-[1rem]',
  'h-[0.625rem]',
  'h-[0.3125rem]',
  'h-[0.9375rem]',
  'h-[1.3125rem]',
  'h-[0.5rem]',
  'h-[0.125rem]',
  'h-[0.125rem]',
  'h-[1.125rem]',
  'h-[0.75rem]',
  'h-[1.5rem]',
  'h-[1rem]',
  'h-[0.5rem]',
  'h-[1.625rem]',
  'h-[0.75rem]',
  'h-[0.5625rem]',
  'h-[1.3125rem]',
  'h-[0.75rem]',
  'h-[1.125rem]',
  'h-[0.375rem]',
  'h-[0.8125rem]',
  'h-[1.5rem]',
  'h-[0.9375rem]',
  'h-[1.25rem]',
  'h-[0.5rem]',
  'h-[0.1875rem]',
];

const SPEAKING_LEVEL_THRESHOLD = 0.08;

interface RecordingStatusPanelProps {
  status: 'idle' | 'recording';
  durationText: string;
  audioLevel: number;
  isSpeaking: boolean;
}

const RecordingStatusPanel: React.FC<RecordingStatusPanelProps> = ({
  status,
  durationText,
  audioLevel,
  isSpeaking,
}) => {
  const isRecording = status === 'recording';
  const normalizedAudioLevel = Math.max(0, Math.min(1, audioLevel));
  const activeRadius = Math.round(3 + normalizedAudioLevel * 12);
  const centerIndex = Math.floor(waveformBarHeights.length / 2);

  return (
    <section className="relative z-[2] h-[8rem] w-full shrink-0">
      <div
        className={[
          'mx-auto flex h-[2.1875rem] w-fit items-center justify-center gap-[0.5rem] rounded-[6.1875rem] px-[1rem] py-[0.375rem]',
          isRecording ? 'bg-[rgba(240,68,56,0.2)]' : 'bg-[rgba(255,255,255,0.16)]',
        ].join(' ')}
      >
        <span
          aria-hidden="true"
          className={[
            'h-[0.375rem] w-[0.375rem] rounded-[6.1875rem]',
            isRecording ? 'bg-[#F04438]' : 'bg-[#9AA4B2]',
          ].join(' ')}
        />
        <span className="text-[0.9375rem] font-medium leading-[1.40625rem] tracking-[-0.02em] text-white">
          {isRecording ? durationText : '대기중'}
        </span>
      </div>

      {isRecording && (
        <div
          data-testid="recording-waveform"
          data-speaking={isSpeaking ? 'true' : 'false'}
          className="absolute left-0 right-0 top-[4.25rem] h-[2rem] overflow-hidden"
          aria-hidden="true"
        >
          <div className="absolute left-0 right-0 top-1/2 border-t border-dotted border-[#364152]" />
          <div className="relative z-[1] flex h-[2rem] items-center justify-center gap-[0.125rem]">
            {waveformBarHeights.map((heightClass, index) => {
              const isActiveBar = isSpeaking && Math.abs(index - centerIndex) <= activeRadius;
              const distanceFromCenter = Math.abs(index - centerIndex) / Math.max(1, centerIndex);
              const adaptiveScale = isActiveBar
                ? 0.72 + normalizedAudioLevel * (0.75 + (1 - distanceFromCenter) * 0.55)
                : 0.24;
              const barOpacity = isActiveBar ? 0.88 + normalizedAudioLevel * 0.12 : 0.34;

              return (
                <span
                  key={`${heightClass}-${index}`}
                  data-waveform-bar={isActiveBar ? 'active' : 'idle'}
                  data-active={isActiveBar ? 'true' : 'false'}
                  className={[
                    heightClass,
                    'w-[0.09375rem] origin-center rounded-[6.1875rem] transition-[transform,opacity,background-color] duration-150 ease-out',
                    isActiveBar ? 'bg-white' : 'bg-[#364152]',
                  ].join(' ')}
                  style={{
                    opacity: barOpacity,
                    transform: `scaleY(${adaptiveScale.toFixed(2)})`,
                  }}
                />
              );
            })}
          </div>
        </div>
      )}
    </section>
  );
};

interface RecordingContentProps {
  status: 'idle' | 'recording';
  durationText: string;
  streamPayload: WLKStreamMessage | null;
  audioLevel: number;
  hasAudioLevelSignal: boolean;
}

function splitBySentences(text: string): string[] {
  const sentencePattern = /([^.!?。！？]+[.!?。！？]+)/g;
  const matches = text.match(sentencePattern);

  if (!matches) {
    return [text];
  }

  const lastMatch = matches[matches.length - 1];
  const lastIndex = text.lastIndexOf(lastMatch) + lastMatch.length;
  const remaining = text.slice(lastIndex).trim();

  return remaining ? [...matches, remaining] : matches;
}

function buildTranscriptBubbles(
  status: 'idle' | 'recording',
  streamPayload: WLKStreamMessage | null,
): string[] {
  if (status !== 'recording') {
    return [];
  }

  const streamStatus = streamPayload?.status ?? '';
  const lines = streamPayload?.lines ?? [];
  const bufferTranscription = streamPayload?.buffer_transcription?.trim() ?? '';
  const bufferDiarization = streamPayload?.buffer_diarization?.trim() ?? '';
  const bufferTranslation = streamPayload?.buffer_translation?.trim() ?? '';
  const bubbles: string[] = [];

  if (streamStatus === 'no_audio_detected') {
    return ['오디오가 감지되지 않았습니다.'];
  }

  lines.forEach((item, lineIndex) => {
    if (item.speaker === -2) {
      return;
    }

    const sentences = splitBySentences(item.text ?? '').map(sentence => sentence.trim()).filter(Boolean);
    const isLastLine = lineIndex === lines.length - 1;

    sentences.forEach((sentence, sentenceIndex) => {
      const isLastSentence = isLastLine && sentenceIndex === sentences.length - 1;
      const additions = isLastSentence
        ? [bufferDiarization, bufferTranscription, bufferTranslation && `[${bufferTranslation}]`].filter(Boolean)
        : [];

      bubbles.push([sentence, ...additions].join(' ').trim());
    });
  });

  if (bubbles.length === 0) {
    const pendingText = [bufferDiarization, bufferTranscription, bufferTranslation && `[${bufferTranslation}]`]
      .filter(Boolean)
      .join(' ')
      .trim();

    if (pendingText) {
      return [pendingText];
    }
  }

  return bubbles.length > 0 ? bubbles : ['.....'];
}

function hasStreamSpeechSignal(streamPayload: WLKStreamMessage | null): boolean {
  if (!streamPayload || streamPayload.status === 'no_audio_detected') {
    return false;
  }

  const hasLineText = (streamPayload.lines ?? []).some(item => item.speaker !== -2 && Boolean(item.text?.trim()));
  const hasBufferText = Boolean(
    streamPayload.buffer_diarization?.trim()
    || streamPayload.buffer_transcription?.trim()
    || streamPayload.buffer_translation?.trim(),
  );

  return hasLineText || hasBufferText;
}

export const RecordingContent: React.FC<RecordingContentProps> = ({
  status,
  durationText,
  streamPayload,
  audioLevel,
  hasAudioLevelSignal,
}) => {
  const scrollRef = useRef<HTMLDivElement>(null);
  const transcriptBubbles = useMemo(
    () => buildTranscriptBubbles(status, streamPayload),
    [status, streamPayload],
  );
  const isSpeaking = status === 'recording'
    && (
      audioLevel > SPEAKING_LEVEL_THRESHOLD
      || (!hasAudioLevelSignal && hasStreamSpeechSignal(streamPayload))
    );

  useEffect(() => {
    if (scrollRef.current) {
      scrollRef.current.scrollTo({ top: scrollRef.current.scrollHeight, behavior: 'smooth' });
    }
  }, [transcriptBubbles]);

  return (
    <AppPageContent
      as="main"
      data-testid="recording-content"
      className="relative flex min-h-0 flex-1 flex-col items-center justify-end gap-[1.25rem] overflow-hidden pb-[1.5rem] pt-[1.5rem] text-white"
    >
      <img
        src={RECORDING_MARK_ICON_PATH}
        alt=""
        aria-hidden="true"
        className="pointer-events-none absolute left-1/2 top-1/2 z-0 h-[15.625rem] w-[12.9375rem] -translate-x-1/2 -translate-y-1/2 opacity-[0.3]"
      />

      <RecordingStatusPanel
        status={status}
        durationText={durationText}
        audioLevel={audioLevel}
        isSpeaking={isSpeaking}
      />

      {status === 'idle' ? (
        <section className="relative z-[2] flex min-h-0 w-full flex-1 flex-col items-center justify-end pb-[1.125rem] text-center">
          <h2 className="text-[1.125rem] font-semibold leading-[1.4375rem] tracking-[-0.02em] text-white">
            회의 준비
          </h2>
          <p className="mt-[0.75rem] text-[0.9375rem] font-normal leading-[1.40625rem] tracking-[-0.02em] text-white/50">
            버튼을 눌러 회의 기록을 시작하세요.
          </p>
        </section>
      ) : (
        <section
          ref={scrollRef}
          className="no-scrollbar relative z-[2] flex min-h-0 w-full flex-1 flex-col justify-end gap-[0.875rem] overflow-y-auto py-[1.5rem]"
        >
          {transcriptBubbles.map((bubble, index) => (
            <div
              key={`${bubble}-${index}`}
              className="w-fit max-w-[18.625rem] rounded-[0.75rem_0.75rem_0.75rem_0] bg-[#202939] px-[1rem] py-[0.75rem]"
            >
              <p className="whitespace-pre-wrap text-[0.9375rem] font-medium leading-[1.40625rem] tracking-[-0.02em] text-white">
                {bubble}
              </p>
            </div>
          ))}
        </section>
      )}
    </AppPageContent>
  );
};

interface RecordingControlsProps {
  status: 'idle' | 'recording';
  onStart: () => void;
  onStop: () => void;
}

export const RecordingControls: React.FC<RecordingControlsProps> = ({
  status,
  onStart,
  onStop,
}) => {
  const isRecording = status === 'recording';

  return (
    <AppPageContent
      as="footer"
      className={[
        'relative z-[3] shrink-0',
        isRecording ? 'h-[9.8125rem]' : 'h-[7.75rem]',
      ].join(' ')}
    >
      {isRecording && (
        <p className="pointer-events-none absolute bottom-[8.375rem] left-0 right-0 text-center text-[0.9375rem] font-normal leading-[1.40625rem] tracking-[-0.02em] text-white/50">
          탭하여 회의 종료
        </p>
      )}

      <button
        type="button"
        onClick={isRecording ? onStop : onStart}
        aria-label={isRecording ? '회의 종료' : '회의 기록 시작'}
        className={[
          'absolute bottom-[2.75rem] left-1/2 flex h-[5rem] w-[5rem] -translate-x-1/2 items-center justify-center rounded-[6.1875rem] transition active:scale-95',
          isRecording ? 'bg-white' : 'bg-[#F04438]',
        ].join(' ')}
      >
        <img
          src={isRecording ? RECORDING_STOP_ICON_PATH : RECORDING_MICROPHONE_ICON_PATH}
          alt=""
          aria-hidden="true"
          className="h-[2rem] w-[2rem]"
        />
      </button>
    </AppPageContent>
  );
};
