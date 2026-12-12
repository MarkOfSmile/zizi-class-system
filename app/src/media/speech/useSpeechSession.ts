/**
 * 评测会话 Hook。
 *
 * <p>PCM 采集使用 expo-audio 的 `useAudioStream`（16kHz、单声道、int16），
 * 与命令式 API 共用同一个会话引擎；页面用 Hook 时可以拿到 `isRecording`
 * 驱动界面状态。</p>
 */
import { useAudioStream } from 'expo-audio';
import { useCallback, useEffect, useMemo } from 'react';
import { speechSession } from './runtime';
import type {
  SpeechPcmStream,
  SpeechRawResult,
  SpeechSessionHook,
  SpeechStartParams,
} from './types';

/** 当前会话的 PCM 流由 Hook 的 AudioStream 提供。 */
export function useSpeechSession(): SpeechSessionHook {
  const { stream, isStreaming } = useAudioStream({
    sampleRate: 16000,
    channels: 1,
    encoding: 'int16',
    onBuffer: (buffer) => {
      speechSession.handleBuffer({ data: buffer.data });
    },
  });

  const pcmStream = useMemo<SpeechPcmStream>(() => ({
    start: () => stream.start(),
    stop: () => stream.stop(),
  }), [stream]);

  // 页面卸载等同于离开录音现场：取消评测并丢弃本次录音。
  useEffect(() => () => {
    void speechSession.cancel();
  }, []);

  const start = useCallback(
    (params: SpeechStartParams) => speechSession.start({ ...params, pcmStream }),
    [pcmStream],
  );
  const stop = useCallback((): Promise<SpeechRawResult> => speechSession.stop(), []);
  const cancel = useCallback((): Promise<void> => speechSession.cancel(), []);

  return {
    isRecording: isStreaming,
    start,
    stop,
    cancel,
  };
}
