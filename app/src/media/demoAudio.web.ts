/**
 * Web 预览示范播放：向业务接口取签名直链后交给浏览器 Audio 播放（不进本地缓存）。
 */
import { useCallback, useEffect, useRef, useState } from 'react';
import { resolveStorageUrl } from '../api/storage';

export interface AudioPlaybackLink {
  url: string;
  /** 后端 Long 序列化为字符串；兼容数字 */
  size?: number | string | null;
  contentType?: string | null;
  fileName?: string | null;
}

export interface DemoAudioSource {
  audioVersion?: string | null;
  loadLink: () => Promise<AudioPlaybackLink>;
}

export interface DemoAudioController {
  playing: boolean;
  positionMs: number;
  playRange: (startMs: number, endMs: number) => void;
  stop: () => void;
  error: string | null;
  ready: boolean;
  downloading: boolean;
  downloadPercent: number;
  retry: () => void;
}

const WEB_PREVIEW_ERROR = 'Web 预览暂不支持示范播放';
const PLAY_ERROR = '示范播放失败，请重试';

export function useDemoAudio(source: DemoAudioSource | null): DemoAudioController {
  const sourceKey = source ? (source.audioVersion ?? 'direct') : null;
  const sourceRef = useRef<DemoAudioSource | null>(source);
  const [playing, setPlaying] = useState(false);
  const [positionMs, setPositionMs] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [ready, setReady] = useState(false);
  const [downloading, setDownloading] = useState(false);
  const [downloadPercent, setDownloadPercent] = useState(0);

  const audioRef = useRef<HTMLAudioElement | null>(null);
  const linkRef = useRef<string | null>(null);
  const linkPromiseRef = useRef<Promise<HTMLAudioElement | null> | null>(null);
  const endTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const requestIdRef = useRef(0);
  const generationRef = useRef(0);
  const mountedRef = useRef(true);

  const clearEndTimer = useCallback(() => {
    if (endTimerRef.current !== null) {
      clearTimeout(endTimerRef.current);
      endTimerRef.current = null;
    }
  }, []);

  const releaseAudio = useCallback(() => {
    clearEndTimer();
    const audio = audioRef.current;
    if (audio) {
      audio.pause();
      audio.onplay = null;
      audio.onpause = null;
      audio.ontimeupdate = null;
      audio.onended = null;
      audio.onerror = null;
      audio.removeAttribute('src');
      audio.load();
      audioRef.current = null;
    }
    linkRef.current = null;
    linkPromiseRef.current = null;
  }, [clearEndTimer]);

  const reset = useCallback(() => {
    requestIdRef.current += 1;
    generationRef.current += 1;
    releaseAudio();
    setPlaying(false);
    setPositionMs(0);
    setReady(false);
    setDownloading(false);
    setDownloadPercent(0);
    setError(null);
  }, [releaseAudio]);

  useEffect(() => {
    sourceRef.current = source;
  }, [source]);

  useEffect(() => {
    reset();
  }, [reset, sourceKey]);

  const ensureAudio = useCallback(async (): Promise<HTMLAudioElement | null> => {
    const currentSource = sourceRef.current;
    if (!currentSource) {
      return null;
    }
    if (audioRef.current && linkRef.current) {
      return audioRef.current;
    }
    if (linkPromiseRef.current) {
      return linkPromiseRef.current;
    }
    setDownloading(true);
    setDownloadPercent(0);
    const generation = generationRef.current;
    const promise = (async () => {
      const link = await currentSource.loadLink();
      if (!mountedRef.current || generation !== generationRef.current) {
        linkPromiseRef.current = null;
        return null;
      }
      const resolved = resolveStorageUrl(link.url);
      linkRef.current = resolved;
      const audio = new Audio(resolved);
      audio.preload = 'auto';
      audio.onplay = () => setPlaying(true);
      audio.onpause = () => setPlaying(false);
      audio.onended = () => setPlaying(false);
      audio.ontimeupdate = () => setPositionMs(audio.currentTime * 1000);
      audio.onerror = () => {
        linkRef.current = null;
        linkPromiseRef.current = null;
        setPlaying(false);
        setError(PLAY_ERROR);
      };
      audioRef.current = audio;
      setReady(true);
      setDownloading(false);
      setDownloadPercent(100);
      return audio;
    })();
    linkPromiseRef.current = promise;
    try {
      return await promise;
    } catch (error) {
      linkPromiseRef.current = null;
      throw error;
    }
  }, []);

  const retry = useCallback(() => {
    reset();
  }, [reset]);

  const stop = useCallback(() => {
    requestIdRef.current += 1;
    generationRef.current += 1;
    clearEndTimer();
    const audio = audioRef.current;
    if (audio) {
      audio.pause();
      audio.currentTime = 0;
    }
    setPlaying(false);
    setPositionMs(0);
  }, [clearEndTimer]);

  const playRange = useCallback((startMs: number, endMs: number) => {
    if (!sourceRef.current) {
      setError(WEB_PREVIEW_ERROR);
      return;
    }
    setError(null);
    clearEndTimer();
    const requestId = requestIdRef.current + 1;
    requestIdRef.current = requestId;
    const startSeconds = Math.max(0, startMs) / 1000;
    const durationMs = Math.max(0, endMs - startMs);

    const play = (audio: HTMLAudioElement) => {
      if (requestId !== requestIdRef.current) {
        return;
      }
      const startPlayback = () => {
        if (requestId !== requestIdRef.current) {
          return;
        }
        try {
          audio.currentTime = startSeconds;
        } catch {
          // 元数据未就绪时忽略定位失败，随后从头播放
        }
        setPositionMs(startSeconds * 1000);
        void audio.play()
          .then(() => setPlaying(true))
          .catch(() => {
            if (mountedRef.current && requestId === requestIdRef.current) {
              setError(PLAY_ERROR);
              setPlaying(false);
            }
          });
        if (durationMs > 0) {
          endTimerRef.current = setTimeout(() => {
            audio.pause();
            setPlaying(false);
            endTimerRef.current = null;
          }, durationMs);
        }
      };
      if (audio.readyState >= 1) {
        startPlayback();
      } else {
        audio.addEventListener('loadedmetadata', startPlayback, { once: true });
      }
    };

    if (audioRef.current) {
      play(audioRef.current);
      return;
    }

    void ensureAudio()
      .then((audio) => {
        if (audio) {
          play(audio);
        }
      })
      .catch(() => {
        if (mountedRef.current && requestId === requestIdRef.current) {
          setError(WEB_PREVIEW_ERROR);
          setPlaying(false);
          setDownloading(false);
        }
      });
  }, [clearEndTimer, ensureAudio]);

  useEffect(() => () => {
    mountedRef.current = false;
    requestIdRef.current += 1;
    releaseAudio();
  }, [releaseAudio]);

  return {
    playing,
    positionMs,
    playRange,
    stop,
    error,
    ready,
    downloading,
    downloadPercent,
    retry,
  };
}
