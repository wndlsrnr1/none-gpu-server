import { useEffect, useState } from 'react';

type LoopingStepProgressKey = string | number | null;

interface UseLoopingStepProgressParams {
  activeKey: LoopingStepProgressKey;
  segmentCount: number;
  intervalMs: number;
}

interface LoopingStepProgressState {
  activeKey: LoopingStepProgressKey;
  filledSegmentCount: number;
}

const FIRST_FILLED_SEGMENT_COUNT = 1;

export function useLoopingStepProgress({
  activeKey,
  segmentCount,
  intervalMs,
}: UseLoopingStepProgressParams): number {
  const [progressState, setProgressState] = useState<LoopingStepProgressState>({
    activeKey,
    filledSegmentCount: FIRST_FILLED_SEGMENT_COUNT,
  });
  const hasActiveKeyChanged = progressState.activeKey !== activeKey;

  useEffect(() => {
    setProgressState({
      activeKey,
      filledSegmentCount: FIRST_FILLED_SEGMENT_COUNT,
    });

    if (activeKey === null) return;

    const intervalId = window.setInterval((): void => {
      setProgressState((currentState): LoopingStepProgressState => {
        if (currentState.activeKey !== activeKey) return currentState;

        return {
          activeKey,
          filledSegmentCount:
            currentState.filledSegmentCount >= segmentCount
              ? FIRST_FILLED_SEGMENT_COUNT
              : currentState.filledSegmentCount + 1,
        };
      });
    }, intervalMs);

    return (): void => {
      window.clearInterval(intervalId);
    };
  }, [activeKey, intervalMs, segmentCount]);

  if (hasActiveKeyChanged) {
    return FIRST_FILLED_SEGMENT_COUNT;
  }

  return progressState.filledSegmentCount;
}
