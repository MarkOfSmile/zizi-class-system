/**
 * 原生录音封装：expo-audio 录制 m4a，20 秒封顶并自动停止。
 */
import {
  RecordingPresets,
  getRecordingPermissionsAsync,
  requestRecordingPermissionsAsync,
  setAudioModeAsync,
  useAudioRecorder,
  useAudioRecorderState,
} from 'expo-audio';
import { useCallback, useEffect, useRef, useState } from 'react';
import { AppState } from 'react-native';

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

  // 进入录音页即检查麦克风权限：仅在系统尚未询问过时主动弹一次授权框。
  // 已经拒绝时留给用户点录音再引导去设置，避免一进页面就弹窗。
  useEffect(() => {
    let active = true;
    void (async () => {
      try {
        const current = await getRecordingPermissionsAsync();
        if (!active || current.granted || current.status !== 'undetermined') {
          return;
        }
        const requested = await requestRecordingPermissionsAsync();
        if (active && !requested.granted) {
          setPermissionDenied(true);
        }
      } catch (permissionError) {
        console.warn('[recorder] 获取麦克风权限失败', permissionError);
      }
    })();
    return () => {
      active = false;
    };
  }, []);

  // 从系统设置返回后刷新权限，已授权则清除拒绝状态。
  useEffect(() => {
    const subscription = AppState.addEventListener('change', (state) => {
      if (state !== 'active') {
        return;
      }
      void getRecordingPermissionsAsync()
        .then((permission) => {
          if (mountedRef.current && permission.granted) {
            setPermissionDenied(false);
          }
        })
        .catch(() => undefined);
    });
    return () => subscription.remove();
  }, []);

  const clearTimer = useCallback(() => {
    if (timerRef.current !== null) {
      clearInterval(timerRef.current);
      timerRef.current = null;
    }
  }, []);

  // setAudioModeAsync 在 iOS 是整体覆盖而非合并：复位时必须带上 playsInSilentMode，
  // 否则会退回默认的 ambient 类别，录完一句后示范播放又被静音键压掉。
  const resetAudioMode = useCallback(() => {
    setAudioModeAsync({ allowsRecording: false, playsInSilentMode: true }).catch(() => undefined);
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
        console.warn('[recorder] 麦克风权限未授予', permission.status, 'canAskAgain=', permission.canAskAgain);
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
    } catch (startError) {
      console.warn('[recorder] 启动录音失败', startError);
      recordingRef.current = false;
      clearTimer();
      resetAudioMode();
      if (mountedRef.current) {
        const message = startError instanceof Error ? startError.message : '';
        setError(
          message.includes('native module')
            ? '当前安装包缺少录音模块，请重新安装 App'
            : '录音启动失败，请重试',
        );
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
      setAudioModeAsync({ allowsRecording: false, playsInSilentMode: true }).catch(() => undefined);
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
