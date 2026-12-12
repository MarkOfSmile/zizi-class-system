import { forwardRef, useCallback, useEffect, useImperativeHandle, useRef, useState } from 'react';
import { Alert, Button, Spin } from 'antd';
import { errorMessage } from '../api/client';
import { audioLinkExpiresAtMs, fetchAudioLink, type AudioLink } from '../api/lessons';

export interface AudioPlayerHandle {
  playAll: () => void;
  playRange: (startMs: number, endMs: number) => void;
  stop: () => void;
}

interface AudioPlayerProps {
  lessonId: string;
}

function isLinkExpired(link: AudioLink): boolean {
  const expiresAt = audioLinkExpiresAtMs(link.expiresAt);
  return expiresAt > 0 && Date.now() >= expiresAt;
}

export const AudioPlayer = forwardRef<AudioPlayerHandle, AudioPlayerProps>(
  function AudioPlayer({ lessonId }, ref) {
    const audioRef = useRef<HTMLAudioElement>(null);
    const linkRef = useRef<AudioLink | null>(null);
    const stopAtRef = useRef<number | null>(null);
    const lastStartRef = useRef(0);
    const retriedRef = useRef(false);
    const [link, setLink] = useState<AudioLink | null>(null);
    const [loading, setLoading] = useState(true);
    const [loadError, setLoadError] = useState<string | null>(null);
    const [playbackError, setPlaybackError] = useState<string | null>(null);

    const loadLink = useCallback(async (): Promise<AudioLink> => {
      const next = await fetchAudioLink(lessonId);
      linkRef.current = next;
      setLink(next);
      return next;
    }, [lessonId]);

    useEffect(() => {
      let cancelled = false;
      setLoading(true);
      setLoadError(null);
      setPlaybackError(null);
      setLink(null);
      linkRef.current = null;
      fetchAudioLink(lessonId)
        .then((next) => {
          if (cancelled) {
            return;
          }
          linkRef.current = next;
          setLink(next);
        })
        .catch((reason: unknown) => {
          if (!cancelled) {
            setLoadError(errorMessage(reason));
          }
        })
        .finally(() => {
          if (!cancelled) {
            setLoading(false);
          }
        });
      return () => {
        cancelled = true;
      };
    }, [lessonId]);

    const reload = useCallback(async () => {
      setLoading(true);
      setLoadError(null);
      try {
        await loadLink();
      } catch (reason) {
        setLoadError(errorMessage(reason));
      } finally {
        setLoading(false);
      }
    }, [loadLink]);

    const playFrom = useCallback(async (startSeconds: number, endMs: number | null) => {
      const audio = audioRef.current;
      if (!audio) {
        return;
      }
      const start = Math.max(0, startSeconds);
      lastStartRef.current = start;
      retriedRef.current = false;
      setPlaybackError(null);
      let current = linkRef.current;
      if (!current || isLinkExpired(current)) {
        try {
          current = await loadLink();
        } catch (reason) {
          setPlaybackError(errorMessage(reason));
          return;
        }
      }
      stopAtRef.current = endMs;
      const source = current.url;
      if (audio.getAttribute('src') !== source) {
        audio.src = source;
        audio.load();
      }
      audio.currentTime = start;
      try {
        await audio.play();
      } catch {
        // 播放失败由 onError 统一重取直链后重试，自动播放被拦截时由用户再次点击播放。
      }
    }, [loadLink]);

    const handleMediaError = useCallback(async () => {
      const audio = audioRef.current;
      if (!audio) {
        return;
      }
      if (retriedRef.current) {
        setPlaybackError('示范音频播放失败，请稍后重试');
        return;
      }
      retriedRef.current = true;
      try {
        const next = await loadLink();
        setPlaybackError(null);
        audio.src = next.url;
        audio.load();
        audio.currentTime = lastStartRef.current;
        await audio.play();
      } catch (reason) {
        setPlaybackError(errorMessage(reason));
      }
    }, [loadLink]);

    useImperativeHandle(
      ref,
      () => ({
        playAll() {
          void playFrom(0, null);
        },
        playRange(startMs: number, endMs: number) {
          void playFrom(startMs / 1000, endMs);
        },
        stop() {
          stopAtRef.current = null;
          audioRef.current?.pause();
        },
      }),
      [playFrom],
    );

    const handleTimeUpdate = () => {
      const audio = audioRef.current;
      if (!audio || stopAtRef.current === null) {
        return;
      }
      if (audio.currentTime * 1000 >= stopAtRef.current) {
        audio.pause();
        stopAtRef.current = null;
      }
    };

    if (loading) {
      return <Spin tip="示范音频加载中" />;
    }
    if (loadError) {
      return (
        <Alert
          type="warning"
          showIcon
          message="示范音频读取失败"
          description={loadError}
          action={<Button size="small" onClick={() => void reload()}>重试</Button>}
        />
      );
    }
    return (
      <>
        {playbackError ? (
          <Alert
            type="warning"
            showIcon
            message="示范音频播放失败"
            description={playbackError}
            style={{ marginBottom: 8 }}
          />
        ) : null}
        <audio
          ref={audioRef}
          src={link?.url}
          controls
          onTimeUpdate={handleTimeUpdate}
          onError={() => void handleMediaError()}
          onPlaying={() => {
            retriedRef.current = false;
          }}
          style={{ width: '100%' }}
        />
      </>
    );
  },
);
