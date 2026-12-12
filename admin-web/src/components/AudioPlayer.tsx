import { forwardRef, useEffect, useImperativeHandle, useRef, useState } from 'react';
import { Alert, Spin } from 'antd';
import { errorMessage, requestBlob } from '../api/client';

export interface AudioPlayerHandle {
  playAll: () => void;
  playRange: (startMs: number, endMs: number) => void;
  stop: () => void;
}

interface AudioPlayerProps {
  lessonId: string;
}

export const AudioPlayer = forwardRef<AudioPlayerHandle, AudioPlayerProps>(
  function AudioPlayer({ lessonId }, ref) {
    const audioRef = useRef<HTMLAudioElement>(null);
    const stopAtRef = useRef<number | null>(null);
    const [url, setUrl] = useState<string | null>(null);
    const [error, setError] = useState<string | null>(null);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
      let objectUrl: string | null = null;
      let cancelled = false;
      setLoading(true);
      setError(null);
      setUrl(null);
      requestBlob(`/api/v1/web-admin/lessons/${lessonId}/audio`)
        .then((blob) => {
          if (cancelled) {
            return;
          }
          objectUrl = URL.createObjectURL(blob);
          setUrl(objectUrl);
        })
        .catch((reason: unknown) => {
          if (!cancelled) {
            setError(errorMessage(reason));
          }
        })
        .finally(() => {
          if (!cancelled) {
            setLoading(false);
          }
        });
      return () => {
        cancelled = true;
        if (objectUrl) {
          URL.revokeObjectURL(objectUrl);
        }
      };
    }, [lessonId]);

    useImperativeHandle(
      ref,
      () => ({
        playAll() {
          const audio = audioRef.current;
          if (!audio) {
            return;
          }
          stopAtRef.current = null;
          audio.currentTime = 0;
          void audio.play();
        },
        playRange(startMs: number, endMs: number) {
          const audio = audioRef.current;
          if (!audio) {
            return;
          }
          stopAtRef.current = endMs;
          audio.currentTime = Math.max(0, startMs / 1000);
          void audio.play();
        },
        stop() {
          audioRef.current?.pause();
        },
      }),
      [],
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
    if (error) {
      return <Alert type="warning" showIcon message="示范音频读取失败" description={error} />;
    }
    return (
      <audio
        ref={audioRef}
        src={url ?? undefined}
        controls
        onTimeUpdate={handleTimeUpdate}
        style={{ width: '100%' }}
      />
    );
  },
);
