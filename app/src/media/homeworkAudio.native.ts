/**
 * 作业整篇音频播放：expo-audio 播放/暂停，不提供拖动进度。
 */
import { setAudioModeAsync, useAudioPlayer, useAudioPlayerStatus } from 'expo-audio';
import { useCallback, useEffect, useRef, useState } from 'react';

export interface HomeworkAudioSource {
  uri: string;
  headers: Record<string, string>;
}

export interface HomeworkAudioController {
  playing: boolean;
  positionMs: number;
  durationMs: number;
  play: () => void;
  playFrom: (positionMs: number) => void;
  pause: () => void;
  stop: () => void;
  error: string | null;
}

export function useHomeworkAudio(source: HomeworkAudioSource | null): HomeworkAudioController {
  const player = useAudioPlayer(source, { updateInterval: 250 });
  const status = useAudioPlayerStatus(player);
  const [error, setError] = useState<string | null>(null);
  const sourceUriRef = useRef<string | null>(source?.uri ?? null);
  const mountedRef = useRef(true);

  // iOS 上 expo-audio 默认是 ambient 类别，会被静音键压掉；课文音频在静音下也必须出声。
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
            setError('音频加载失败，请重试');
          }
        });
      }
    }
    sourceUriRef.current = uri;
  }, [player, source]);

  const play = useCallback(() => {
    if (!source) {
      setError('音频加载失败，请重试');
      return;
    }
    setError(null);
    try {
      player.play();
    } catch {
      setError('播放失败，请重试');
    }
  }, [player, source]);

  const playFrom = useCallback((positionMs: number) => {
    if (!source) {
      setError('音频加载失败，请重试');
      return;
    }
    setError(null);
    const seconds = Math.max(0, positionMs) / 1000;
    player.seekTo(seconds)
      .then(() => player.play())
      .catch(() => setError('播放失败，请重试'));
  }, [player, source]);

  const pause = useCallback(() => {
    try {
      player.pause();
    } catch {
      // 暂停失败不阻断页面
    }
  }, [player]);

  const stop = useCallback(() => {
    try {
      player.pause();
      player.seekTo(0).catch(() => undefined);
    } catch {
      // 停止失败不阻断页面
    }
  }, [player]);

  useEffect(() => () => {
    mountedRef.current = false;
    try {
      player.pause();
    } catch {
      // 卸载时忽略播放器错误
    }
  }, [player]);

  return {
    playing: status.playing,
    positionMs: Math.round((status.currentTime ?? 0) * 1000),
    durationMs: Math.round((status.duration ?? 0) * 1000),
    play,
    playFrom,
    pause,
    stop,
    error,
  };
}
