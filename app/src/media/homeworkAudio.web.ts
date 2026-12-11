/**
 * Web 预览作业音频：带 Bearer 拉取为 Blob 后播放，不提供拖动进度。
 */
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

const WEB_PREVIEW_ERROR = 'Web 预览暂不支持整篇播放';

export function useHomeworkAudio(source: HomeworkAudioSource | null): HomeworkAudioController {
  const [playing, setPlaying] = useState(false);
  const [positionMs, setPositionMs] = useState(0);
  const [durationMs, setDurationMs] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const objectUrlRef = useRef<string | null>(null);
  const sourceUriRef = useRef<string | null>(null);

  const release = useCallback(() => {
    const audio = audioRef.current;
    if (audio) {
      audio.pause();
      audio.onplay = null;
      audio.onpause = null;
      audio.ontimeupdate = null;
      audio.onloadedmetadata = null;
      audio.onended = null;
      audio.removeAttribute('src');
      audio.load();
      audioRef.current = null;
    }
    if (objectUrlRef.current) {
      URL.revokeObjectURL(objectUrlRef.current);
      objectUrlRef.current = null;
    }
    setPlaying(false);
    setPositionMs(0);
    setDurationMs(0);
  }, []);

  useEffect(() => {
    if (!source) {
      release();
      sourceUriRef.current = null;
      return;
    }
    if (sourceUriRef.current === source.uri) {
      return;
    }
    sourceUriRef.current = source.uri;
    release();
    let cancelled = false;
    void fetch(source.uri, { headers: source.headers })
      .then((response) => {
        if (!response.ok) {
          throw new Error(`HTTP ${response.status}`);
        }
        return response.blob();
      })
      .then((blob) => {
        if (cancelled) {
          return;
        }
        const objectUrl = URL.createObjectURL(blob);
        objectUrlRef.current = objectUrl;
        const audio = new Audio(objectUrl);
        audio.preload = 'auto';
        audio.onplay = () => setPlaying(true);
        audio.onpause = () => setPlaying(false);
        audio.ontimeupdate = () => setPositionMs(audio.currentTime * 1000);
        audio.onloadedmetadata = () => setDurationMs(audio.duration * 1000);
        audio.onended = () => setPlaying(false);
        audioRef.current = audio;
      })
      .catch(() => {
        if (!cancelled) {
          setError(WEB_PREVIEW_ERROR);
        }
      });
    return () => {
      cancelled = true;
    };
  }, [release, source]);

  const play = useCallback(() => {
    const audio = audioRef.current;
    if (!audio) {
      setError(WEB_PREVIEW_ERROR);
      return;
    }
    setError(null);
    audio.play().catch(() => setError(WEB_PREVIEW_ERROR));
  }, []);

  const playFrom = useCallback((position: number) => {
    const audio = audioRef.current;
    if (!audio) {
      setError(WEB_PREVIEW_ERROR);
      return;
    }
    setError(null);
    audio.currentTime = Math.max(0, position) / 1000;
    audio.play().catch(() => setError(WEB_PREVIEW_ERROR));
  }, []);

  const pause = useCallback(() => {
    audioRef.current?.pause();
  }, []);

  useEffect(() => () => release(), [release]);

  return { playing, positionMs, durationMs, play, playFrom, pause, stop: release, error };
}
