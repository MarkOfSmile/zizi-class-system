/**
 * 原生态范音频播放：expo-audio 播放整篇音频的指定区间。
 */
import { setAudioModeAsync, useAudioPlayer, useAudioPlayerStatus } from 'expo-audio';
import { useCallback, useEffect, useRef, useState } from 'react';

export interface DemoAudioSource {
  uri: string;
  headers: Record<string, string>;
}

export interface DemoAudioController {
  playing: boolean;
  positionMs: number;
  playRange: (startMs: number, endMs: number) => void;
  stop: () => void;
  error: string | null;
}

export function useDemoAudio(source: DemoAudioSource | null): DemoAudioController {
  const player = useAudioPlayer(source, { updateInterval: 100 });
  const status = useAudioPlayerStatus(player);
  const [error, setError] = useState<string | null>(null);
  const endTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const sourceUriRef = useRef<string | null>(source?.uri ?? null);
  const mountedRef = useRef(true);

  const clearEndTimer = useCallback(() => {
    if (endTimerRef.current !== null) {
      clearTimeout(endTimerRef.current);
      endTimerRef.current = null;
    }
  }, []);

  // iOS 上 expo-audio 默认是 ambient 类别，会被静音键压掉；示范音频在静音下也必须出声。
  useEffect(() => {
    void setAudioModeAsync({ playsInSilentMode: true }).catch(() => undefined);
  }, []);

  useEffect(() => {
    const uri = source?.uri ?? null;
    if (uri !== null && uri !== sourceUriRef.current) {
      try {
        player.replace(source);
      } catch {
        queueMicrotask(() => {
          if (mountedRef.current) {
            setError('示范播放失败，请重试');
          }
        });
      }
    }
    sourceUriRef.current = uri;
  }, [player, source]);

  const playRange = useCallback((startMs: number, endMs: number) => {
    if (!source) {
      setError('示范音频准备中');
      return;
    }
    setError(null);
    clearEndTimer();
    const startSeconds = Math.max(0, startMs) / 1000;
    const durationMs = Math.max(0, endMs - startMs);
    player.seekTo(startSeconds)
      .then(() => {
        player.play();
        if (durationMs > 0) {
          endTimerRef.current = setTimeout(() => {
            player.pause();
            endTimerRef.current = null;
          }, durationMs);
        }
      })
      .catch(() => {
        if (mountedRef.current) {
          setError('示范播放失败，请重试');
        }
      });
  }, [clearEndTimer, player, source]);

  const stop = useCallback(() => {
    clearEndTimer();
    player.pause();
    player.seekTo(0).catch(() => undefined);
  }, [clearEndTimer, player]);

  useEffect(() => () => {
    mountedRef.current = false;
    clearEndTimer();
    player.pause();
  }, [clearEndTimer, player]);

  return {
    playing: status.playing,
    positionMs: Math.round(status.currentTime * 1000),
    playRange,
    stop,
    error,
  };
}
