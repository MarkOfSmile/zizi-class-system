/**
 * Web 预览作业音频：向业务接口取签名直链后交给浏览器 Audio 播放（不进本地缓存）。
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

export interface HomeworkAudioSource {
  audioVersion?: string | null;
  loadLink: () => Promise<AudioPlaybackLink>;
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
  ready: boolean;
  downloading: boolean;
  downloadPercent: number;
  retry: () => void;
}

const WEB_PREVIEW_ERROR = 'Web 预览暂不支持整篇播放';

export function useHomeworkAudio(source: HomeworkAudioSource | null): HomeworkAudioController {
  const sourceKey = source ? (source.audioVersion ?? 'direct') : null;
  const sourceRef = useRef<HomeworkAudioSource | null>(source);
  const [playing, setPlaying] = useState(false);
  const [positionMs, setPositionMs] = useState(0);
  const [durationMs, setDurationMs] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [ready, setReady] = useState(false);
  const [downloading, setDownloading] = useState(false);
  const [downloadPercent, setDownloadPercent] = useState(0);
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const linkRef = useRef<string | null>(null);
  const linkPromiseRef = useRef<Promise<HTMLAudioElement | null> | null>(null);
  const generationRef = useRef(0);
  const mountedRef = useRef(true);

  const release = useCallback(() => {
    generationRef.current += 1;
    const audio = audioRef.current;
    if (audio) {
      audio.pause();
      audio.onplay = null;
      audio.onpause = null;
      audio.ontimeupdate = null;
      audio.onloadedmetadata = null;
      audio.onended = null;
      audio.onerror = null;
      audio.removeAttribute('src');
      audio.load();
      audioRef.current = null;
    }
    linkRef.current = null;
    linkPromiseRef.current = null;
    setPlaying(false);
    setPositionMs(0);
    setDurationMs(0);
    setReady(false);
    setDownloading(false);
    setDownloadPercent(0);
  }, []);

  useEffect(() => {
    sourceRef.current = source;
  }, [source]);

  useEffect(() => {
    release();
    setError(null);
  }, [release, sourceKey]);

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
      audio.ontimeupdate = () => setPositionMs(audio.currentTime * 1000);
      audio.onloadedmetadata = () => setDurationMs(audio.duration * 1000);
      audio.onended = () => setPlaying(false);
      audio.onerror = () => {
        linkRef.current = null;
        linkPromiseRef.current = null;
        setPlaying(false);
        setError(WEB_PREVIEW_ERROR);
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
    release();
    setError(null);
  }, [release]);

  const play = useCallback(() => {
    setError(null);
    void ensureAudio()
      .then((audio) => {
        if (audio) {
          audio.play().catch(() => setError(WEB_PREVIEW_ERROR));
        }
      })
      .catch(() => {
        setError(WEB_PREVIEW_ERROR);
        setDownloading(false);
      });
  }, [ensureAudio]);

  const playFrom = useCallback((position: number) => {
    setError(null);
    void ensureAudio()
      .then((audio) => {
        if (!audio) {
          return;
        }
        const start = () => {
          audio.currentTime = Math.max(0, position) / 1000;
          audio.play().catch(() => setError(WEB_PREVIEW_ERROR));
        };
        if (audio.readyState >= 1) {
          start();
        } else {
          audio.addEventListener('loadedmetadata', start, { once: true });
        }
      })
      .catch(() => {
        setError(WEB_PREVIEW_ERROR);
        setDownloading(false);
      });
  }, [ensureAudio]);

  const pause = useCallback(() => {
    audioRef.current?.pause();
  }, []);

  useEffect(() => () => {
    mountedRef.current = false;
    release();
  }, [release]);

  return {
    playing,
    positionMs,
    durationMs,
    play,
    playFrom,
    pause,
    stop: release,
    error,
    ready,
    downloading,
    downloadPercent,
    retry,
  };
}
