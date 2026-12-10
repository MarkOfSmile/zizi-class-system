/**
 * 原生录音封装：expo-audio 录制 m4a，20 秒封顶并自动停止。
 */
import {
  RecordingPresets,
  requestRecordingPermissionsAsync,
  setAudioModeAsync,
  useAudioRecorder,
  useAudioRecorderState,
} from 'expo-audio';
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
  /** 录音上限，默认 20 秒。 */
  maxDurationMs?: number;
  /** 达到上限自动停止后回调，每次录音只触发一次。 */
  onAutoStop?: (clip: RecordedClip) => void;
}

const DEFAULT_MAX_DURATION_MS = 20_000;

function mimeTypeFor(uri: string): string {
  return uri.toLowerCase().endsWith('.wav') ? 'audio/wav' : 'audio/m4a';
}

export function useSentenceRecorder(options: SentenceRecorderOptions = {}): SentenceRecorder {
  const maxDurationMs = options.maxDurationMs ?? DEFAULT_MAX_DURATION_MS;
  const onAutoStop = options.onAutoStop;
  const recorder = useAudioRecorder(RecordingPresets.HIGH_QUALITY);
  const recorderState = useAudioRecorderState(recorder, 100);

  const [isRecording, setIsRecording] = useState(false);
  const [elapsedMs, setElapsedMs] = useState(0);
  const [permissionDenied, setPermissionDenied] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const timerRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const startedAtRef = useRef(0);
  const recordingRef = useRef(false);
  const stoppingRef = useRef(false);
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

  const resetAudioMode = useCallback(() => {
    setAudioModeAsync({ allowsRecording: false }).catch(() => undefined);
  }, []);

  const finish = useCallback(async (durationOverrideMs?: number): Promise<RecordedClip | null> => {
    if (!recordingRef.current || stoppingRef.current) {
      return null;
    }
    stoppingRef.current = true;
    clearTimer();
    const durationMs = durationOverrideMs ?? Math.max(0, Date.now() - startedAtRef.current);
    recordingRef.current = false;
    if (mountedRef.current) {
      setIsRecording(false);
      setElapsedMs(durationMs);
    }
    try {
      await recorder.stop();
      resetAudioMode();
      const uri = recorder.uri;
      if (!uri) {
        if (mountedRef.current) {
          setError('录音失败，请重试');
        }
        return null;
      }
      return {
        uri,
        name: `sentence-${Date.now()}.m4a`,
        mimeType: mimeTypeFor(uri),
        durationMs,
      };
    } catch {
      resetAudioMode();
      if (mountedRef.current) {
        setError('录音失败，请重试');
      }
      return null;
    } finally {
      stoppingRef.current = false;
    }
  }, [clearTimer, recorder, resetAudioMode]);

  const start = useCallback(async (): Promise<boolean> => {
    if (recordingRef.current) {
      return false;
    }
    setError(null);
    setPermissionDenied(false);
    try {
      const permission = await requestRecordingPermissionsAsync();
      if (!permission.granted) {
        if (mountedRef.current) {
          setPermissionDenied(true);
        }
        return false;
      }
      await setAudioModeAsync({ allowsRecording: true, playsInSilentMode: true });
      await recorder.prepareToRecordAsync();
      recorder.record();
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
          void finish(maxDurationMs).then((clip) => {
            if (clip && mountedRef.current) {
              onAutoStopRef.current?.(clip);
            }
          });
        }
      }, 100);
      return true;
    } catch {
      recordingRef.current = false;
      clearTimer();
      resetAudioMode();
      if (mountedRef.current) {
        setError('录音启动失败，请重试');
      }
      return false;
    }
  }, [clearTimer, finish, maxDurationMs, recorder, resetAudioMode]);

  const stop = useCallback(async (): Promise<RecordedClip | null> => {
    if (!recordingRef.current) {
      return null;
    }
    return finish();
  }, [finish]);

  const cancel = useCallback(async (): Promise<void> => {
    if (!recordingRef.current) {
      return;
    }
    recordingRef.current = false;
    autoStopFiredRef.current = true;
    clearTimer();
    if (mountedRef.current) {
      setIsRecording(false);
      setElapsedMs(0);
    }
    try {
      await recorder.stop();
    } catch {
      // 取消录音时忽略停止失败
    }
    resetAudioMode();
  }, [clearTimer, recorder, resetAudioMode]);

  const clearError = useCallback(() => setError(null), []);

  useEffect(() => () => {
    mountedRef.current = false;
    clearTimer();
    if (recordingRef.current) {
      recordingRef.current = false;
      recorder.stop().catch(() => undefined);
      setAudioModeAsync({ allowsRecording: false }).catch(() => undefined);
    }
  }, [clearTimer, recorder]);

  // 原生录音状态约每 100ms 刷新一次，用于校正本地计时。
  useEffect(() => {
    if (recordingRef.current && recorderState.durationMillis > 0) {
      setElapsedMs(recorderState.durationMillis);
    }
  }, [recorderState.durationMillis]);

  return {
    isRecording,
    elapsedMs,
    permissionDenied,
    error,
    start,
    stop,
    cancel,
    clearError,
  };
}
