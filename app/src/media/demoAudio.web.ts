/**
 * Web 预览示范播放：带 Bearer 拉取音频为 Blob URL，再交给浏览器 Audio 播放。
 */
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

const WEB_PREVIEW_ERROR = 'Web 预览暂不支持示范播放';

export function useDemoAudio(source: DemoAudioSource | null): DemoAudioController {
  const [playing, setPlaying] = useState(false);
  const [positionMs, setPositionMs] = useState(0);
  const [error, setError] = useState<string | null>(null);

  const audioRef = useRef<HTMLAudioElement | null>(null);
  const objectUrlRef = useRef<string | null>(null);
  const endTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const requestIdRef = useRef(0);
  const sourceUriRef = useRef<string | null>(null);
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
      audio.removeAttribute('src');
      audio.load();
      audioRef.current = null;
    }
    if (objectUrlRef.current) {
      URL.revokeObjectURL(objectUrlRef.current);
      objectUrlRef.current = null;
    }
  }, [clearEndTimer]);

  const stop = useCallback(() => {
    requestIdRef.current += 1;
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
    if (!source) {
      setError(WEB_PREVIEW_ERROR);
      return;
    }
    setError(null);
    clearEndTimer();
    if (sourceUriRef.current !== source.uri) {
      releaseAudio();
      sourceUriRef.current = source.uri;
    }
    const startSeconds = Math.max(0, startMs) / 1000;
    const durationMs = Math.max(0, endMs - startMs);
    const requestId = requestIdRef.current + 1;
    requestIdRef.current = requestId;

    const play = (audio: HTMLAudioElement) => {
      try {
        audio.currentTime = startSeconds;
        setPositionMs(startSeconds * 1000);
        const result = audio.play();
        if (result && typeof result.catch === 'function') {
          result.catch(() => {
            if (mountedRef.current) {
              setError(WEB_PREVIEW_ERROR);
              setPlaying(false);
            }
          });
        }
        setPlaying(true);
        if (durationMs > 0) {
          endTimerRef.current = setTimeout(() => {
            audio.pause();
            setPlaying(false);
            endTimerRef.current = null;
          }, durationMs);
        }
      } catch {
        setError(WEB_PREVIEW_ERROR);
        setPlaying(false);
      }
    };

    if (audioRef.current) {
      play(audioRef.current);
      return;
    }

    void fetch(source.uri, { headers: source.headers })
      .then((response) => {
        if (!response.ok) {
          throw new Error(`HTTP ${response.status}`);
        }
        return response.blob();
      })
      .then((blob) => {
        if (!mountedRef.current || requestId !== requestIdRef.current) {
          return;
        }
        const objectUrl = URL.createObjectURL(blob);
        objectUrlRef.current = objectUrl;
        const audio = new Audio(objectUrl);
        audio.preload = 'auto';
        audio.onplay = () => setPlaying(true);
        audio.onpause = () => setPlaying(false);
        audio.onended = () => setPlaying(false);
        audio.ontimeupdate = () => setPositionMs(audio.currentTime * 1000);
        audioRef.current = audio;
        play(audio);
      })
      .catch(() => {
        if (mountedRef.current && requestId === requestIdRef.current) {
          setError(WEB_PREVIEW_ERROR);
          setPlaying(false);
        }
      });
  }, [clearEndTimer, releaseAudio, source]);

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
  };
}
