/**
 * Web 预览录音模拟：不请求麦克风、不产生真实文件，仅提供与原生一致的计时与状态。
 */
import { useCallback, useEffect, useRef, useState } from 'react';

export interface RecordedClip {
  uri: string;
  name: string;
  mimeType: string;
  durationMs: number;
}

export interface SentenceRecorder {
  isRecording: boolean;
  elapsedMs: number;
  permissionDenied: boolean;
  error: string | null;
  start: () => Promise<boolean>;
  stop: () => Promise<RecordedClip | null>;
  cancel: () => Promise<void>;
  clearError: () => void;
}

export interface SentenceRecorderOptions {
  maxDurationMs?: number;
  onAutoStop?: (clip: RecordedClip) => void;
}

const DEFAULT_MAX_DURATION_MS = 20_000;

function mockClip(durationMs: number): RecordedClip {
  return {
    uri: 'mock://sentence.m4a',
    name: `sentence-${Date.now()}.m4a`,
    mimeType: 'audio/m4a',
    durationMs,
  };
}

export function useSentenceRecorder(options: SentenceRecorderOptions = {}): SentenceRecorder {
  const maxDurationMs = options.maxDurationMs ?? DEFAULT_MAX_DURATION_MS;
  const onAutoStop = options.onAutoStop;

  const [isRecording, setIsRecording] = useState(false);
  const [elapsedMs, setElapsedMs] = useState(0);
  const [error, setError] = useState<string | null>(null);

  const timerRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const startedAtRef = useRef(0);
  const recordingRef = useRef(false);
  const autoStopFiredRef = useRef(false);
  const mountedRef = useRef(true);
  const onAutoStopRef = useRef(onAutoStop);

  useEffect(() => {
    onAutoStopRef.current = onAutoStop;
  }, [onAutoStop]);

  const clearTimer = useCallback(() => {
    if (timerRef.current !== null) {
      clearInterval(timerRef.current);
      timerRef.current = null;
    }
  }, []);

  const stopInternal = useCallback((durationOverrideMs?: number): RecordedClip | null => {
    if (!recordingRef.current) {
      return null;
    }
    clearTimer();
    recordingRef.current = false;
    const durationMs = durationOverrideMs ?? Math.max(0, Date.now() - startedAtRef.current);
    if (mountedRef.current) {
      setIsRecording(false);
      setElapsedMs(durationMs);
    }
    return mockClip(durationMs);
  }, [clearTimer]);

  const start = useCallback(async (): Promise<boolean> => {
    if (recordingRef.current) {
      return false;
    }
    setError(null);
    startedAtRef.current = Date.now();
    recordingRef.current = true;
    autoStopFiredRef.current = false;
    if (mountedRef.current) {
      setIsRecording(true);
      setElapsedMs(0);
    }
    clearTimer();
    timerRef.current = setInterval(() => {
      if (!recordingRef.current) {
        return;
      }
      const elapsed = Date.now() - startedAtRef.current;
      if (mountedRef.current) {
        setElapsedMs(elapsed);
      }
      if (elapsed >= maxDurationMs && !autoStopFiredRef.current) {
        autoStopFiredRef.current = true;
        const clip = stopInternal(maxDurationMs);
        if (clip && mountedRef.current) {
          onAutoStopRef.current?.(clip);
        }
      }
    }, 100);
    return true;
  }, [clearTimer, maxDurationMs, stopInternal]);

  const stop = useCallback(async (): Promise<RecordedClip | null> => stopInternal(), [stopInternal]);

  const cancel = useCallback(async (): Promise<void> => {
    if (!recordingRef.current) {
      return;
    }
    clearTimer();
    recordingRef.current = false;
    autoStopFiredRef.current = true;
    if (mountedRef.current) {
      setIsRecording(false);
      setElapsedMs(0);
    }
  }, [clearTimer]);

  const clearError = useCallback(() => setError(null), []);

  useEffect(() => () => {
    mountedRef.current = false;
    clearTimer();
    recordingRef.current = false;
  }, [clearTimer]);

  return {
    isRecording,
    elapsedMs,
    permissionDenied: false,
    error,
    start,
    stop,
    cancel,
    clearError,
  };
}
